package caspco.ir.scf.service;

import caspco.ir.scf.config.IecProperties;
import caspco.ir.scf.dto.*;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.model.CreditType;
import caspco.ir.scf.model.*;
import caspco.ir.scf.repository.*;
import caspco.ir.scf.service.api.EghtesadApiService;
import caspco.ir.scf.service.api.IecApiService;
import caspco.ir.scf.util.FileSignatureValidator;
import caspco.ir.scf.util.OracleDateConverter;
import caspco.ir.scf.util.PersianDate;
import caspco.ir.scf.util.Role;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import javax.sql.rowset.serial.SerialBlob;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

import static caspco.ir.scf.exception.ErrorCode.*;
import static caspco.ir.scf.exception.ExceptionLog.fmt;


@Service
@RequiredArgsConstructor
@Slf4j
public class BaratService {


    private static final String TRANSFER_TYPE_DRAFT_DISCOUNTING = "DRAFT_TRANSFER";
    //
    private static final String TRANSFER_TYPE_DRAFT_PARTIAL_DISCOUNTING = "DRAFT_PARTIAL_TRANSFER";


    private static final String DISCOUNT_TYPE_DRAFT_DISCOUNTING = "DRAFT_DISCOUNTING";

    private static final String DISCOUNT_TYPE_DRAFT_PARTIAL_DISCOUNTING = "DRAFT_PARTIAL_DISCOUNTING";

    private static final BigDecimal ACCOUNT_WITHDRAWAL_PERMIT_DOC_TYPE = BigDecimal.ONE;
    private static final String ACCOUNT_WITHDRAWAL_PERMIT_DOC_NAME = "مجوز برداشت از حساب";

    private final CreditTypeRepository creditTypeRepository;

    private final ScfProgramsRepository scfProgramsRepository;

    private final ProviderBranchRepository providerBranchRepository;

    private final CreditRequestRepository creditRequestRepository;

    private final CompanyRepository companyRepository;

    private final CreditAccountsRepository creditAccountsRepository;

    private final CreditRequestStatusRepository creditRequestStatusRepository;

    private final OracleDateConverter oracleDateConverter;

    private final WorkflowStateRepository workflowStateRepository;

    private final WorkflowStepRepository workflowStepRepository;

    private final EghtesadApiService eghtesadApiService;

    private final FinancingRequestsRepository financingRequestsRepository;

    private final InvoicesRepository invoicesRepository;

    private final WorkflowService workflowService;

    private final IecProperties iecProperties;
    private final VerhoeffService verhoeffService;

    private final IecApiService iecApiService;
    private final FeePayRepository feePayRepository;
    private final FinancingTransfersRepository financingTransfersRepository;
    private final FinancingAllocationsRepository financingAllocationsRepository;

    private final FinancingCompanyDocRepository financingCompanyDocRepository;

    private final InvoiceFileParserService invoiceFileParserService;

    public List<BaratBuyerAllowResponseDTO> getBaratForSellerService() {
        List<CreditType> byBuyerAllowAndStatus = creditTypeRepository.findBySellerAllowAndStatusAndCreditTypeParentId(BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ZERO);

        List<BaratBuyerAllowResponseDTO> dtos = byBuyerAllowAndStatus.stream().map(CreditType::toBaratBuyerAllowResponseDTO).collect(Collectors.toList());

        return dtos;
    }

    public List<BaratBuyerAllowResponseDTO> getBaratForBuyerService() {
        List<CreditType> byBuyerAllowAndStatus = creditTypeRepository.findByBuyerAllowAndStatus(BigDecimal.ONE, BigDecimal.ONE);

        List<BaratBuyerAllowResponseDTO> dtos = byBuyerAllowAndStatus.stream().map(CreditType::toBaratBuyerAllowResponseDTO).collect(Collectors.toList());

        return dtos;
    }

    public List<ProviderBranchResponseDTO> getProviders() {
        Optional<List<ProviderBranch>> providerBranchStatus = providerBranchRepository.findByStatus(BigDecimal.ONE);

        if (!providerBranchStatus.isPresent()) {


        }

        List<ProviderBranch> providerBranches = providerBranchStatus.get();

        List<ProviderBranchResponseDTO> dtos = providerBranches.stream().map(ProviderBranch::toProviderBranchResponseDTO).collect(Collectors.toList());

        return dtos;
    }


    public PageResponse<CompanySearchResultDTO> searchCompany(String name, String nationalId, BigDecimal companyType, Pageable pageable) {
        String nameParam = (name != null && !name.isBlank()) ? name.trim() : null;
        String nationalIdParam = (nationalId != null && !nationalId.isBlank()) ? nationalId.trim() : null;
        if (nameParam == null && nationalIdParam == null) {
            return PageResponse.<CompanySearchResultDTO>builder().content(List.of()).pageNumber(0).pageSize(pageable.getPageSize()).totalElements(0).totalPages(0).first(true).last(true).build();
        }
        Page<Company> page = companyRepository.searchByNameOrNationalId(nameParam, nationalIdParam, CompanyType.fromDbValue(companyType), pageable);

        List<CompanySearchResultDTO> content = page.getContent().stream().map(c -> CompanySearchResultDTO.builder().companyId(c.getCompanyId()).name(c.getName()).customeName(c.getCustomeName()).nationalId(c.getNationalId()).build()).collect(Collectors.toList());

        return PageResponse.<CompanySearchResultDTO>builder().content(content).pageNumber(page.getNumber()).pageSize(page.getSize()).totalElements(page.getTotalElements()).totalPages(page.getTotalPages()).first(page.isFirst()).last(page.isLast()).build();
    }

    /**
     * Seller company must exist and have a complete profile:
     * BUSSINESS_ISCOMPLETE, SIGNATURE_ISCOMPLETE, BANK_ISCOMPLETE and IS_BANK_CUSTOMER all equal 1.
     */
    private void validateSellerProfileComplete(BigDecimal sellerCompanyId, String source) {
        Company sellerCompany = Optional.ofNullable(sellerCompanyId)
                .flatMap(companyRepository::findById)
                .orElseThrow(() -> new BaseException(ERROR_COMPANY_NOT_FOUND_ERROR.getMessage(), ERROR_COMPANY_NOT_FOUND_ERROR.getCode(),
                        fmt("%s seller company not found sellerCompanyId=%s", source, sellerCompanyId)));
        if (!isCompanyProfileComplete(sellerCompany)) {
            throw new BaseException(COMPANY_PROFILE_NOT_COMPLETE.getMessage(), COMPANY_PROFILE_NOT_COMPLETE.getCode(),
                    fmt("%s seller profile not complete sellerCompanyId=%s bussiness=%s signature=%s bank=%s bankCustomer=%s",
                            source, sellerCompanyId, sellerCompany.getBussinessIsComplete(), sellerCompany.getSignatureIsComplete(),
                            sellerCompany.getBankIsComplete(), sellerCompany.getIsBankCustomer()));
        }
    }

    private static boolean isCompanyProfileComplete(Company c) {
        return isFlagTrue(c.getBussinessIsComplete())
                && isFlagTrue(c.getSignatureIsComplete())
                && isFlagTrue(c.getBankIsComplete())
                && isFlagTrue(c.getIsBankCustomer());
    }

    private static boolean isFlagTrue(BigDecimal flag) {
        return flag != null && flag.compareTo(BigDecimal.ONE) == 0;
    }

    @Transactional
    public List<CreditRequestResponseDTO> editCreditRequest(IncreaseCreditRequestDTO requestDto, Long companyId, Long userId, boolean isReNew) {
        BigDecimal bcompanyId = BigDecimal.valueOf(companyId);
        ScfPrograms scfPrograms;

        Optional<ScfPrograms> byBuyerCompanyId = scfProgramsRepository.findByCompanyId(bcompanyId);


        if (!byBuyerCompanyId.isPresent()) {
            throw new BaseException(SCF_NOT_FOUND_INCREASE_CREDIT_REQUEST_ERROR.getMessage(), SCF_NOT_FOUND_INCREASE_CREDIT_REQUEST_ERROR.getCode(), fmt("editCreditRequest companyId=%s", bcompanyId));

        } else {
            scfPrograms = byBuyerCompanyId.get();
        }


        Optional<CreditAccounts> creditAccountsbyId = creditAccountsRepository.findById(requestDto.getCreditAccountsId());

        if (!creditAccountsbyId.isPresent()) {
            throw new BaseException(CREDIT_ACCOUNT_NOT_FOUND_INCREASE_CREDIT_REQUEST_ERROR.getMessage(), CREDIT_ACCOUNT_NOT_FOUND_INCREASE_CREDIT_REQUEST_ERROR.getCode(), fmt("editCreditRequest creditAccountsId=%s companyId=%s", requestDto.getCreditAccountsId(), bcompanyId));

        }


        CreditAccounts creditAccounts = creditAccountsbyId.get();


        List<CreditRequest> creditbyCompanyIdAndStatus = creditRequestRepository.findByCompanyIdAndStatus(bcompanyId, BigDecimal.valueOf(2));


        if (creditbyCompanyIdAndStatus.size() > 0) {
            throw new BaseException(CREDIT_REQUEST_EXCIST_ERROR.getMessage(), CREDIT_REQUEST_EXCIST_ERROR.getCode(), fmt("creditRequest companyId=%s creditType=%s existinRequest=%s", bcompanyId, requestDto.getCreditType().getDbValue(), creditbyCompanyIdAndStatus.size()));
        }


        if (!creditAccounts.getCompanyId().equals(bcompanyId)) {
            throw new BaseException(CREDIT_ACCOUNT_NOT_VALID_INCREASE_CREDIT_REQUEST_ERROR.getMessage(), CREDIT_ACCOUNT_NOT_VALID_INCREASE_CREDIT_REQUEST_ERROR.getCode(), fmt("editCreditRequest creditAccountCompanyId=%s buyerCompanyId=%s creditAccountsId=%s", creditAccounts.getCompanyId(), bcompanyId, requestDto.getCreditAccountsId()));
        }

        Optional<CreditRequestStatus> byCreditAccountsStatusId = creditRequestStatusRepository.findByCreditAccountsStatusId(BigDecimal.valueOf(2));

        CreditRequestStatus creditRequestStatus = byCreditAccountsStatusId.get();

        if (isReNew) {
            Date now = new Date();
            boolean isOutsideRange = now.before(creditAccounts.getStartDate()) || now.after(creditAccounts.getEndDate());
            if (!isOutsideRange) {

                throw new BaseException(CREDIT_ACCOUNT_NOT_EXPIRE_INCREASE_CREDIT_REQUEST_ERROR.getMessage(), CREDIT_ACCOUNT_NOT_EXPIRE_INCREASE_CREDIT_REQUEST_ERROR.getCode(), fmt("editCreditRequest isReNew=true creditAccountsId=%s startDate=%s endDate=%s now=%s", requestDto.getCreditAccountsId(), creditAccounts.getStartDate(), creditAccounts.getEndDate(), now));

            }
        }

        BigDecimal creditTypeId = BigDecimal.valueOf(requestDto.getCreditType().getDbValue());
        CreditType resolvedCreditType = creditTypeRepository.findById(creditTypeId).orElseThrow(() -> new BaseException("نوع اعتبار نامعتبر است", INVALID_REQUEST.getCode(), fmt("editCreditRequest creditTypeId=%s companyId=%s", creditTypeId, bcompanyId)));

        CreditRequest buildCreditRequest = CreditRequest.builder().availableAmount(BigDecimal.ZERO).branchId(requestDto.getBranchId()).creditType(resolvedCreditType.getCreditTypeId()).creditTypeEntity(resolvedCreditType).requestAmount(requestDto.getAmount()).userRequestAmount(requestDto.getAmount()).companyId(bcompanyId).scfProgram(scfPrograms).scfProgramId(scfPrograms.getScfProgramsId()).totalLimit(BigDecimal.ZERO).utilizedAmount(BigDecimal.ZERO).status(BigDecimal.valueOf(2)).creditRequestStatus(creditRequestStatus).creditRequestType(isReNew == true ? BigDecimal.valueOf(3) : BigDecimal.valueOf(2)).samatInquiry(BigDecimal.ZERO).samcheckInquiryCount(BigDecimal.ZERO).samatInquiryCount(BigDecimal.ZERO).samcheckInquiry(BigDecimal.ZERO).build();


        CreditRequest creditRequest = creditRequestRepository.saveAndFlush(buildCreditRequest);


        List<CreditRequestResponseDTO> dtos = Arrays.asList(creditRequest).stream().map(CreditRequest::toCreditRequestResponseDTO).collect(Collectors.toList());

        return dtos;


    }


    @Transactional
    public List<CreditRequestResponseDTO> creditRequest(CreditRequestDTO requestDto, Long companyId, Long userId) {
        BigDecimal bcompanyId = BigDecimal.valueOf(companyId);
        ScfPrograms scfPrograms;

        Optional<ScfPrograms> byBuyerCompanyId = scfProgramsRepository.findByCompanyId(bcompanyId);


        if (!byBuyerCompanyId.isPresent()) {
            Optional<Company> companyById = companyRepository.findById(bcompanyId);


            Company company = companyById.get();

            ScfPrograms buildScfPrograms = ScfPrograms.builder().availableAmount(BigDecimal.ZERO).companyId(bcompanyId).status(BigDecimal.valueOf(1)).company(company).createDate(LocalDateTime.now()).totalLimit(BigDecimal.ZERO).utilizedAmount(BigDecimal.ZERO).build();


            scfPrograms = scfProgramsRepository.saveAndFlush(buildScfPrograms);


        } else {
            scfPrograms = byBuyerCompanyId.get();
        }


        Company company = scfPrograms.getCompany();

        if (company.getIsBankCustomer().compareTo(BigDecimal.ONE) != 0 || company.getSignatureIsComplete().compareTo(BigDecimal.ONE) != 0 || company.getBussinessIsComplete().compareTo(BigDecimal.ONE) != 0) {

            throw new BaseException("لطفا اطلاعات ثبت را تکمیل نمایید و سپس نسبت به ثبت حد اعتباری اقدام نمایید", INVALID_REQUEST.getCode(), fmt("creditRequest not complete register data companyId=%s creditType=%s", bcompanyId, requestDto.getCreditType().getDbValue()));

        }


        List<CreditRequest> creditbyCompanyIdAndStatus = creditRequestRepository.findByCompanyIdAndStatus(bcompanyId, BigDecimal.valueOf(2));


        if (creditbyCompanyIdAndStatus.size() > 0) {
            throw new BaseException(CREDIT_REQUEST_EXCIST_ERROR.getMessage(), CREDIT_REQUEST_EXCIST_ERROR.getCode(), fmt("creditRequest companyId=%s creditType=%s existinRequest=%s", bcompanyId, requestDto.getCreditType().getDbValue(), creditbyCompanyIdAndStatus.size()));
        }


        List<CreditAccounts> byCompanyIdAndCreditType = creditAccountsRepository.findByCompanyIdAndCreditType(bcompanyId, BigDecimal.valueOf(requestDto.getCreditType().getDbValue()));


        if (byCompanyIdAndCreditType.size() > 0) {
            throw new BaseException(CREDIT_EXCIST_ERROR.getMessage(), CREDIT_EXCIST_ERROR.getCode(), fmt("creditRequest companyId=%s creditType=%s existingAccounts=%s", bcompanyId, requestDto.getCreditType().getDbValue(), byCompanyIdAndCreditType.size()));
        }


        Optional<CreditRequestStatus> byCreditAccountsStatusId = creditRequestStatusRepository.findByCreditAccountsStatusId(BigDecimal.valueOf(2));

        CreditRequestStatus creditRequestStatus = byCreditAccountsStatusId.get();

        BigDecimal initialCreditTypeId = BigDecimal.valueOf(requestDto.getCreditType().getDbValue());
        CreditType initialResolvedCreditType = creditTypeRepository.findById(initialCreditTypeId).orElseThrow(() -> new BaseException("نوع اعتبار نامعتبر است", INVALID_REQUEST.getCode(), fmt("creditRequest creditTypeId=%s companyId=%s", initialCreditTypeId, bcompanyId)));

        CreditRequest buildCreditRequest = CreditRequest.builder().availableAmount(BigDecimal.ZERO).branchId(requestDto.getBranchId()).creditType(initialResolvedCreditType.getCreditTypeId()).creditTypeEntity(initialResolvedCreditType).requestAmount(requestDto.getAmount()).userRequestAmount(requestDto.getAmount()).companyId(bcompanyId).scfProgram(scfPrograms).scfProgramId(scfPrograms.getScfProgramsId()).totalLimit(BigDecimal.ZERO).utilizedAmount(BigDecimal.ZERO).status(BigDecimal.valueOf(2)).creditRequestStatus(creditRequestStatus).creditRequestType(BigDecimal.ONE).samatInquiry(BigDecimal.ZERO).samcheckInquiryCount(BigDecimal.ZERO).samatInquiryCount(BigDecimal.ZERO).samcheckInquiry(BigDecimal.ZERO).build();


        CreditRequest creditRequest = creditRequestRepository.saveAndFlush(buildCreditRequest);


        List<CreditRequestResponseDTO> dtos = Arrays.asList(creditRequest).stream().map(CreditRequest::toCreditRequestResponseDTO).collect(Collectors.toList());

        return dtos;


    }


    public CreditAccountsResponseDTO getCreditList(BigDecimal companyId, BigDecimal userId, BigDecimal status, BigDecimal creditTypes) {

        List<CreditAccounts> creditAccountsList = creditAccountsRepository.findByCompanyIdWithScfProgram(companyId, creditTypes);

        if (creditAccountsList.isEmpty()) {
            List<CreditRequest> pendingRequests = creditRequestRepository.findByCompanyIdAndStatus(companyId, BigDecimal.valueOf(2));
            if (creditTypes != null) {
                pendingRequests = pendingRequests.stream().filter(cr -> cr.getCreditType() != null && creditTypes.equals(cr.getCreditType())).collect(Collectors.toList());
            }
            if (pendingRequests.isEmpty()) {
                return CreditAccountsResponseDTO.builder().companyId(companyId).scfProgramId(null).companyName(null).scfProgramCode(null).nationalId(null).creditAccountsSummary(Collections.emptyList()).creditAccounts(Collections.emptyList()).build();
            }

            CreditRequest firstRequest = pendingRequests.get(0);
            BigDecimal scfProgramId = firstRequest.getScfProgramId();
            String companyName = null;
            String scfProgramCode = null;
            String nationalId = null;
            if (scfProgramId != null) {
                Optional<ScfPrograms> spOpt = scfProgramsRepository.findById(scfProgramId);
                if (spOpt.isPresent()) {
                    scfProgramCode = spOpt.get().getProgramCode();
                }
            }
            Optional<Company> companyOpt = companyRepository.findById(companyId);
            if (companyOpt.isPresent()) {
                Company c = companyOpt.get();
                companyName = c.getName();
                nationalId = c.getNationalId();
            }

            List<CreditAccountsResponseDTO.CreditAccountItem> accountItemsFromRequests = pendingRequests.stream().map(cr -> {
                String statusNameUser = null;
                String statusNameBranch = null;
                if (cr.getStatus() != null) {
                    Optional<CreditRequestStatus> statusOpt = creditRequestStatusRepository.findByCreditAccountsStatusId(cr.getStatus());
                    if (statusOpt.isPresent()) {
                        CreditRequestStatus statusEntity = statusOpt.get();
                        statusNameUser = statusEntity.getCreditAccountsStatusName();
                        statusNameBranch = statusEntity.getCreditAccountsStatusBname();
                    }
                }
                String creditTypeName = null;
                String creditTypeEname = null;
                BigDecimal creditPerAssets = null;
                if (cr.getCreditType() != null) {
                    Optional<CreditType> creditTypeOpt = creditTypeRepository.findById(cr.getCreditType());
                    if (creditTypeOpt.isPresent()) {
                        CreditType creditType = creditTypeOpt.get();
                        creditTypeName = creditType.getName();
                        creditTypeEname = creditType.getEname();
                        creditPerAssets = creditType.getAmountPerAsset();
                    }
                }
                Date now = new Date();
//                        boolean isOutsideRange = cr.getStartDate() != null && cr.getEndDate() != null
//                                && (now.before(cr.getStartDate()) || now.after(cr.getEndDate()));

                boolean isOutsideRange = cr.getEndDate() != null && now.after(cr.getEndDate());

                boolean isStartRange = cr.getStartDate() != null && now.before(cr.getStartDate());
                ProviderBranch providerBranch = providerBranchRepository.findById(cr.getBranchId()).get();

                return CreditAccountsResponseDTO.CreditAccountItem.builder().creditType(cr.getCreditType()).creditTypeName(creditTypeName).creditPerAssets(creditPerAssets).creditTypeEname(creditTypeEname).branchId(cr.getBranchId()).branchName(providerBranch.getBranchName()).branchCode(providerBranch.getBranchCode()).creditAccountsId(null).createDate(cr.getCreateDate()).status(cr.getStatus()).totalLimit(cr.getTotalLimit() != null ? cr.getTotalLimit() : BigDecimal.ZERO).utilizedAmount(cr.getUtilizedAmount() != null ? cr.getUtilizedAmount() : BigDecimal.ZERO).availableAmount(cr.getAvailableAmount() != null ? cr.getAvailableAmount() : BigDecimal.ZERO).creditApprovalNo(cr.getCreditApprovalNo()).creditApprovalDate(cr.getCreditApprovalDate()).creditEndDate(cr.getEndDate()).creditStartDate(cr.getStartDate()).statusNameUser(statusNameUser).statusNameBranch(statusNameBranch).isExpire(isOutsideRange).isNotStart(isStartRange).build();
            }).collect(Collectors.toList());

            return CreditAccountsResponseDTO.builder().companyId(companyId).scfProgramId(scfProgramId).companyName(companyName).scfProgramCode(scfProgramCode).nationalId(nationalId).creditAccountsSummary(Collections.emptyList()).creditAccounts(accountItemsFromRequests).build();
        }

        // Get the first credit account to extract company and scfProgram info
        CreditAccounts firstAccount = creditAccountsList.get(0);
        BigDecimal scfProgramId = firstAccount.getScfProgramId();


        String companyName = null;
        String scfProgramCode = null;
        String nationalId = null;

        if (firstAccount.getScfProgram() != null) {
            scfProgramCode = firstAccount.getScfProgram().getProgramCode();
            if (firstAccount.getScfProgram().getCompany() != null) {
                companyName = firstAccount.getScfProgram().getCompany().getName();
                nationalId = firstAccount.getScfProgram().getCompany().getNationalId();
            }
        }

        // Get summary grouped by credit type using the new repository method
        List<Object[]> summaryResults = creditAccountsRepository.sumAllAmountsByScfProgramIdGroupByCreditType(scfProgramId);

        // Convert summary results to CreditTypeSummary list with CreditType name and ename
        List<CreditAccountsResponseDTO.CreditTypeSummary> summaryList = summaryResults.stream().map(row -> {
            BigDecimal creditTypeId = (BigDecimal) row[0];
            String creditTypeName = null;
            String creditTypeEname = null;
            BigDecimal creditPerAssets = null;

            // Fetch CreditType information
            if (creditTypeId != null) {
                Optional<CreditType> creditTypeOpt = creditTypeRepository.findById(creditTypeId);
                if (creditTypeOpt.isPresent()) {
                    CreditType creditType = creditTypeOpt.get();
                    creditTypeName = creditType.getName();
                    creditTypeEname = creditType.getEname();
                    creditPerAssets = creditType.getAmountPerAsset();
                }
            }

            return CreditAccountsResponseDTO.CreditTypeSummary.builder().creditType(creditTypeId).creditTypeName(creditTypeName).creditTypeEname(creditTypeEname).totalLimit(row[1] != null ? (BigDecimal) row[1] : BigDecimal.ZERO).utilizedAmount(row[2] != null ? (BigDecimal) row[2] : BigDecimal.ZERO).availableAmount(row[3] != null ? (BigDecimal) row[3] : BigDecimal.ZERO).build();
        }).collect(Collectors.toList());

        // Convert credit accounts to CreditAccountItem list
        // Filter by status if provided
        List<CreditAccounts> filteredAccounts = creditAccountsList;
        if (status != null) {
            filteredAccounts = creditAccountsList.stream().filter(account -> status.equals(account.getStatus())).collect(Collectors.toList());
        }

        List<CreditAccountsResponseDTO.CreditAccountItem> accountItems = filteredAccounts.stream().map(account -> {
            // Get status names from CreditRequestStatus repository
            String statusNameUser = null;
            String statusNameBranch = null;
            if (account.getStatus() != null) {
                Optional<CreditRequestStatus> statusOpt = creditRequestStatusRepository.findByCreditAccountsStatusId(account.getStatus());
                if (statusOpt.isPresent()) {
                    CreditRequestStatus statusEntity = statusOpt.get();
                    statusNameUser = statusEntity.getCreditAccountsStatusName();
                    statusNameBranch = statusEntity.getCreditAccountsStatusBname();
                }
            }

            // Get CreditType name and ename
            String creditTypeName = null;
            String creditTypeEname = null;
            BigDecimal creditPerAssets = null;
            if (account.getCreditType() != null) {
                Optional<CreditType> creditTypeOpt = creditTypeRepository.findById(account.getCreditType());
                if (creditTypeOpt.isPresent()) {
                    CreditType creditType = creditTypeOpt.get();
                    creditTypeName = creditType.getName();
                    creditTypeEname = creditType.getEname();
                    creditPerAssets = creditType.getAmountPerAsset();
                }
            }
            Date now = new Date();
            boolean isOutsideRange = now.after(account.getEndDate());

            boolean isStartRange = now.before(account.getStartDate());
            ProviderBranch providerBranch = providerBranchRepository.findById(account.getBranchId()).get();

            return CreditAccountsResponseDTO.CreditAccountItem.builder().creditType(account.getCreditType()).creditTypeName(creditTypeName).creditTypeEname(creditTypeEname).creditPerAssets(creditPerAssets).branchId(account.getBranchId()).branchName(providerBranch.getBranchName()).branchCode(providerBranch.getBranchCode()).creditAccountsId(account.getCreditAccountsId()).createDate(account.getCreateDate()).status(account.getStatus()).totalLimit(account.getTotalLimit() != null ? account.getTotalLimit() : BigDecimal.ZERO).utilizedAmount(account.getUtilizedAmount() != null ? account.getUtilizedAmount() : BigDecimal.ZERO).availableAmount(account.getAvailableAmount() != null ? account.getAvailableAmount() : BigDecimal.ZERO).creditApprovalNo(account.getCreditApprovalNo()).creditApprovalDate(account.getCreditApprovalDate()).creditEndDate(account.getEndDate()).creditStartDate(account.getStartDate()).statusNameUser(statusNameUser).statusNameBranch(statusNameBranch).isExpire(isOutsideRange).isNotStart(isStartRange).build();
        }).collect(Collectors.toList());

        // Build and return the response DTO
        return CreditAccountsResponseDTO.builder().companyId(companyId).scfProgramId(scfProgramId).companyName(companyName).scfProgramCode(scfProgramCode).nationalId(nationalId).creditAccountsSummary(summaryList).creditAccounts(accountItems).build();
    }


    @Transactional
    public void financialRequest(FinancialRequestDTO requestDTO, List<MultipartFile> files, BigDecimal companyId, BigDecimal userId) {

        // Validate that invoices list and files list have the same size
        if (files == null || files.size() != requestDTO.getInvoices().size()) {
            throw new BaseException("تعداد فایل‌ها باید با تعداد فاکتورها برابر باشد", INVALID_REQUEST.getCode(), fmt("financialRequest companyId=%s filesSize=%s invoicesSize=%s", companyId, files != null ? files.size() : null, requestDTO.getInvoices().size()));
        }


        BigDecimal assetsAmoun = BigDecimal.ZERO;
        // Calculate sum of invoice amounts
        BigDecimal sumOfInvoiceAmounts = requestDTO.getInvoices().stream().map(FinancialRequestDTO.InvoiceItem::getInvoiceAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        // Validate that sum of invoice amounts equals invoiceTotalAmount
        if (sumOfInvoiceAmounts.compareTo(requestDTO.getInvoiceTotalAmount()) != 0) {
            throw new BaseException(String.format("مجموع مبالغ فاکتورها (%s) باید با مبلغ کل فاکتور (%s) برابر باشد", sumOfInvoiceAmounts, requestDTO.getInvoiceTotalAmount()), INVALID_REQUEST.getCode(), fmt("financialRequest companyId=%s sumOfInvoiceAmounts=%s invoiceTotalAmount=%s", companyId, sumOfInvoiceAmounts, requestDTO.getInvoiceTotalAmount()));
        }


        if (requestDTO.getInvoiceRequestAmount().compareTo(requestDTO.getInvoiceTotalAmount()) > 0) {
            throw new BaseException(String.format("مبلغ حد اعتباری درخواستی (%s) باید کمتر یا مساوی مبلغ کل فاکتور (%s) برابر باشد", requestDTO.getInvoiceRequestAmount(), requestDTO.getInvoiceTotalAmount()), INVALID_REQUEST.getCode(), fmt("financialRequest companyId=%s InvoiceRequestAmount=%s invoiceTotalAmount=%s", companyId, requestDTO.getInvoiceRequestAmount(), requestDTO.getInvoiceTotalAmount()));
        }


        // Convert Shamsi date to Georgian (Gregorian) date, then validate 1–12 month window from today
        Date requestedDueDate = oracleDateConverter.shamsiToGeorgian(requestDTO.getRequestedDueDate());

        LocalDate dueDate = requestedDueDate instanceof java.sql.Date ? ((java.sql.Date) requestedDueDate).toLocalDate() : requestedDueDate.toInstant().atZone(ZoneId.of("Asia/Tehran")).toLocalDate();
        LocalDate today = ZonedDateTime.now(ZoneId.of("Asia/Tehran")).toLocalDate();
        LocalDate minDue = today.plusMonths(1);
        LocalDate maxDue = today.plusMonths(12);

        if (dueDate.isBefore(minDue)) {
            throw new BaseException("تاریخ سررسید باید حداقل یک ماه بعد از امروز باشد", INVALID_REQUEST.getCode(), fmt("financialRequest requestedDueDate=%s dueDate=%s today=%s minDue=%s companyId=%s", requestDTO.getRequestedDueDate(), dueDate, today, minDue, companyId));
        }
        if (dueDate.isAfter(maxDue)) {
            throw new BaseException("تاریخ سررسید نمی‌تواند بیش از دوازده ماه بعد از امروز باشد", INVALID_REQUEST.getCode(), fmt("financialRequest requestedDueDate=%s dueDate=%s today=%s maxDue=%s companyId=%s", requestDTO.getRequestedDueDate(), dueDate, today, maxDue, companyId));
        }

        // Get and validate credit account
        Optional<CreditAccounts> creditAccountOpt = creditAccountsRepository.findById(requestDTO.getCreditAccountsId());
        if (!creditAccountOpt.isPresent()) {
            throw new BaseException("حد اعتباری یافت نشد", INVALID_REQUEST.getCode(), fmt("financialRequest creditAccountsId=%s companyId=%s", requestDTO.getCreditAccountsId(), companyId));
        }
        CreditAccounts creditAccount = creditAccountOpt.get();

        // Validate that credit account belongs to the same company
        if (creditAccount.getCompanyId() == null || !creditAccount.getCompanyId().equals(companyId)) {
            throw new BaseException("حد اعتباری متعلق به شما نیست", INVALID_REQUEST.getCode(), fmt("financialRequest creditAccountsId=%s creditAccountCompanyId=%s tokenCompanyId=%s", requestDTO.getCreditAccountsId(), creditAccount.getCompanyId(), companyId));
        }

        // Validate that invoiceTotalAmount is less than or equal to availableAmount
        BigDecimal availableAmount = creditAccount.getAvailableAmount();
        if (availableAmount == null) {
            availableAmount = BigDecimal.ZERO;
        }

        if (requestDTO.getInvoiceRequestAmount().compareTo(availableAmount) > 0) {
            throw new BaseException(String.format("مبلغ درخواستی (%s) نمی‌تواند بیشتر مانده قابل استفاده حد اعتباری  (%s) باشد", requestDTO.getInvoiceRequestAmount(), availableAmount), INVALID_REQUEST.getCode(), fmt("financialRequest creditAccountsId=%s requested=%s available=%s", requestDTO.getCreditAccountsId(), requestDTO.getInvoiceTotalAmount(), availableAmount));
        }

        //check allow

        if (creditAccount.getCreditType().compareTo(BigDecimal.ONE) == 0) {


            CreditType creditTypebyId = creditTypeRepository.findById(creditAccount.getCreditType()).get();

            if (requestDTO.getInvoiceRequestAmount().compareTo(creditTypebyId.getMinAmount()) < 0 || requestDTO.getInvoiceRequestAmount().compareTo(creditTypebyId.getMaxAmount()) > 0) {


                throw new BaseException(String.format("مبلغ اعتبار  درخواستی (%s) نمی‌تواند  از مبلغ حداقل (%s)  یا  حداکثر  (%s) باشد", requestDTO.getInvoiceRequestAmount(), creditTypebyId.getMinAmount(), creditTypebyId.getMaxAmount()), INVALID_REQUEST.getCode(), fmt("financialRequest creditAccountsId=%s requestamoun=%s minAmoun=%s maxAmoun=%s", requestDTO.getCreditAccountsId(), requestDTO.getInvoiceTotalAmount(), creditTypebyId.getMinAmount(), creditTypebyId.getMaxAmount()));

            }
            //check gam
        } else if (creditAccount.getCreditType().compareTo(BigDecimal.valueOf(2)) == 0) {
            CreditType creditTypebyId = creditTypeRepository.findById(creditAccount.getCreditType()).get();
            assetsAmoun = creditTypebyId.getAmountPerAsset();
            if (requestDTO.getInvoiceRequestAmount().compareTo(creditTypebyId.getMinAmount()) < 0 || requestDTO.getInvoiceRequestAmount().compareTo(creditTypebyId.getMaxAmount()) > 0) {
                throw new BaseException(String.format("مبلغ اعتبار  درخواستی (%s) نمی‌تواند از مبلغ حداقل (%s)  یا  حداکثر  (%s) باشد", requestDTO.getInvoiceRequestAmount(), creditTypebyId.getMinAmount(), creditTypebyId.getMaxAmount()), INVALID_REQUEST.getCode(), fmt("financialRequest creditAccountsId=%s requestamoun=%s minAmoun=%s maxAmoun=%s", requestDTO.getCreditAccountsId(), requestDTO.getInvoiceTotalAmount(), creditTypebyId.getMinAmount(), creditTypebyId.getMaxAmount()));
            }

            if (!isMultipleOfAssets(requestDTO.getInvoiceRequestAmount(), assetsAmoun)) {
                throw new BaseException(String.format("مبلغ اعتبار  درخواستی (%s) باید به ازای هر اوراق گام  بخشی از (%s) باشد", requestDTO.getInvoiceRequestAmount(), creditTypebyId.getAmountPerAsset()), INVALID_REQUEST.getCode(), fmt("financialRequest creditAccountsId=%s requestamoun=%s AmountPerAsset=%s", requestDTO.getCreditAccountsId(), requestDTO.getInvoiceTotalAmount(), creditTypebyId.getAmountPerAsset()));
            }


            int[] shamsiDueDate = PersianDate.parseShamsiDateParts(requestDTO.getRequestedDueDate());
            if (!PersianDate.isEndOfPersianMonth(shamsiDueDate[0], shamsiDueDate[1], shamsiDueDate[2])) {
                throw new BaseException(String.format("تاریخ سررسید گام باید آخر ماه شمسی باشد (روز %d برای ماه %d مجاز نیست؛ آخر ماه %d است)", shamsiDueDate[2], shamsiDueDate[1], PersianDate.getLastDayOfPersianMonth(shamsiDueDate[0], shamsiDueDate[1])), INVALID_REQUEST.getCode(), fmt("financialRequest gam dueDate=%s year=%s month=%s day=%s lastDay=%s companyId=%s", requestDTO.getRequestedDueDate(), shamsiDueDate[0], shamsiDueDate[1], shamsiDueDate[2], PersianDate.getLastDayOfPersianMonth(shamsiDueDate[0], shamsiDueDate[1]), companyId));
            }

        }

        Date now = new Date();

        if (now.after(creditAccount.getEndDate())) {
            throw new BaseException(String.format("حد اعتباری شما منقضی شده است لطفا نسبت به تمدید اقدام نمایید", requestDTO.getInvoiceTotalAmount(), availableAmount), INVALID_REQUEST.getCode(), fmt("financialRequest creditAccountsId=%s now=%s EndDate=%s", requestDTO.getCreditAccountsId(), now, creditAccount.getEndDate()));
        }

        if (now.before(creditAccount.getStartDate())) {
            throw new BaseException(String.format("تاریخ شروع حد اعتباری شما فرا نرسیده است  شما از تاریخ شروع میتوانید درخواست ثبت کنید", requestDTO.getInvoiceTotalAmount(), availableAmount), INVALID_REQUEST.getCode(), fmt("financialRequest creditAccountsId=%s requenowsted=%s StartDate=%s", requestDTO.getCreditAccountsId(), now, creditAccount.getStartDate()));

        }


        long openRequest = financingRequestsRepository.countByCreditAccountIdAndStatusOpen(creditAccount.getCreditAccountsId());
        if (openRequest > 0) {
            throw new BaseException(String.format("شما یک درخواست باز در حال بررسی دارید و امکان ثبت درخواست جدید قبل از پایان درخواست را ندارید", sumOfInvoiceAmounts, requestDTO.getInvoiceTotalAmount()), INVALID_REQUEST.getCode(), fmt("financialRequest companyId=%s countByCompanyIdAndStatusOpen=%s", companyId, openRequest));
        }


        // Get seller company
        Optional<Company> sellerCompanyOpt = companyRepository.findById(requestDTO.getSellerCompanyId());
        if (!sellerCompanyOpt.isPresent()) {
            throw new BaseException("فروشنده یافت نشد", INVALID_REQUEST.getCode(), fmt("financialRequest sellerCompanyId=%s companyId=%s", requestDTO.getSellerCompanyId(), companyId));
        }
        Company sellerCompany = sellerCompanyOpt.get();
        Company providerCompany = companyRepository.findById(BigDecimal.ONE).get();


        if (requestDTO.getSellerCompanyId().compareTo(creditAccount.getCompanyId()) == 0) {
            throw new BaseException("خریدار و فروشنده باید متفاوت باشند", INVALID_REQUEST.getCode(), fmt("financialRequest sellerCompanyId=%s buyercompanyId=%s", requestDTO.getSellerCompanyId(), creditAccount.getCompanyId()));
        }


        // Create FinancingRequests record
        FinancingRequests financingRequest = FinancingRequests.builder().creditAccountsId(requestDTO.getCreditAccountsId()).creditAccounts(creditAccount).beneficiaryCompanyId(requestDTO.getSellerCompanyId()).beneficiaryCompany(sellerCompany).requestedDueDate(requestedDueDate).requestedAmount(requestDTO.getInvoiceTotalAmount()).status(BigDecimal.ONE) // Initial status - adjust as needed
                .providerCompanyId(BigDecimal.ONE).providerCompany(providerCompany).creditType(creditAccount.getCreditType()).parentFinancingRequestsId(BigDecimal.ZERO).approvedDueDate(requestDTO.getRequestedDueDate()).approvedAmount(requestDTO.getInvoiceRequestAmount()).orderName(requestDTO.getOrderName()).amountPerAsset(assetsAmoun).branchId(creditAccount.getBranchId())

                .beneficiarySamatInquiry(BigDecimal.ZERO).beneficiarySamatInquiryCount(BigDecimal.ZERO).beneficiarySamcheckInquiry(BigDecimal.ZERO).beneficiarySamcheckInquiryCount(BigDecimal.ZERO)
                .issuanceDeadlineAccepted(requestDTO.getIssuanceDeadlineAccepted())
//                .buyerSamcheckInquiry(BigDecimal.ZERO)
//                .buyerSamcheckInquiryCount(BigDecimal.ZERO)
//                .buyerSamatInquiry(BigDecimal.ZERO)
//                .buyerSamatInquiryCount(BigDecimal.ZERO)

                .build();

        // Save financing request (this will generate the ID and CALL_REFERENCE_ID)
        financingRequest = financingRequestsRepository.save(financingRequest);

//        // Generate CALL_REFERENCE_ID if not generated by @PostPersist
//        if (financingRequest.getCallReferenceId() == null) {
//            financingRequest.generateCallReferenceId();
//            financingRequest = financingRequestsRepository.save(financingRequest);
//        }

        // Loop through invoices and create Invoices records
        for (int i = 0; i < requestDTO.getInvoices().size(); i++) {
            FinancialRequestDTO.InvoiceItem invoiceItem = requestDTO.getInvoices().get(i);
            MultipartFile file = files.get(i);


            if (!verhoeffService.validateTaxId(invoiceItem.getTaxId())) {
                throw new BaseException(String.format("شماره منحصر بفرد مالیاتی وارد شده (%s) معتبر نیست ", invoiceItem.getTaxId()), INVALID_REQUEST.getCode(), fmt("financialRequest creditAccountsId=%s TaxId=%s ", requestDTO.getCreditAccountsId(), invoiceItem.getTaxId()));
            }


            LocalDate invoiceDate = parseDate(String.valueOf(oracleDateConverter.shamsiToGeorgian(invoiceItem.getInvoiceDate())));

            // Convert MultipartFile to byte[] and get file name
            byte[] invoiceDoc = null;
            String invoiceDocName = null;
            FileSignatureValidator.validateInvoiceAttachment(file);
            if (file != null && !file.isEmpty()) {
                try {
                    invoiceDoc = file.getBytes();
                    invoiceDocName = file.getOriginalFilename();
                    // Truncate file name if it exceeds 220 characters
                    if (invoiceDocName != null && invoiceDocName.length() > 220) {
                        invoiceDocName = invoiceDocName.substring(0, 220);
                    }
                } catch (Exception e) {
                    log.error("Error reading file for invoice {}", invoiceItem.getInvoiceNo(), e);
                    throw new BaseException("خطا در خواندن فایل فاکتور: " + invoiceItem.getInvoiceNo(), INVALID_REQUEST.getCode(), e, fmt("financialRequest invoiceNo=%s financingRequestsId=%s", invoiceItem.getInvoiceNo(), financingRequest.getFinancingRequestsId()));
                }
            }

            // Create Invoices record
            Invoices invoice = Invoices.builder().financingRequestsId(financingRequest.getFinancingRequestsId()).financingRequests(financingRequest).taxId(invoiceItem.getTaxId()).invoiceDate(invoiceDate).invoiceAmount(invoiceItem.getInvoiceAmount()).invoiceNo(invoiceItem.getInvoiceNo()).invoiceDoc(invoiceDoc).invoiceDocName(invoiceDocName).invoicePdate(invoiceItem.getInvoiceDate()).invoicesTaxStatus(BigDecimal.ZERO).invoicesTaxInquiryCount(BigDecimal.ZERO).build();

            invoicesRepository.save(invoice);
        }

        // Initialize workflow AFTER all invoices are saved - Buyer registers request
        workflowService.initializeWorkflow(financingRequest.getFinancingRequestsId(), userId);

        log.info("Financial request created successfully. FinancingRequestsId: {}, Invoices count: {}", financingRequest.getFinancingRequestsId(), requestDTO.getInvoices().size());
    }

    @Transactional
    public void financialRequestWithoutFiles(FinancialRequestWithoutFilesDTO requestDTO, BigDecimal companyId, BigDecimal userId) {
        FinancialRequestDTO mappedRequest = mapToFinancialRequestDTO(requestDTO);
        List<MultipartFile> emptyFiles = Collections.nCopies(mappedRequest.getInvoices().size(), null);
        financialRequest(mappedRequest, emptyFiles, companyId, userId);
    }

    @Transactional
    public ParsedInvoiceFileDTO financialRequestFromInvoiceFile(FinancialRequestInvoiceFileDTO requestDTO, MultipartFile invoiceFile, BigDecimal companyId, BigDecimal userId) {
        validateSellerProfileComplete(requestDTO.getSellerCompanyId(), "financialRequestFromInvoiceFile");

        ParsedInvoiceFileDTO parsedInvoiceFile = invoiceFileParserService.parse(invoiceFile);

        FinancialRequestWithoutFilesDTO fullRequest = FinancialRequestWithoutFilesDTO.builder().creditAccountsId(requestDTO.getCreditAccountsId()).sellerCompanyId(requestDTO.getSellerCompanyId()).providerBranchId(requestDTO.getProviderBranchId()).invoiceTotalAmount(parsedInvoiceFile.getInvoiceTotalAmount()).invoiceRequestAmount(requestDTO.getInvoiceRequestAmount()).requestedDueDate(requestDTO.getRequestedDueDate()).orderName(requestDTO.getOrderName()).invoices(parsedInvoiceFile.getInvoices()).build();

        financialRequestWithoutFiles(fullRequest, companyId, userId);
        return parsedInvoiceFile;
    }

    @Transactional
    public void financialTransferRequestWithoutFiles(FinancialTransferRequestWithoutFilesDTO requestDTO, BigDecimal companyId, BigDecimal userId) {
        validateSellerProfileComplete(requestDTO.getSellerCompanyId(), "financialTransferRequestWithoutFiles");

        FinancialRequestTransferDTO transferDto = mapToFinancialRequestTransferDTO(requestDTO);
        List<MultipartFile> emptyFiles = Collections.nCopies(transferDto.getInvoices().size(), null);
        financialRequestTransfer(transferDto, emptyFiles, companyId, userId);
    }

    @Transactional
    public ParsedInvoiceFileDTO financialTransferRequestFromInvoiceFile(FinancialTransferRequestFromInvoiceFileDTO requestDTO, MultipartFile invoiceFile, BigDecimal companyId, BigDecimal userId) {
        validateSellerProfileComplete(requestDTO.getSellerCompanyId(), "financialTransferRequestFromInvoiceFile");

        ParsedInvoiceFileDTO parsedInvoiceFile = invoiceFileParserService.parse(invoiceFile);

        FinancialRequestTransferDTO transferDto = FinancialRequestTransferDTO.builder().parentFinancingRequestsId(requestDTO.getParentFinancingRequestsId()).sellerCompanyId(requestDTO.getSellerCompanyId()).providerBranchId(requestDTO.getProviderBranchId()).invoiceTotalAmount(parsedInvoiceFile.getInvoiceTotalAmount()).invoiceRequestAmount(requestDTO.getInvoiceRequestAmount()).orderName(requestDTO.getOrderName()).accountWithdrawalPermitBase64(null).invoices(parsedInvoiceFile.getInvoices().stream().map(item -> toTransferInvoiceItem(item.getInvoiceNo(), item.getInvoiceDate(), item.getInvoiceAmount(), item.getTaxId())).toList()).build();

        List<MultipartFile> emptyFiles = Collections.nCopies(transferDto.getInvoices().size(), null);
        financialRequestTransfer(transferDto, emptyFiles, companyId, userId);
        return parsedInvoiceFile;
    }

    private FinancialRequestDTO mapToFinancialRequestDTO(FinancialRequestWithoutFilesDTO requestDTO) {
        List<FinancialRequestDTO.InvoiceItem> invoiceItems = requestDTO.getInvoices().stream().map(item -> FinancialRequestDTO.InvoiceItem.builder().invoiceNo(blankToNull(item.getInvoiceNo())).invoiceDate(item.getInvoiceDate()).invoiceAmount(item.getInvoiceAmount()).taxId(item.getTaxId()).build()).toList();

        return FinancialRequestDTO.builder().creditAccountsId(requestDTO.getCreditAccountsId()).sellerCompanyId(requestDTO.getSellerCompanyId()).providerBranchId(requestDTO.getProviderBranchId()).invoiceTotalAmount(requestDTO.getInvoiceTotalAmount()).invoiceRequestAmount(requestDTO.getInvoiceRequestAmount()).requestedDueDate(requestDTO.getRequestedDueDate()).orderName(requestDTO.getOrderName()).invoices(invoiceItems).issuanceDeadlineAccepted(requestDTO.getIssuanceDeadlineAccepted()).build();
    }

    private FinancialRequestTransferDTO mapToFinancialRequestTransferDTO(FinancialTransferRequestWithoutFilesDTO requestDTO) {

        return FinancialRequestTransferDTO.builder().parentFinancingRequestsId(requestDTO.getParentFinancingRequestsId()).sellerCompanyId(requestDTO.getSellerCompanyId()).providerBranchId(requestDTO.getProviderBranchId()).invoiceTotalAmount(requestDTO.getInvoiceTotalAmount()).invoiceRequestAmount(requestDTO.getInvoiceRequestAmount()).orderName(requestDTO.getOrderName()).accountWithdrawalPermitBase64(null)

                .invoices(requestDTO.getInvoices().stream().map(item -> toTransferInvoiceItem(item.getInvoiceNo(), item.getInvoiceDate(), item.getInvoiceAmount(), item.getTaxId())).toList()).build();
    }

    private static FinancialRequestTransferDTO.InvoiceItem toTransferInvoiceItem(String invoiceNo, String invoiceDate, BigDecimal invoiceAmount, String taxId) {
        return FinancialRequestTransferDTO.InvoiceItem.builder().invoiceNo(blankToNull(invoiceNo)).invoiceDate(invoiceDate).invoiceAmount(invoiceAmount).taxId(taxId).build();
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static byte[] decodeBase64File(String base64Content) {
        String raw = normalizeBase64Content(base64Content);
        try {
            return Base64.getDecoder().decode(raw);
        } catch (IllegalArgumentException e) {
            throw new BaseException("رشته Base64 فایل نامعتبر است", INVALID_FILE_STRING.getCode(), fmt("decodeBase64File %s", e.getMessage()));
        }
    }

    private static String normalizeBase64Content(String base64Content) {
        String raw = base64Content.trim();
        int comma = raw.indexOf(',');
        if (raw.regionMatches(true, 0, "data:", 0, 5) && comma > 0) {
            raw = raw.substring(comma + 1).trim();
        }
        return raw.replaceAll("\\s+", "");
    }

    private void saveAccountWithdrawalPermitDoc(BigDecimal financingRequestId, String accountWithdrawalPermitBase64) {
        if (accountWithdrawalPermitBase64 == null || accountWithdrawalPermitBase64.isBlank()) {
            return;
        }
        decodeBase64File(accountWithdrawalPermitBase64);
        String normalizedBase64 = normalizeBase64Content(accountWithdrawalPermitBase64);

        FinancingCompanyDoc doc = FinancingCompanyDoc.builder().financingRequestId(financingRequestId).dcc(normalizedBase64).docName(ACCOUNT_WITHDRAWAL_PERMIT_DOC_NAME).docType(ACCOUNT_WITHDRAWAL_PERMIT_DOC_TYPE).build();
        financingCompanyDocRepository.save(doc);
    }


    @SneakyThrows
    @Transactional
    public void financialRequestTransfer(FinancialRequestTransferDTO requestDTO, List<MultipartFile> files, BigDecimal companyId, BigDecimal userId) {

        FinancingRequests parentFinancingRequest = financingRequestsRepository.findById(requestDTO.getParentFinancingRequestsId()).orElseThrow(() -> new BaseException("درخواست مالی مرجع یافت نشد", INVALID_REQUEST.getCode(), fmt("financialRequestTransfer parentFinancingRequestsId=%s companyId=%s", requestDTO.getParentFinancingRequestsId(), companyId)));


        if (parentFinancingRequest.getBeneficiaryCompanyId().compareTo(companyId) != 0) {

            throw new BaseException("شما مجاز به عملیات انتقال روی این برات نیستید",
                    INVALID_REQUEST.getCode(), fmt("financialRequestTransfer companyId=%s BeneficiaryCompanyId=%s ", companyId, parentFinancingRequest.getBeneficiaryCompanyId()));

        }


        // Validate that invoices list and files list have the same size
        if (files == null || files.size() != requestDTO.getInvoices().size()) {
            throw new BaseException("تعداد فایل‌ها باید با تعداد فاکتورها برابر باشد", INVALID_REQUEST.getCode(), fmt("financialRequestTransfer companyId=%s parentId=%s filesSize=%s invoicesSize=%s", companyId, requestDTO.getParentFinancingRequestsId(), files != null ? files.size() : null, requestDTO.getInvoices().size()));
        }


        // Calculate sum of invoice amounts
        BigDecimal sumOfInvoiceAmounts = requestDTO.getInvoices().stream().map(FinancialRequestTransferDTO.InvoiceItem::getInvoiceAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        // Validate that sum of invoice amounts equals invoiceTotalAmount
        if (sumOfInvoiceAmounts.compareTo(requestDTO.getInvoiceTotalAmount()) != 0) {
            throw new BaseException(String.format("مجموع مبالغ فاکتورها (%s) باید با مبلغ کل فاکتور (%s) برابر باشد", sumOfInvoiceAmounts, requestDTO.getInvoiceTotalAmount()), INVALID_REQUEST.getCode(), fmt("financialRequestTransfer parentId=%s sumOfInvoiceAmounts=%s invoiceTotalAmount=%s", requestDTO.getParentFinancingRequestsId(), sumOfInvoiceAmounts, requestDTO.getInvoiceTotalAmount()));
        }

        CreditAccounts creditAccounts = null;
        Optional<CreditAccounts> byCreditAccounts = creditAccountsRepository.findByCompanyIdAndCreditTypeData(parentFinancingRequest.getBeneficiaryCompanyId(), BigDecimal.ONE);
        ScfPrograms scfProgram = null;

        if (!byCreditAccounts.isPresent()) {
            Optional<ScfPrograms> byCompanyIdScfPrograms = scfProgramsRepository.findByCompanyId(parentFinancingRequest.getBeneficiaryCompanyId());


            if (!byCompanyIdScfPrograms.isPresent()) {
                Optional<Company> byIdCompany = companyRepository.findById(parentFinancingRequest.getBeneficiaryCompanyId());

                if (!byIdCompany.isPresent()) {

                }
                ScfPrograms buildScfPrograms = ScfPrograms.builder().availableAmount(BigDecimal.ZERO).companyId(parentFinancingRequest.getBeneficiaryCompanyId()).status(BigDecimal.valueOf(1)).company(byIdCompany.get()).createDate(LocalDateTime.now()).totalLimit(BigDecimal.ZERO).utilizedAmount(BigDecimal.ZERO).build();

                scfProgram = scfProgramsRepository.saveAndFlush(buildScfPrograms);
            } else {
                scfProgram = byCompanyIdScfPrograms.get();
            }

            LocalDateTime localDateTime = LocalDateTime.now();

            Date date = Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant());

            CreditAccounts buildCreditAccounts = CreditAccounts.builder().creditAccountsId(creditRequestRepository.selectNextCreditRequestId()).creditType(BigDecimal.ONE).availableAmount(BigDecimal.ZERO).totalLimit(BigDecimal.ZERO)
//                    .creditAccountsId(BigDecimal.ONE).
                    .branchId(parentFinancingRequest.getBranchId()).startDate(date).endDate(date).company(scfProgram.getCompany()).companyId(parentFinancingRequest.getBeneficiaryCompanyId()).utilizedAmount(BigDecimal.ZERO).status(BigDecimal.ONE).scfProgramId(scfProgram.getScfProgramsId()).scfProgram(scfProgram).creditApprovalNo("0").creditApprovalDate(date).createDate(LocalDateTime.now()).creditApprovalDoc(new SerialBlob("None".getBytes(StandardCharsets.UTF_8))).build();

            creditAccounts = creditAccountsRepository.saveAndFlush(buildCreditAccounts);
        } else {

            creditAccounts = byCreditAccounts.get();
        }


        // Get and validate credit account
//        Optional<CreditAccounts> creditAccountOpt = creditAccountsRepository.findById(requestDTO.getCreditAccountsId());
//        if (!creditAccountOpt.isPresent()) {
//            throw new BaseException(
//                    "حد اعتباری یافت نشد",
//                    INVALID_REQUEST.getCode(),
//                    fmt("financialRequestTransfer creditAccountsId=%s companyId=%s parentId=%s",
//                            requestDTO.getCreditAccountsId(), companyId, requestDTO.getParentFinancingRequestsId()));
//        }
//        CreditAccounts creditAccount = creditAccountOpt.get();

        // Validate that credit account belongs to the same company
//        if (creditAccount.getCompanyId() == null || !creditAccount.getCompanyId().equals(companyId)) {
//            throw new BaseException(
//                    "حد اعتباری متعلق به شما نیست",
//                    INVALID_REQUEST.getCode(),
//                    fmt("financialRequestTransfer creditAccountsId=%s creditAccountCompanyId=%s tokenCompanyId=%s",
//                            requestDTO.getCreditAccountsId(), creditAccount.getCompanyId(), companyId));
//        }
//
//        // Validate that invoiceTotalAmount is less than or equal to availableAmount
//        BigDecimal availableAmount = creditAccount.getAvailableAmount();
//        if (availableAmount == null) {
//            availableAmount = BigDecimal.ZERO;
//        }

//        if (requestDTO.getInvoiceTotalAmount().compareTo(availableAmount) > 0) {
//            throw new BaseException(
//                    String.format("مبلغ درخواستی (%s) نمی‌تواند بیشتر از مبلغ موجود (%s) باشد",
//                            requestDTO.getInvoiceTotalAmount(), availableAmount),
//                    INVALID_REQUEST.getCode(),
//                    fmt("financialRequestTransfer creditAccountsId=%s requested=%s available=%s",
//                            requestDTO.getCreditAccountsId(), requestDTO.getInvoiceTotalAmount(), availableAmount));
//        }


        // Get seller company
        Optional<Company> sellerCompanyOpt = companyRepository.findById(requestDTO.getSellerCompanyId());
        if (!sellerCompanyOpt.isPresent()) {
            throw new BaseException("فروشنده یافت نشد", INVALID_REQUEST.getCode(), fmt("financialRequestTransfer sellerCompanyId=%s companyId=%s", requestDTO.getSellerCompanyId(), companyId));
        }
        Company sellerCompany = sellerCompanyOpt.get();


        long countOpenRequet = financingRequestsRepository.countByCompanyIdAndStatusOpen(sellerCompany.getCompanyId());

        if (countOpenRequet > 0) {
            throw new BaseException("شما درخواست مالی باز دارید و باید برای ثبت درخواست جدید درخواست قبلی بسته شده باشد", USER_NOT_FOUND.getCode(), fmt("financialRequestDiscount companyId=%s countOpenRequest=%s", companyId, countOpenRequet));
        }

        BigDecimal rootParentId = parentFinancingRequest.getRootParentFinancingRequestsId() == null ? parentFinancingRequest.getFinancingRequestsId() : parentFinancingRequest.getRootParentFinancingRequestsId();

        long countOpenByParent = financingRequestsRepository.countByParentFinancingRequestsIdAndStatusOpen(parentFinancingRequest.getFinancingRequestsId());
        if (countOpenByParent > 0) {
            throw new BaseException("روی رکورد اصلی درخواست باز وجود دارد و امکان ثبت درخواست جدید وجود ندارد", USER_NOT_FOUND.getCode(), fmt("financialRequestTransfer parentId=%s countOpenByParent=%s", parentFinancingRequest.getFinancingRequestsId(), countOpenByParent));
        }

//        long countOpenByRoot = financingRequestsRepository
//                .countByRootParentFinancingRequestsIdAndStatusOpen(rootParentId);
//        if (countOpenByRoot > 0) {
//            throw new BaseException("شما درخواست مالی باز دارید و باید برای ثبت درخواست جدید درخواست قبلی بسته شده باشد",
//                    USER_NOT_FOUND.getCode(),
//                    fmt("financialRequestTransfer rootParentId=%s countOpenByRoot=%s",
//                            rootParentId, countOpenByRoot));
//        }


        Company providerCompany = companyRepository.findById(BigDecimal.ONE).get();


        Optional<FinancingRequests> financingRequestsOpt = financingRequestsRepository.findById(requestDTO.getParentFinancingRequestsId());

        if (!financingRequestsOpt.isPresent()) {
            throw new BaseException("درخواست مالی یافت نشد", USER_NOT_FOUND.getCode(), fmt("financialRequestDiscount parentFinancingRequestsId=%s companyId=%s", requestDTO.getParentFinancingRequestsId(), companyId));
        }

        FinancingRequests financingRequests = financingRequestsOpt.get();
        //check discount condition
        assertParentFinancingRequestAllowsTransfer(financingRequests);


        FinancingAllocations byFinancingRequestsIdAndBeneficiaryCompanyId = financingAllocationsRepository.findByFinancingRequestsIdAndBeneficiaryCompanyId(financingRequests.getFinancingRequestsId(), financingRequests.getBeneficiaryCompanyId());

        if (requestDTO.getInvoiceRequestAmount().compareTo(byFinancingRequestsIdAndBeneficiaryCompanyId.getRemainingAmount()) > 0) {
            throw new BaseException("درخواست انتقال با مبلغ درخواستی امکان پذیر نیست", TRANSFER_AMOUNT_NOT_ALLOWED.getCode(), fmt("financialRequestDiscount discountAmount=%s remainingAmount=%s parentFinancingRequestsId=%s beneficiaryCompanyId=%s", requestDTO.getInvoiceTotalAmount(), byFinancingRequestsIdAndBeneficiaryCompanyId.getRemainingAmount(), financingRequests.getFinancingRequestsId(), financingRequests.getBeneficiaryCompanyId()));
        }


        // Create FinancingRequests record
        String draftTransferType = resolveChildDraftTransferType(requestDTO.getInvoiceRequestAmount(), parentFinancingRequest, requestDTO.getSellerCompanyId());

        FinancingRequests financingRequest = FinancingRequests.builder().creditAccountsId(creditAccounts.getCreditAccountsId()).creditAccounts(creditAccounts).beneficiaryCompanyId(requestDTO.getSellerCompanyId()).beneficiaryCompany(sellerCompany).requestedDueDate(financingRequests.getRequestedDueDate()).approvedDueDate(financingRequests.getApprovedDueDate()).requestedAmount(requestDTO.getInvoiceTotalAmount()).approvedAmount(requestDTO.getInvoiceRequestAmount()).orderName(requestDTO.getOrderName()).status(BigDecimal.ONE) // Initial status - adjust as needed
                .providerCompanyId(BigDecimal.ONE).providerCompany(providerCompany).creditType(BigDecimal.valueOf(4)).parentFinancingRequestsId(requestDTO.getParentFinancingRequestsId()).transferType(draftTransferType).rootParentFinancingRequestsId(rootParentId)

                .beneficiarySamatInquiry(BigDecimal.ZERO).beneficiarySamatInquiryCount(BigDecimal.ZERO).beneficiarySamcheckInquiry(BigDecimal.ZERO).beneficiarySamcheckInquiryCount(BigDecimal.ZERO)

//                .buyerSamcheckInquiry(BigDecimal.ZERO)
//                .buyerSamcheckInquiryCount(BigDecimal.ZERO)
//                .buyerSamatInquiry(BigDecimal.ZERO)
//                .buyerSamatInquiryCount(BigDecimal.ZERO)
                .branchId(parentFinancingRequest.getBranchId()).build();

        // Save financing request (this will generate the ID and CALL_REFERENCE_ID)
        financingRequest = financingRequestsRepository.save(financingRequest);


        // todo not need  doc
//        saveAccountWithdrawalPermitDoc(
//                financingRequest.getFinancingRequestsId(), requestDTO.getAccountWithdrawalPermitBase64());

        // Generate CALL_REFERENCE_ID if not generated by @PostPersist
//        if (financingRequest.getCallReferenceId() == null) {
//            financingRequest.generateCallReferenceId();
//            financingRequest = financingRequestsRepository.save(financingRequest);
//        }

        // Loop through invoices and create Invoices records
        for (int i = 0; i < requestDTO.getInvoices().size(); i++) {
            FinancialRequestTransferDTO.InvoiceItem invoiceItem = requestDTO.getInvoices().get(i);
            MultipartFile file = files.get(i);

            if (!verhoeffService.validateTaxId(invoiceItem.getTaxId())) {
                throw new BaseException(String.format("شماره منحصر بفرد مالیاتی وارد شده (%s) معتبر نیست ", invoiceItem.getTaxId()), INVALID_REQUEST.getCode(), fmt("financialRequest ParentFinancingRequestsId=%s TaxId=%s ", requestDTO.getParentFinancingRequestsId(), invoiceItem.getTaxId()));
            }


            LocalDate invoiceDate = parseDate(String.valueOf(oracleDateConverter.shamsiToGeorgian(invoiceItem.getInvoiceDate())));

            // Convert MultipartFile to byte[] and get file name
            byte[] invoiceDoc = null;
            String invoiceDocName = null;
            FileSignatureValidator.validateInvoiceAttachment(file);
            if (file != null && !file.isEmpty()) {
                try {
                    invoiceDoc = file.getBytes();
                    invoiceDocName = file.getOriginalFilename();
                    // Truncate file name if it exceeds 220 characters
                    if (invoiceDocName != null && invoiceDocName.length() > 220) {
                        invoiceDocName = invoiceDocName.substring(0, 220);
                    }
                } catch (Exception e) {
                    log.error("Error reading file for invoice {}", invoiceItem.getInvoiceNo(), e);
                    throw new BaseException("خطا در خواندن فایل فاکتور: " + invoiceItem.getInvoiceNo(), INVALID_REQUEST.getCode(), e, fmt("financialRequestTransfer invoiceNo=%s financingRequestsId=%s", invoiceItem.getInvoiceNo(), financingRequest.getFinancingRequestsId()));
                }
            }

            // Create Invoices record
            Invoices invoice = Invoices.builder().financingRequestsId(financingRequest.getFinancingRequestsId()).financingRequests(financingRequest).taxId(invoiceItem.getTaxId()).invoiceDate(invoiceDate).invoiceAmount(invoiceItem.getInvoiceAmount()).invoiceNo(invoiceItem.getInvoiceNo()).invoiceDoc(invoiceDoc).invoiceDocName(invoiceDocName).invoicesTaxStatus(BigDecimal.ZERO).invoicesTaxInquiryCount(BigDecimal.ZERO).build();

            invoicesRepository.save(invoice);
        }

        // Initialize workflow AFTER all invoices are saved - Buyer registers request
        workflowService.initializeWorkflowTransfer(financingRequest.getFinancingRequestsId(), userId);


        log.info("Financial request Transfer created successfully. FinancingRequestsId: {}, Invoices count: {}", financingRequest.getFinancingRequestsId(), requestDTO.getInvoices().size());
    }


    private void assertParentFinancingRequestAllowsTransfer(FinancingRequests parent) {
        if (parent == null || parent.getFinancingRequestsId() == null) {
            throw new BaseException("درخواست مالی مرجع نامعتبر است", INVALID_REQUEST.getCode(), fmt("assertParentFinancingRequestAllowsTransfer financingRequestId=%s", parent != null ? parent.getFinancingRequestsId() : null));
        }

        BigDecimal parentId = parent.getFinancingRequestsId();
        if (parent.getStatus() == null || parent.getStatus().compareTo(BigDecimal.valueOf(3)) != 0) {
            throw new BaseException("درخواست مالی اصلی در وضعیت مجاز انتقال نیست", INVALID_REQUEST.getCode(), fmt("assertParentFinancingRequestAllowsTransfer financingRequestsId=%s status=%s", parentId, parent.getStatus()));
        }

        long transferCount = financingTransfersRepository.countByFinancingRequestId(parent.getFinancingRequestsId());
        if (transferCount >= 2) {
            return;
        }

        if (parent.getCreatedDate() == null || parent.getRequestedDueDate() == null) {
            throw new BaseException("انتقال مجاز نیست: تاریخ ایجاد یا سررسید درخواست مالی مرجع ثبت نشده است", INVALID_REQUEST.getCode(), fmt("assertParentFinancingRequestAllowsTransfer financingRequestsId=%s createdDate=%s requestedDueDate=%s", parentId, parent.getCreatedDate(), parent.getRequestedDueDate()));
        }


    }


    private void assertParentFinancingRequestAllowsDiscount(FinancingRequests parent) {
        if (parent == null || parent.getFinancingRequestsId() == null) {
            throw new BaseException("درخواست مالی مرجع نامعتبر است", INVALID_REQUEST.getCode(), fmt("assertParentFinancingRequestAllowsTransfer financingRequestId=%s", parent != null ? parent.getFinancingRequestsId() : null));
        }

        BigDecimal parentId = parent.getRootParentFinancingRequestsId();
        if (parent.getStatus() == null || parent.getStatus().compareTo(BigDecimal.valueOf(3)) != 0) {
            throw new BaseException("درخواست مالی اصلی در وضعیت مجاز تنزیل  نیست", INVALID_REQUEST.getCode(), fmt("assertParentFinancingRequestAllowsTransfer financingRequestsId=%s status=%s", parentId, parent.getStatus()));
        }

        long transferCount = financingAllocationsRepository.countTransferAllocationsByParentFinancingRequestsId(parentId);
        if (transferCount >= 2) {
            return;
        }

        if (parent.getCreatedDate() == null || parent.getRequestedDueDate() == null) {
            throw new BaseException("انتقال مجاز نیست: تاریخ ایجاد یا سررسید درخواست مالی مرجع ثبت نشده است", INVALID_REQUEST.getCode(), fmt("assertParentFinancingRequestAllowsTransfer financingRequestsId=%s createdDate=%s requestedDueDate=%s", parentId, parent.getCreatedDate(), parent.getRequestedDueDate()));
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime createDate = parent.getCreatedDate();
        LocalDateTime dueDate = parent.getRequestedDueDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();

        long totalDays = ChronoUnit.DAYS.between(createDate, dueDate);
        if (totalDays <= 0) {
            throw new BaseException("انتقال مجاز نیست: بازه زمانی درخواست مالی مرجع نامعتبر است", INVALID_REQUEST.getCode(), fmt("assertParentFinancingRequestAllowsTransfer financingRequestsId=%s totalDays=%s createDate=%s dueDate=%s", parentId, totalDays, createDate, dueDate));
        }

        long elapsedDays = ChronoUnit.DAYS.between(createDate, now);
        long quarterDays = Math.max(1, (long) Math.ceil(totalDays / 4.0));
        if (elapsedDays < quarterDays) {
            throw new BaseException("انتقال مجاز نیست: باید حداقل یک‌ چهارم بازه زمانی گذشته باشد یا حداقل دو انتقال ثبت شده باشد", TRANSFER_NOT_ALLOWED.getCode(), fmt("assertParentFinancingRequestAllowsTransfer financingRequestsId=%s elapsedDays=%s quarterDays=%s totalDays=%s transferCount=%s", parentId, elapsedDays, quarterDays, totalDays, transferCount));
        }
    }

    private String resolveChildDraftTransferType(BigDecimal childAmount, FinancingRequests parent, BigDecimal allocationBeneficiaryCompanyId) {
        if (childAmount == null || parent == null) {
            return TRANSFER_TYPE_DRAFT_PARTIAL_DISCOUNTING;
        }
        BigDecimal rootAmount = resolveRootFinancingRequestAmount(parent);
        if (rootAmount == null) {
            return TRANSFER_TYPE_DRAFT_PARTIAL_DISCOUNTING;
        }
        return childAmount.compareTo(rootAmount) == 0 ? TRANSFER_TYPE_DRAFT_DISCOUNTING : TRANSFER_TYPE_DRAFT_PARTIAL_DISCOUNTING;
    }

    //    private String resolveChildDraftTransferType(
//            BigDecimal childAmount,
//            FinancingRequests parent,
//            BigDecimal allocationBeneficiaryCompanyId) {
//        if (childAmount == null || parent == null || parent.getFinancingRequestsId() == null) {
//            return TRANSFER_TYPE_DRAFT_PARTIAL_DISCOUNTING;
//        }
//        if (allocationBeneficiaryCompanyId != null) {
//            FinancingAllocations alloc = financingAllocationsRepository
//                    .findByFinancingRequestsIdAndBeneficiaryCompanyId(
//                            parent.getFinancingRequestsId(), allocationBeneficiaryCompanyId);
//            if (alloc != null && alloc.getRemainingAmount() != null) {
//                return childAmount.compareTo(alloc.getRemainingAmount()) == 0
//                        ? TRANSFER_TYPE_DRAFT_DISCOUNTING
//                        : TRANSFER_TYPE_DRAFT_PARTIAL_DISCOUNTING;
//            }
//        }
//        BigDecimal parentTotal = parent.getApprovedAmount() != null
//                ? parent.getApprovedAmount()
//                : parent.getRequestedAmount();
//        if (parentTotal == null) {
//            return TRANSFER_TYPE_DRAFT_PARTIAL_DISCOUNTING;
//        }
//        return childAmount.compareTo(parentTotal) == 0
//                ? TRANSFER_TYPE_DRAFT_DISCOUNTING
//                : TRANSFER_TYPE_DRAFT_PARTIAL_DISCOUNTING;
//    }
    private String resolveChildDraftDiscountType(BigDecimal childAmount, FinancingRequests parent, BigDecimal allocationBeneficiaryCompanyId) {
        if (childAmount == null || parent == null) {
            return DISCOUNT_TYPE_DRAFT_PARTIAL_DISCOUNTING;
        }
        BigDecimal rootAmount = resolveRootFinancingRequestAmount(parent);
        if (rootAmount == null) {
            return DISCOUNT_TYPE_DRAFT_PARTIAL_DISCOUNTING;
        }
        return childAmount.compareTo(rootAmount) == 0 ? DISCOUNT_TYPE_DRAFT_DISCOUNTING : DISCOUNT_TYPE_DRAFT_PARTIAL_DISCOUNTING;
    }

    private BigDecimal resolveRootFinancingRequestAmount(FinancingRequests parent) {
        if (parent == null || parent.getFinancingRequestsId() == null) {
            return null;
        }
        BigDecimal rootParentId = parent.getRootParentFinancingRequestsId() == null ? parent.getFinancingRequestsId() : parent.getRootParentFinancingRequestsId();

        if (rootParentId.equals(parent.getFinancingRequestsId())) {
            return parent.getApprovedAmount() != null ? parent.getApprovedAmount() : parent.getRequestedAmount();
        }

        return financingRequestsRepository.findById(rootParentId).map(root -> root.getApprovedAmount() != null ? root.getApprovedAmount() : root.getRequestedAmount()).orElse(null);
    }


//    private String resolveChildDraftDiscountType(
//            BigDecimal childAmount,
//            FinancingRequests parent,
//            BigDecimal allocationBeneficiaryCompanyId) {
//        if (childAmount == null || parent == null || parent.getFinancingRequestsId() == null) {
//            return DISCOUNT_TYPE_DRAFT_PARTIAL_DISCOUNTING;
//        }
//        if (allocationBeneficiaryCompanyId != null) {
//            FinancingAllocations alloc = financingAllocationsRepository
//                    .findByFinancingRequestsIdAndBeneficiaryCompanyId(
//                            parent.getFinancingRequestsId(), allocationBeneficiaryCompanyId);
//            if (alloc != null && alloc.getRemainingAmount() != null) {
//                return childAmount.compareTo(alloc.getRemainingAmount()) == 0
//                        ? DISCOUNT_TYPE_DRAFT_DISCOUNTING
//                        : DISCOUNT_TYPE_DRAFT_PARTIAL_DISCOUNTING;
//            }
//        }
//        BigDecimal parentTotal = parent.getApprovedAmount() != null
//                ? parent.getApprovedAmount()
//                : parent.getRequestedAmount();
//        if (parentTotal == null) {
//            return DISCOUNT_TYPE_DRAFT_PARTIAL_DISCOUNTING;
//        }
//        return childAmount.compareTo(parentTotal) == 0
//                ? DISCOUNT_TYPE_DRAFT_DISCOUNTING
//                : DISCOUNT_TYPE_DRAFT_PARTIAL_DISCOUNTING;
//    }


    @SneakyThrows
    @Transactional
    public void financialRequestDiscount(FinancialRequestDiscountDTO requestDTO, BigDecimal companyId, BigDecimal userId) {


        Company company = companyRepository.findById(companyId).orElseThrow(() -> new BaseException("شرکت یافت نشد", USER_NOT_FOUND.getCode(), fmt("financialRequestDiscount companyId=%s", companyId)));

        long countOpenRequet = financingRequestsRepository.countByCompanyIdAndStatusOpen(companyId);

        if (countOpenRequet > 0) {
            throw new BaseException("شما درخواست مالی باز دارید و باید برای ثبت درخواست جدید درخواست قبلی بسته شده باشد", USER_NOT_FOUND.getCode(), fmt("financialRequestDiscount companyId=%s countOpenRequest=%s", companyId, countOpenRequet));
        }


        Optional<FinancingRequests> financingRequestsOpt = financingRequestsRepository.findById(requestDTO.getParentFinancingRequestsId());

        if (!financingRequestsOpt.isPresent()) {
            throw new BaseException("درخواست مالی یافت نشد", USER_NOT_FOUND.getCode(), fmt("financialRequestDiscount parentFinancingRequestsId=%s companyId=%s", requestDTO.getParentFinancingRequestsId(), companyId));
        }

        FinancingRequests financingRequests = financingRequestsOpt.get();


        BigDecimal rootParentId = null;

        if (financingRequests.getRootParentFinancingRequestsId() == null) {
            rootParentId = requestDTO.getParentFinancingRequestsId();

        } else {
            rootParentId = financingRequests.getRootParentFinancingRequestsId();
        }


        //check discount condition
        assertParentFinancingRequestAllowsDiscount(financingRequests);


        FinancingAllocations byFinancingRequestsIdAndBeneficiaryCompanyId = financingAllocationsRepository.findByFinancingRequestsIdAndBeneficiaryCompanyId(financingRequests.getFinancingRequestsId(), financingRequests.getBeneficiaryCompanyId());

        if (requestDTO.getDiscountAmount().compareTo(byFinancingRequestsIdAndBeneficiaryCompanyId.getRemainingAmount()) > 0) {
            throw new BaseException("درخواست تنزیل با مبلغ درخواستی امکان پذیر نیست", USER_NOT_FOUND.getCode(), fmt("financialRequestDiscount discountAmount=%s remainingAmount=%s parentFinancingRequestsId=%s beneficiaryCompanyId=%s", requestDTO.getDiscountAmount(), byFinancingRequestsIdAndBeneficiaryCompanyId.getRemainingAmount(), financingRequests.getFinancingRequestsId(), financingRequests.getBeneficiaryCompanyId()));
        }


        Company parsianBank = companyRepository.findById(BigDecimal.ONE).get();

        CreditAccounts creditAccounts = creditAccountsRepository.findById(BigDecimal.ONE).get();


        String draftTransferType = resolveChildDraftDiscountType(requestDTO.getDiscountAmount(), financingRequests, financingRequests.getBeneficiaryCompanyId());

        FinancingRequests financingRequest = FinancingRequests.builder().creditAccountsId(creditAccounts.getCreditAccountsId())// buyer parsian bank
                .creditAccounts(creditAccounts).beneficiaryCompanyId(company.getCompanyId()).beneficiaryCompany(company).requestedDueDate(financingRequests.getRequestedDueDate()).requestedAmount(requestDTO.getDiscountAmount()).status(BigDecimal.ONE) // Initial status - adjust as needed
                .providerCompanyId(BigDecimal.ONE).providerCompany(parsianBank).creditType(BigDecimal.valueOf(5)).parentFinancingRequestsId(requestDTO.getParentFinancingRequestsId()).rootParentFinancingRequestsId(rootParentId).transferType(draftTransferType).beneficiarySamatInquiry(BigDecimal.ZERO).beneficiarySamatInquiryCount(BigDecimal.ZERO).beneficiarySamcheckInquiry(BigDecimal.ZERO).beneficiarySamcheckInquiryCount(BigDecimal.ZERO).approvedAmount(requestDTO.getDiscountAmount()).approvedDueDate(financingRequests.getApprovedDueDate())
//                .buyerSamcheckInquiry(BigDecimal.ZERO)
//                .buyerSamcheckInquiryCount(BigDecimal.ZERO)
//                .buyerSamatInquiry(BigDecimal.ZERO)
//                .buyerSamatInquiryCount(BigDecimal.ZERO)
                .branchId(financingRequests.getBranchId()).build();

        financingRequest = financingRequestsRepository.save(financingRequest);


        workflowService.initializeWorkflowDiscount(financingRequest.getFinancingRequestsId(), userId);

        log.info("Financial Discount request created successfully. FinancingRequestsId: {}", financingRequest.getFinancingRequestsId());
    }


    private LocalDate parseDate(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            throw new BaseException("تاریخ فاکتور نمی‌تواند خالی باشد", INVALID_REQUEST.getCode(), "parseDate dateStr=nullOrBlank");
        }

        try {
            String[] parts = dateStr.split("-");
            if (parts.length != 3) {
                throw new BaseException("فرمت تاریخ فاکتور باید YYYY/MM/DD باشد", INVALID_REQUEST.getCode(), fmt("parseDate dateStr=%s partsLength=%s", dateStr, parts.length));
            }

            int year = Integer.parseInt(parts[0]);
            int month = Integer.parseInt(parts[1]);
            int day = Integer.parseInt(parts[2]);

            return LocalDate.of(year, month, day);
        } catch (Exception e) {
            log.error("Error parsing date: {}", dateStr, e);
            throw new BaseException("خطا در پارس کردن تاریخ فاکتور: " + dateStr, INVALID_REQUEST.getCode(), e, fmt("parseDate dateStr=%s", dateStr));
        }
    }


    public CompanyResponseDTO searchCompanyByNationalId(String nationalId) {
        Optional<Company> companyOpt = companyRepository.findByNationalId(nationalId);

        if (companyOpt.isPresent()) {
            Company company = companyOpt.get();
            return CompanyResponseDTO.builder().companyId(company.getCompanyId()).companyName(company.getName()).companyCustomeName(company.getCustomeName()).bussinessIsComplete(company.getBussinessIsComplete()).signatureIsComplete(company.getSignatureIsComplete()).bankIsComplete(company.getBankIsComplete()).isBankCustomer(company.getIsBankCustomer()).build();
        }

        return null;
    }


    @Transactional
    public PageResponse<CreditRequestResponseDTO> getCreditRequests(BigDecimal companyId, int page, int size, Role role, BigDecimal creditTypeId) {


        log.info("Getting credit requests - role: {}, companyId: {},  page: {}, size: {}", role, companyId, page, size);

        // Default sorting

        String sortBy = "createDate";


        String sortDir = "DESC";


        // Create sort
        Sort sort = sortDir.equalsIgnoreCase("ASC") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<CreditRequest> creditRequestPage;


        creditRequestPage = creditRequestRepository.findByCompanyIdAndCreditType(companyId, creditTypeId, pageable);


        List<CreditRequestResponseDTO> dtos = creditRequestPage.getContent().stream().map(creditRequest -> {
            CreditRequestResponseDTO dto = creditRequest.toCreditRequestResponseDTO();


            if (creditRequest.getCompanyId() != null) {
                Optional<Company> buyerCompany = companyRepository.findById(creditRequest.getCompanyId());
                if (buyerCompany.isPresent()) {
                    dto.setBuyerCompanyName(buyerCompany.get().getName());
                    dto.setBuyerNationalId(buyerCompany.get().getNationalId());
                }
            }


            dto.setSellerCompanyName(dto.getCompanyName());
            dto.setSellerNationalId(dto.getNationalId());


            if (creditRequest.getScfProgramId() != null) {
                BigDecimal totalLimitSum = creditAccountsRepository.sumTotalLimitByScfProgramId(creditRequest.getScfProgramId());
                BigDecimal utilizedAmountSum = creditAccountsRepository.sumUtilizedAmountByScfProgramId(creditRequest.getScfProgramId());
                BigDecimal availableAmountSum = creditAccountsRepository.sumAvailableAmountByScfProgramId(creditRequest.getScfProgramId());
                long creditAccountsCount = creditAccountsRepository.countByScfProgramId(creditRequest.getScfProgramId());

                dto.setCreditAccountsTotalLimit(totalLimitSum);
                dto.setCreditAccountsUtilizedAmount(utilizedAmountSum);
                dto.setCreditAccountsAvailableAmount(availableAmountSum);
                dto.setCreditAccountsCount(creditAccountsCount);
            } else {
                // Set to zero if no scfProgramId
                dto.setCreditAccountsTotalLimit(BigDecimal.ZERO);
                dto.setCreditAccountsUtilizedAmount(BigDecimal.ZERO);
                dto.setCreditAccountsAvailableAmount(BigDecimal.ZERO);
                dto.setCreditAccountsCount(0L);
            }

            return dto;
        }).collect(Collectors.toList());

        // Build paginated response
        return PageResponse.<CreditRequestResponseDTO>builder().content(dtos).pageNumber(creditRequestPage.getNumber()).pageSize(creditRequestPage.getSize()).totalElements(creditRequestPage.getTotalElements()).totalPages(creditRequestPage.getTotalPages()).first(creditRequestPage.isFirst()).last(creditRequestPage.isLast()).build();
    }


    public PaymentResponseDTO pendingRequestsForPay(BigDecimal financialId, Long companyId, Long userId) {


        Optional<FinancingRequests> financingRequestsById = financingRequestsRepository.findByIdWithPayParties(financialId);

//        Optional<FinancingRequests> financingRequestsById = financingRequestsRepository.findById(financialId);

        if (!financingRequestsById.isPresent()) {

            throw new BaseException(NOT_FOUND_FINANCIAL_REQUEST_REQUEST_ERROR.getMessage(), NOT_FOUND_FINANCIAL_REQUEST_REQUEST_ERROR.getCode(), fmt("pendingRequestsForPay financialId=%s companyId=%s userId=%s", financialId, companyId, userId));

        }

        FinancingRequests financingRequests = financingRequestsById.get();

        BigDecimal status = financingRequests.getStatus();

        if (!(status.compareTo(BigDecimal.ONE) == 0 || status.compareTo(new BigDecimal("2")) == 0)) {
            throw new BaseException(NOT_VALID_STTAUS_FINANCIAL_REQUEST_REQUEST_ERROR.getMessage(), NOT_VALID_STTAUS_FINANCIAL_REQUEST_REQUEST_ERROR.getCode(), fmt("pendingRequestsForPay financialId=%s status=%s", financialId, status));
        }


        Optional<WorkflowState> byFinancingRequestsId = workflowStateRepository.findByFinancingRequestsId(financialId);

        if (!byFinancingRequestsId.isPresent()) {
            throw new BaseException(NOT_VALID_WORKFLOW_STEP_FINANCIAL_REQUEST_REQUEST_ERROR.getMessage(), NOT_VALID_WORKFLOW_STEP_FINANCIAL_REQUEST_REQUEST_ERROR.getCode(), fmt("pendingRequestsForPay financialId=%s missingWorkflowState", financialId));
        }

        WorkflowState workflowState = byFinancingRequestsId.get();

        BigDecimal currentStepId = workflowState.getCurrentStepId();

        Optional<WorkflowStep> workflowStepById = workflowStepRepository.findById(currentStepId);

        if (!workflowStepById.isPresent()) {
            throw new BaseException(NOT_VALID_WORKFLOW_STEP_FINANCIAL_REQUEST_REQUEST_ERROR.getMessage(), NOT_VALID_WORKFLOW_STEP_FINANCIAL_REQUEST_REQUEST_ERROR.getCode(), fmt("pendingRequestsForPay financialId=%s currentStepId=%s missingWorkflowStep", financialId, currentStepId));
        }

        WorkflowStep workflowStep = workflowStepById.get();

        String[] allowedActions = workflowStep.getAllowedActions().split(",");

        boolean allowAction = false;
        for (String action : allowedActions) {
            if (action.trim().equalsIgnoreCase("PAY")) {
                allowAction = true;
            }
        }

        if (!allowAction) {
            throw new BaseException(NOT_ALLOW_PAY_FINANCIAL_REQUEST_REQUEST_ERROR.getMessage(), NOT_ALLOW_PAY_FINANCIAL_REQUEST_REQUEST_ERROR.getCode(), fmt("pendingRequestsForPay financialId=%s stepCode=%s allowedActions=%s", financialId, workflowStep.getStepCode(), workflowStep.getAllowedActions()));
        }

        Company sellerCompany = financingRequests.getBeneficiaryCompany();
        Company buyerCompany = financingRequests.getCreditAccounts() != null ? financingRequests.getCreditAccounts().getCompany() : null;

        Company providerCompany = financingRequests.getProviderCompany();

        PaymentNumberRequest paymentNumberRequest = PaymentNumberRequest.fromFinancingRequest(financingRequests, sellerCompany, buyerCompany, providerCompany);


        PaymentNumberResponse paymentNumberBlocking = eghtesadApiService.getPaymentNumberBlocking(paymentNumberRequest);

        String identifier = null;
        String requestid = null;
        String state = null;


        if (paymentNumberBlocking.getStatus().getStatusCode() == 200 && paymentNumberBlocking.getResult().getStatus().getStatusCode() == 200) {

            if (Integer.parseInt(paymentNumberBlocking.getResult().getData().getResCode()) == 1) {


                identifier = paymentNumberBlocking.getResult().getData().getInfo().getTpn();
                requestid = paymentNumberBlocking.getResult().getData().getInfo().getRequestId();
                state = paymentNumberBlocking.getResult().getData().getInfo().getState();


            } else if (Integer.parseInt(paymentNumberBlocking.getResult().getData().getResCode()) == 20008) {

                PublishMyRequestsRequest buildPublishRequestInquiryRequest = PublishMyRequestsRequest.builder().nationalNumber(sellerCompany.getNationalId()).build();

                PublishMyRequestsResponse publishMyRequestsResponse = eghtesadApiService.getpublishMyRequests(buildPublishRequestInquiryRequest);

                if (publishMyRequestsResponse.getStatus().getStatusCode() == 200 && publishMyRequestsResponse.getResult().getStatus().getStatusCode() == 200 && Integer.parseInt(publishMyRequestsResponse.getResult().getData().getResCode()) == 1) {


                    List<PublishMyRequestsResponse.Result.ResultData.RequestInfo> info = publishMyRequestsResponse.getResult().getData().getInfo();

                    BigDecimal amount = paymentNumberRequest.amount;
                    String expectedSepamCode = paymentNumberRequest.getSepamCode();
                    PublishMyRequestsResponse.Result.ResultData.RequestInfo matchedInfo = null;

                    if (info != null) {
                        for (PublishMyRequestsResponse.Result.ResultData.RequestInfo requestInfo : info) {
                            if (requestInfo == null || !requestInfo.getState().equals("WP")) {
                                continue;
                            }
                            if (BigDecimal.valueOf(Long.parseLong(requestInfo.getAmount())).compareTo(amount) == 0 && buyerCompany.getNationalId().equals(requestInfo.getIssuerNN())) {
                                matchedInfo = requestInfo;
                                break;
                            }
                        }
                    }

                    if (matchedInfo == null) {
                        throw new BaseException(PAYMENT_NUMBER_ERROR.getMessage(), PAYMENT_NUMBER_ERROR.getCode(), fmt("pendingRequestsForPay financialId=%s sepamCode=%s notFoundInPublishMyRequests", financialId, expectedSepamCode));
                    }

                    identifier = matchedInfo.getTpn();
                    requestid = matchedInfo.getRequestId();
                    state = matchedInfo.getState();

                } else {
                    throw new BaseException(paymentNumberBlocking.getResult().getData().getResMessage(), Integer.parseInt(paymentNumberBlocking.getResult().getData().getResCode()), fmt("pendingRequestsForPay financialId=%s paymentNumber resCode=%s resMessage=%s", financialId, paymentNumberBlocking.getResult().getData().getResCode(), paymentNumberBlocking.getResult().getData().getResMessage()));
                }


            } else {
                throw new BaseException(paymentNumberBlocking.getResult().getData().getResMessage(), Integer.parseInt(paymentNumberBlocking.getResult().getData().getResCode()), fmt("pendingRequestsForPay financialId=%s paymentNumber resCode=%s resMessage=%s", financialId, paymentNumberBlocking.getResult().getData().getResCode(), paymentNumberBlocking.getResult().getData().getResMessage()));
            }

        } else {
            throw new BaseException(paymentNumberBlocking.getResult().getData().getResMessage(), Integer.parseInt(paymentNumberBlocking.getResult().getData().getResCode()), fmt("pendingRequestsForPay financialId=%s paymentNumber resCode=%s resMessage=%s info=null", financialId, paymentNumberBlocking.getResult().getData().getResCode(), paymentNumberBlocking.getResult().getData().getResMessage()));
        }

//        if (data.getInfo() == null) {
//            if (data.getResCode() != null && data.getResMessage() != null) {
//                throw new BaseException(data.getResMessage(), Integer.parseInt(data.getResCode()),
//                        fmt("pendingRequestsForPay financialId=%s paymentNumber resCode=%s resMessage=%s info=null",
//                                financialId, data.getResCode(), data.getResMessage()));
//
//            } else {
//                throw new BaseException(PAYMENT_NUMBER_ERROR.getMessage(), PAYMENT_NUMBER_ERROR.getCode(),
//                        fmt("pendingRequestsForPay financialId=%s paymentNumber info=null resCode/resMessage null",
//                                financialId));
//
//            }
//        } else if (Integer.parseInt(data.getResCode()) != 1) {
//            throw new BaseException(data.getResMessage(), Integer.parseInt(data.getResCode()),
//                    fmt("pendingRequestsForPay financialId=%s paymentNumber resCode=%s resMessage=%s",
//                            financialId, data.getResCode(), data.getResMessage()));
//        }

        String merchantId = iecProperties.getMerchantNo();
        String terminalId = iecProperties.getTermianlNo();
        String revertUrl = iecProperties.getCallBack();
        BigDecimal multiply = iecProperties.getGovamount().multiply(financingRequests.getApprovedAmount()).setScale(0, RoundingMode.UP);
        ZonedDateTime nowTehran = ZonedDateTime.now(ZoneId.of("Asia/Tehran"));
        String dateStr = nowTehran.format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String timeStr = nowTehran.format(DateTimeFormatter.ofPattern("HH:mm:ss"));


        BigDecimal feePayId = feePayRepository.selectNextFeePayId();
        String orderId = feePayId.toPlainString();

        /**
         * if stam fee less then 20000 set 20000 for pass ipg payment
         */
//        int stampCoast = 0;
//
//        if (multiply.intValue() < 15000) {
//            stampCoast = 15000;
//        } else {
        int stampCoast = multiply.intValue();
//        }


        String iecSignPlaintext = buildIecIpgSignTransactionPlaintext(merchantId, terminalId, orderId, revertUrl, stampCoast, dateStr, timeStr, identifier);

        final String signHexLower;


        log.error("BaratService: pendingRequestsForPay iecSignPlaintext={}", iecSignPlaintext);

        try {
            byte[] mac = hMacGeneratorSHA2(iecSignPlaintext, hexStringToByteArray(iecProperties.getKey()));
            signHexLower = bytesToHex(mac).toLowerCase();
        } catch (Exception e) {
            log.error("IEC IPG HMAC failed: {}", e.getMessage(), e);
            throw new BaseException(PAYMENT_NUMBER_API_ERROR.getMessage(), PAYMENT_NUMBER_API_ERROR.getCode(), e, fmt("pendingRequestsForPay financialId=%s feePayId=%s phase=iecSignHmac", financialId, feePayId));
        }


        IECTransactionRequestDto ipgRequest = IECTransactionRequestDto.builder().merchantId(merchantId).terminalId(terminalId).orderId(orderId).revertUrl(revertUrl).transactionAmount(stampCoast).date(dateStr).time(timeStr).metadata(financingRequests.getSepamBaratNumber()).identifier(identifier).sign(signHexLower).build();


        IECTransactionResponseDto iecTxResponse = iecApiService.getTransactionRequestBlocking(ipgRequest);

        if (!IecTransactionStatus.isSuccess(iecTxResponse.getStatus())) {
            log.error("IEC transactionRequest failed: feePayId={} status={} message={} raw={}", feePayId, iecTxResponse.getStatus(), iecTxResponse.getStatusMessage(), iecTxResponse.getRawResponseText());
            String errformat = String.format("%s : %s", iecTxResponse.getStatus(), iecTxResponse.getStatusMessage());
            throw new BaseException(errformat, IPG_API_ERROR.getCode(), fmt("pendingRequestsForPay financialId=%s feePayId=%s iecTxStatus=%s raw=%s", financialId, feePayId, iecTxResponse.getStatus(), iecTxResponse.getRawResponseText()));
        }

        final String paysignHexLower;

        log.error("BaratService: pendingRequestsForPay paysignHexLower={}", iecTxResponse.getTransactionId());

        try {
            byte[] macpay = hMacGeneratorSHA2(iecTxResponse.getTransactionId(), hexStringToByteArray(iecProperties.getKey()));
            paysignHexLower = bytesToHex(macpay);
        } catch (Exception e) {
            log.error("IEC IPG HMAC failed: {}", e.getMessage(), e);
            throw new BaseException(PAYMENT_NUMBER_API_ERROR.getMessage(), PAYMENT_NUMBER_API_ERROR.getCode(), e, fmt("pendingRequestsForPay financialId=%s feePayId=%s phase=iecPaySignHmac", financialId, feePayId));
        }

        FeePay feePay = FeePay.builder().feePayId(feePayId).financingRequests(financingRequests).amount(multiply).txnDate(LocalDateTime.now(nowTehran.getZone())).createDate(LocalDateTime.now()).status(BigDecimal.valueOf(-1)).trackingCode(iecTxResponse.getTransactionId()).govId(identifier).requestId(requestid).state(state).build();

        feePayRepository.save(feePay);

        //TODO stateFa
        return PaymentResponseDTO.builder().state(state).stateFa(state).tpn(identifier).govId(requestid).transactionId(iecTxResponse.getTransactionId()).callBackUrl(iecProperties.getUrl() + "/pay").amount(multiply.longValue()).sign(paysignHexLower).build();


    }


    @Transactional
    public ConfirmResponseDTO payConfirm(IECPayTransactionDto iecPayTransactionDto) {


        String merchantId = iecProperties.getMerchantNo();
        String terminalId = iecProperties.getTermianlNo();

        String checkSign = buildIecIpgSignConfirmPlaintext(iecPayTransactionDto.getTransactionId(), merchantId, terminalId);


//        final String checkSignConfirm;
//
//        try {
//            byte[] macpay = hMacGeneratorSHA2(checkSign, hexStringToByteArray(iecProperties.getKey()));
//            checkSignConfirm = bytesToHex(macpay);
//        } catch (Exception e) {
//            log.error("IEC IPG HMAC failed: {}", e.getMessage(), e);
//            throw new BaseException(IPG_PAY_SIGN_NOT_AVLID_API_ERROR.getMessage(), IPG_PAY_SIGN_NOT_AVLID_API_ERROR.getCode());
//        }
//
//        if (!checkSignConfirm.toLowerCase().equals(iecPayTransactionDto.getSign().toLowerCase())) {
//            return ConfirmResponseDTO.builder()
//                    .isSuccess(false)
//                    .message(IPG_PAY_SIGN_NOT_AVLID_API_ERROR.getMessage())
//                    .build();
//        }


        Optional<FeePay> feePaybyId = feePayRepository.findById(BigDecimal.valueOf(Long.parseLong(iecPayTransactionDto.getOrderId())));


        if (feePaybyId.isEmpty()) {

            return ConfirmResponseDTO.builder().isSuccess(false).message("رکورد پرداخت برای این شماره سفارش یافت نشد").build();
        }

        FeePay feePay = feePaybyId.get();

        if (feePay.getStatus().compareTo(BigDecimal.valueOf(-1)) != 0) {


            return ConfirmResponseDTO.builder().isSuccess(false).message("برای این پرداخت قبلا نتیحه ثبت شده است و امکان ثبت مجدد وجود ندارد").build();
        }

        if (!IECPayTransactionDto.isSuccess(iecPayTransactionDto.getStatus())) {
            feePay.setStatus(BigDecimal.valueOf(Long.parseLong(iecPayTransactionDto.getStatus())));
            feePayRepository.save(feePay);


            return ConfirmResponseDTO.builder().isSuccess(false).message("پرداخت ناموفق").build();
        }

        FinancingRequests financingRequests = feePay.getFinancingRequests();


        String signConfirmPlaintext = buildIecIpgSignConfirmPlaintext(iecPayTransactionDto.getTransactionId(), merchantId, terminalId);

        final String signConfirm;

        try {
            byte[] macpay = hMacGeneratorSHA2(signConfirmPlaintext, hexStringToByteArray(iecProperties.getKey()));
            signConfirm = bytesToHex(macpay);
        } catch (Exception e) {
            log.error("IEC IPG HMAC failed: {}", e.getMessage(), e);
            throw new BaseException(PAYMENT_NUMBER_API_ERROR.getMessage(), PAYMENT_NUMBER_API_ERROR.getCode(), e, fmt("payConfirm feePayId=%s financingRequestsId=%s phase=confirmSignHmac", iecPayTransactionDto.getOrderId(), financingRequests != null ? financingRequests.getFinancingRequestsId() : null));
        }


        IECConfirmRequestDto buildConfirmRequestDto = IECConfirmRequestDto.builder().transactionId(iecPayTransactionDto.getTransactionId()).terminalId(terminalId).merchantId(merchantId).sign(signConfirm).build();

        IECTransactionResponseDto confirmRequestBlocking = iecApiService.getConfirmRequestBlocking(buildConfirmRequestDto);

        //TODO

//        if (!IecTransactionStatus.isSuccess(confirmRequestBlocking.getStatus())) {
//            log.error("IEC payConfirm failed: feePayId={} status={} message={} raw={}",
//                    feePay.getFeePayId(), confirmRequestBlocking.getStatus(), confirmRequestBlocking.getStatusMessage(),
//                    confirmRequestBlocking.getRawResponseText());
//
//            throw new BaseException(IPG_CONFIRM_API_ERROR.getMessage(), IPG_API_ERROR.getCode());
//        }


        workflowService.processAction(financingRequests.getFinancingRequestsId(), "PAY", "USER", BigDecimal.ZERO, "تاییدیه پرداخت تمیر مالیاتی توسط کاربر پرداخت کننده", null, null, null);

        feePay.setRrn(iecPayTransactionDto.getRrn());
        feePay.setTrace(iecPayTransactionDto.getTrace());
        feePay.setStatus(BigDecimal.ZERO);
        feePay.setConfirmDate(LocalDateTime.now());

        feePayRepository.save(feePay);


        return ConfirmResponseDTO.builder().isSuccess(true).message("پرداخت با موفقیت ثبت شد").amount(feePay.getAmount()).rrn(iecPayTransactionDto.getRrn()).trace(iecPayTransactionDto.getTrace()).payDate(feePay.getTxnDate()).build();


    }


    public byte[] hexStringToByteArray(String s) {
        int len = s.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(s.charAt(i), 16) << 4) + Character.digit(s.charAt(i + 1), 16));
        }
        return data;
    }

    public String bytesToHex(byte[] bytes) {
        char[] hexArray = "0123456789ABCDEF".toCharArray();
        char[] hexChars = new char[bytes.length * 2];
        for (int j = 0; j < bytes.length; j++) {
            int v = bytes[j] & 0xFF;
            hexChars[j * 2] = hexArray[v >>> 4];
            hexChars[j * 2 + 1] = hexArray[v & 0x0F];
        }
        return new String(hexChars);
    }

    public static byte[] hMacGeneratorSHA2(String signStr, byte[] key) throws Exception {
        SecretKey secretKey = new SecretKeySpec(key, "HmacSHA256");
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(secretKey);
        return mac.doFinal(signStr.getBytes(StandardCharsets.UTF_8));
    }


    private static String buildIecIpgSignTransactionPlaintext(String merchantId, String terminalId, String orderId, String revertUrl, int transactionAmount, String date, String time, String identifier) {
        return String.join("*", nullToEmpty(merchantId), nullToEmpty(terminalId), nullToEmpty(orderId), nullToEmpty(revertUrl), Integer.toString(transactionAmount), nullToEmpty(date), nullToEmpty(time), nullToEmpty(identifier));
    }

    private static String buildIecIpgSignConfirmPlaintext(String transactionId, String merchantId, String terminalId) {
        return String.join("*", nullToEmpty(transactionId), nullToEmpty(merchantId), nullToEmpty(terminalId)

        );
    }


    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    public static boolean isMultipleOfAssets(BigDecimal value, BigDecimal assetAmount) {
        return value.remainder(assetAmount).compareTo(BigDecimal.ZERO) == 0;
    }

}
