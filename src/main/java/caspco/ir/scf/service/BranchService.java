package caspco.ir.scf.service;

import caspco.ir.scf.dto.*;
import caspco.ir.scf.dto.GetAllWithdrawalConditionCustomersResponse.CreditConditionCustomerDTO;
import caspco.ir.scf.exception.AuthenticationException;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;
import caspco.ir.scf.model.*;
import caspco.ir.scf.model.type.IssuerPaidStatus;
import caspco.ir.scf.repository.*;
import caspco.ir.scf.service.api.ParsianApiService;
import caspco.ir.scf.util.OracleDateConverter;
import caspco.ir.scf.util.PersianDate;
import caspco.ir.scf.util.Role;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.sql.rowset.serial.SerialBlob;
import java.math.BigDecimal;
import java.sql.Blob;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static caspco.ir.scf.exception.ErrorCode.*;
import static caspco.ir.scf.exception.ExceptionLog.fmt;

@Service
@RequiredArgsConstructor
@Slf4j
public class BranchService {

    private final CreditRequestRepository creditRequestRepository;
    private final CreditAccountsRepository creditAccountsRepository;
    private final CompanyAccountsRepository companyAccountsRepository;
    private final CreditRequestStatusRepository creditRequestStatusRepository;
    private final CompanyRepository companyRepository;

    private final OracleDateConverter oracleDateConverter;

    private final FinancingRequestsRepository financingRequestsRepository;
    private final CompanySignatureRepository companySignatureRepository;
    private final FinancingSettelmentsRepository financingSettelmentsRepository;
    private final SettelmentsRepository settelmentsRepository;
    private final RepaymentsRepository repaymentsRepository;


    private final ParsianApiService parsianApiService;
    private final InvoicesRepository invoicesRepository;


    @Transactional
    public PageResponse<CreditRequestResponseDTO> getCreditRequests(
            BigDecimal companyId,
            BigDecimal status,
            int page,
            int size,
            String sortBy,
            String sortDir,
            Role role) {

        log.info("Getting credit requests - role: {}, companyId: {}, status: {}, page: {}, size: {}",
                role, companyId, status, page, size);

        // Default sorting
        if (sortBy == null || sortBy.isEmpty()) {
            sortBy = "createDate";
        }
        if (sortDir == null || sortDir.isEmpty()) {
            sortDir = "DESC";
        }

        // Create sort
        Sort sort = sortDir.equalsIgnoreCase("ASC")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<CreditRequest> creditRequestPage;

        // Role-based filtering
        if (role == Role.ADMIN) {
            // ADMIN: Get all requests (ignore companyId filter)
            if (status != null) {
                creditRequestPage = creditRequestRepository.findByStatus(status, pageable);
            } else {
                creditRequestPage = creditRequestRepository.findAll(pageable);
            }
        } else if (role == Role.BRANCH) {
            // BRANCH: Get only requests for this branch's company
            if (companyId == null) {
                log.warn("BRANCH role but companyId is null - returning empty page");
                creditRequestPage = creditRequestRepository.findAll(pageable);
                // Return empty results since we can't filter without companyId
            } else if (status != null) {
                creditRequestPage = creditRequestRepository.findByStatus(status, pageable);
            } else {
                creditRequestPage = creditRequestRepository.findAll(pageable);
            }
        } else {
            // Other roles: default to all requests
            log.warn("Unknown role: {} - returning all requests", role);
            creditRequestPage = creditRequestRepository.findAll(pageable);
        }

        // Convert to DTOs and enrich with CreditAccounts sums and company information
        List<CreditRequestResponseDTO> dtos = creditRequestPage.getContent().stream()
                .map(creditRequest -> {
                    CreditRequestResponseDTO dto = creditRequest.toCreditRequestResponseDTO();

                    // Fetch buyer company information (from CreditRequest.companyId)
                    if (creditRequest.getCompanyId() != null) {
                        Optional<Company> buyerCompany = companyRepository.findById(creditRequest.getCompanyId());
                        if (buyerCompany.isPresent()) {
                            dto.setBuyerCompanyName(buyerCompany.get().getName());
                            dto.setBuyerNationalId(buyerCompany.get().getNationalId());
                        }
                    }

                    // Fetch seller company information (from ScfPrograms.company)
                    // The seller info is already in companyName and nationalId from toCreditRequestResponseDTO()
                    // Set explicit seller fields for clarity
                    dto.setSellerCompanyName(dto.getCompanyName());
                    dto.setSellerNationalId(dto.getNationalId());

                    // Calculate sums and count from CreditAccounts if scfProgramId exists
                    if (creditRequest.getScfProgramId() != null) {
                        BigDecimal totalLimitSum = creditAccountsRepository.sumTotalLimitByScfProgramId(
                                creditRequest.getScfProgramId());
                        BigDecimal utilizedAmountSum = creditAccountsRepository.sumUtilizedAmountByScfProgramId(
                                creditRequest.getScfProgramId());
                        BigDecimal availableAmountSum = creditAccountsRepository.sumAvailableAmountByScfProgramId(
                                creditRequest.getScfProgramId());
                        long creditAccountsCount = creditAccountsRepository.countByScfProgramId(
                                creditRequest.getScfProgramId());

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
                })
                .collect(Collectors.toList());

        // Build paginated response
        return PageResponse.<CreditRequestResponseDTO>builder()
                .content(dtos)
                .pageNumber(creditRequestPage.getNumber())
                .pageSize(creditRequestPage.getSize())
                .totalElements(creditRequestPage.getTotalElements())
                .totalPages(creditRequestPage.getTotalPages())
                .first(creditRequestPage.isFirst())
                .last(creditRequestPage.isLast())
                .build();
    }

    @Transactional
    public List<CustomerCreditRequestDTO> getCustomerCreditRequests(BigDecimal companyId, BigDecimal branchId, Role role) {
        List<CreditRequest> rows = (role == Role.BRANCH && branchId != null)
                ? creditRequestRepository.findByCompanyIdAndBranchIdOrderByCreateDateDesc(companyId, branchId)
                : creditRequestRepository.findByCompanyIdOrderByCreateDateDesc(companyId);

        return rows.stream().map(cr -> {
            String companyName = null;
            String nationalId = null;
            if (cr.getScfProgram() != null && cr.getScfProgram().getCompany() != null) {
                companyName = cr.getScfProgram().getCompany().getName();
                nationalId = cr.getScfProgram().getCompany().getNationalId();
            }
            String statusName = cr.getCreditRequestStatus() != null
                    ? cr.getCreditRequestStatus().getCreditAccountsStatusName() : null;
            String statusNameBranch = cr.getCreditRequestStatus() != null
                    ? cr.getCreditRequestStatus().getCreditAccountsStatusBname() : null;
            String creditTypeName = cr.getCreditTypeEntity() != null
                    ? cr.getCreditTypeEntity().getName() : null;
            String creditRequestTypeName = resolveCreditRequestTypeName(cr.getCreditRequestType());

            return CustomerCreditRequestDTO.builder()
                    .creditRequestId(cr.getCreditRequestId())
                    .companyId(cr.getCompanyId())
                    .companyName(companyName)
                    .nationalId(nationalId)
                    .branchId(cr.getBranchId())
                    .creditType(cr.getCreditType())
                    .creditTypeName(creditTypeName)
                    .status(cr.getStatus())
                    .statusName(statusName)
                    .statusNameBranch(statusNameBranch)
                    .creditRequestType(cr.getCreditRequestType())
                    .creditRequestTypeName(creditRequestTypeName)
                    .requestAmount(cr.getRequestAmount())
                    .userRequestAmount(cr.getUserRequestAmount())
                    .totalLimit(cr.getTotalLimit())
                    .utilizedAmount(cr.getUtilizedAmount())
                    .availableAmount(cr.getAvailableAmount())
                    .creditApprovalNo(cr.getCreditApprovalNo())
                    .creditApprovalDate(cr.getCreditApprovalDate())
                    .startDate(cr.getStartDate())
                    .endDate(cr.getEndDate())
                    .createDate(cr.getCreateDate())
                    .build();
        }).collect(Collectors.toList());
    }

    @Transactional
    public List<CustomerCreditAccountDTO> getCustomerCreditAccounts(BigDecimal companyId, BigDecimal branchId, Role role) {
        List<CreditAccounts> rows = (role == Role.BRANCH && branchId != null)
                ? creditAccountsRepository.findByCompanyIdAndBranchIdOrderByCreateDateDesc(companyId, branchId)
                : creditAccountsRepository.findByCompanyIdOrderByCreateDateDesc(companyId);

        return rows.stream().map(ca -> {
            String companyName = null;
            String nationalId = null;
            String scfProgramCode = null;
            if (ca.getScfProgram() != null) {
                scfProgramCode = ca.getScfProgram().getProgramCode();
                if (ca.getScfProgram().getCompany() != null) {
                    companyName = ca.getScfProgram().getCompany().getName();
                    nationalId = ca.getScfProgram().getCompany().getNationalId();
                }
            }
            String statusName = ca.getCreditAccountsStatus() != null
                    ? ca.getCreditAccountsStatus().getCreditAccountsStatusName() : null;
            String statusNameBranch = ca.getCreditAccountsStatus() != null
                    ? ca.getCreditAccountsStatus().getCreditAccountsStatusEname() : null;
            String creditTypeName = ca.getCreditTypeEntity() != null
                    ? ca.getCreditTypeEntity().getName() : null;

            return CustomerCreditAccountDTO.builder()
                    .creditAccountsId(ca.getCreditAccountsId())
                    .creditAccountsCode(ca.getCreditAccountsCode())
                    .companyId(ca.getCompanyId())
                    .companyName(companyName)
                    .nationalId(nationalId)
                    .scfProgramId(ca.getScfProgramId())
                    .scfProgramCode(scfProgramCode)
                    .branchId(ca.getBranchId())
                    .creditType(ca.getCreditType())
                    .creditTypeName(creditTypeName)
                    .status(ca.getStatus())
                    .statusName(statusName)
                    .statusNameBranch(statusNameBranch)
                    .totalLimit(ca.getTotalLimit())
                    .utilizedAmount(ca.getUtilizedAmount())
                    .availableAmount(ca.getAvailableAmount())
                    .creditApprovalNo(ca.getCreditApprovalNo())
                    .creditApprovalDate(ca.getCreditApprovalDate())
                    .startDate(ca.getStartDate())
                    .endDate(ca.getEndDate())
                    .createDate(ca.getCreateDate())
                    .build();
        }).collect(Collectors.toList());
    }

    @Transactional
    public PageResponse<CustomerFinancingRequestDTO> getCustomerFinancingRequests(
            BigDecimal companyId,
            BigDecimal branchId,
            BigDecimal status,
            BigDecimal creditType,
            int page,
            int size,
            String sortBy,
            String sortDir,
            Role role) {

        if (sortBy == null || sortBy.isEmpty()) sortBy = "createdDate";
        if (sortDir == null || sortDir.isEmpty()) sortDir = "DESC";

        Sort sort = sortDir.equalsIgnoreCase("ASC")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(page, size, sort);

        BigDecimal effectiveBranchId = (role == Role.BRANCH) ? branchId : null;

        Page<FinancingRequests> frPage = financingRequestsRepository.findByCustomerCompanyId(
                companyId, effectiveBranchId, status, creditType, pageable);

        List<CustomerFinancingRequestDTO> dtos = frPage.getContent().stream().map(fr -> {
            String buyerCompanyName = null;
            BigDecimal buyerCompanyId = null;
            if (fr.getCreditAccounts() != null) {
                buyerCompanyId = fr.getCreditAccounts().getCompanyId();
                if (fr.getCreditAccounts().getCompany() != null) {
                    buyerCompanyName = fr.getCreditAccounts().getCompany().getName();
                }
            }
            String beneficiaryCompanyName = fr.getBeneficiaryCompany() != null
                    ? fr.getBeneficiaryCompany().getName() : null;
            String creditTypeName = fr.getCreditTypeEntity() != null
                    ? fr.getCreditTypeEntity().getName() : null;
            String statusName = fr.getFinancingRequestsStatus() != null
                    ? fr.getFinancingRequestsStatus().getFinancingRequestsStatusName() : null;
            String statusEname = fr.getFinancingRequestsStatus() != null
                    ? fr.getFinancingRequestsStatus().getFinancingRequestsStatusEname() : null;
            String branchCode = fr.getProviderBranch() != null
                    ? fr.getProviderBranch().getBranchCode() : null;
            String branchName = fr.getProviderBranch() != null
                    ? fr.getProviderBranch().getBranchName() : null;

            return CustomerFinancingRequestDTO.builder()
                    .financingRequestsId(fr.getFinancingRequestsId())
                    .creditAccountsId(fr.getCreditAccountsId())
                    .buyerCompanyId(buyerCompanyId)
                    .buyerCompanyName(buyerCompanyName)
                    .beneficiaryCompanyId(fr.getBeneficiaryCompanyId())
                    .beneficiaryCompanyName(beneficiaryCompanyName)
                    .branchId(fr.getBranchId())
                    .branchCode(branchCode)
                    .branchName(branchName)
                    .creditType(fr.getCreditType())
                    .creditTypeName(creditTypeName)
                    .status(fr.getStatus())
                    .statusName(statusName)
                    .statusEname(statusEname)
                    .requestedAmount(fr.getRequestedAmount())
                    .approvedAmount(fr.getApprovedAmount())
                    .requestedDueDate(fr.getRequestedDueDate())
                    .sepamBaratNumber(fr.getSepamBaratNumber())
                    .transferType(fr.getTransferType())
                    .createdDate(fr.getCreatedDate())
                    .modifyDate(fr.getModifyDate())
                    .build();
        }).collect(Collectors.toList());

        return PageResponse.<CustomerFinancingRequestDTO>builder()
                .content(dtos)
                .pageNumber(frPage.getNumber())
                .pageSize(frPage.getSize())
                .totalElements(frPage.getTotalElements())
                .totalPages(frPage.getTotalPages())
                .first(frPage.isFirst())
                .last(frPage.isLast())
                .build();
    }

    private static String resolveCreditRequestTypeName(BigDecimal creditRequestType) {
        if (creditRequestType == null) return "نامشخص";
        return switch (creditRequestType.intValue()) {
            case 1 -> "صدور اولیه";
            case 2 -> "افزایش حد اعتباری";
            case 3 -> "تمدید مصوبه اعتباری";
            default -> "نامشخص";
        };
    }

    @Transactional
    public ReviewCreditResponseDTO reviewCreditRequest(ReviewCreditRequestDTO data, MultipartFile creditApprovalDoc) {

        Date startDate, endDate, creditApprovalDate;
        CreditAccounts creditAccounts = null;
        Optional<CreditRequest> creditRequestById = creditRequestRepository.findById(data.getCreditRequestId());


        if (!creditRequestById.isPresent()) {

            throw new BaseException(CREDIT_REQUEST_NOT_FOUND_ERROR.getMessage(),
                    CREDIT_REQUEST_NOT_FOUND_ERROR.getCode(),
                    fmt("reviewCreditRequest  CreditRequest not found CreditRequestId=%s ", data.getCreditRequestId()));


        }

        CreditRequest creditRequest = creditRequestById.get();


        if (creditRequest.getStatus().compareTo(BigDecimal.valueOf(2)) != 0) {

            throw new BaseException(CREDIT_REQUEST_STATUS_NOT_VALID_ERROR.getMessage(),
                    CREDIT_REQUEST_STATUS_NOT_VALID_ERROR.getCode(),
                    fmt("reviewCreditRequest  CreditRequest not valid sttaus CreditRequestId=%s  status=%s",
                            data.getCreditRequestId(), creditRequest.getStatus()));


        }


        Optional<CreditRequestStatus> byCreditAccountsStatusId
                = creditRequestStatusRepository.findByCreditAccountsStatusId(creditRequest.getStatus());

        if (!byCreditAccountsStatusId.isPresent()) {

            throw new BaseException(CREDIT_REQUEST_STATUS_NOT_FOUND_ERROR.getMessage(),
                    CREDIT_REQUEST_STATUS_NOT_FOUND_ERROR.getCode(),
                    fmt("reviewCreditRequest  CreditRequest not found status  CreditRequestId=%s ", data.getCreditRequestId()));


        }

        Blob creditApprovalDocBlob = null;
        if (creditApprovalDoc != null && !creditApprovalDoc.isEmpty()) {
            try {
                byte[] bytes = creditApprovalDoc.getBytes();
                creditApprovalDocBlob = new SerialBlob(bytes);
            } catch (Exception e) {
                log.error("Error converting image to BLOB", e);
                throw new AuthenticationException(ErrorCode.INVALID_REQUEST);
            }
        }


        CreditRequestStatus creditRequestStatus = byCreditAccountsStatusId.get();


        if (data.getIsSuccess()) {

            //TODO check image require is true
            if (creditApprovalDoc == null || creditApprovalDoc.isEmpty()) {
                throw new BaseException(CREDIT_REQUEST_DOC_ERROR.getMessage(),
                        CREDIT_REQUEST_DOC_ERROR.getCode(),
                        fmt("reviewCreditRequest  CreditRequest not valid doc  CreditRequestId=%s ", data.getCreditRequestId()));
            }

            String contentType = creditApprovalDoc.getContentType();
            if (contentType == null || (!contentType.startsWith("image/") && !contentType.equals("application/pdf"))) {
                log.warn("Invalid file type received: {}", contentType);
            }


            startDate = oracleDateConverter.shamsiToGeorgian(data.getStartDate());
            endDate = oracleDateConverter.shamsiToGeorgian(data.getEndDate());
            creditApprovalDate = oracleDateConverter.shamsiToGeorgian(data.getCreditApprovalDate());

            creditRequest.setStatus(creditRequestStatus.getNextStatusIsSuccess());
            creditRequest.setTotalLimit(data.getTotalLimitAmount());
            creditRequest.setAvailableAmount(data.getTotalLimitAmount());
            creditRequest.setStartDate(startDate);
            creditRequest.setEndDate(endDate);
            creditRequest.setCreditApprovalDate(creditApprovalDate);
            creditRequest.setCreditApprovalNo(data.getCreditApprovalNo());
            creditRequest.setCreditApprovalDoc(creditApprovalDocBlob);
            creditRequest.setModifyDate(LocalDateTime.now());

            // increase or reissue
            CreditAccounts buildCreditAccounts;


            /**
             * credit Account increase or reIssue
             */
            if (creditRequest.getCreditRequestType().compareTo(BigDecimal.ONE) != 0) {

                buildCreditAccounts = creditAccountsRepository.findByCompanyIdAndCreditTypeAndScfProgramId(
                        creditRequest.getCompanyId(),
                        creditRequest.getCreditType(),
                        creditRequest.getScfProgramId());


                if (creditRequest.getCreditRequestType().compareTo(BigDecimal.valueOf(2)) == 0) {

                    BigDecimal totalAmnt = buildCreditAccounts.getTotalLimit().add(data.getTotalLimitAmount());
                    buildCreditAccounts.setTotalLimit(totalAmnt);

                    buildCreditAccounts.setAvailableAmount(
                            totalAmnt.subtract(buildCreditAccounts.getUtilizedAmount()));
                } else {
                    buildCreditAccounts.setTotalLimit(data.getTotalLimitAmount());
                    buildCreditAccounts.setAvailableAmount(
                            data.getTotalLimitAmount().subtract(buildCreditAccounts.getUtilizedAmount()));
                }


                buildCreditAccounts.setStartDate(startDate);
                buildCreditAccounts.setEndDate(endDate);
                buildCreditAccounts.setCreditApprovalNo(data.getCreditApprovalNo());
                buildCreditAccounts.setCreditApprovalDate(creditApprovalDate);
                buildCreditAccounts.setCreditApprovalDoc(creditApprovalDocBlob);
                buildCreditAccounts.setModifyDate(LocalDateTime.now());


                /**
                 * new credit Account
                 */
            } else {


                buildCreditAccounts = CreditAccounts.builder()

                        .creditType(creditRequest.getCreditType())
                        .availableAmount(data.getTotalLimitAmount())
                        .totalLimit(data.getTotalLimitAmount())
                        .creditAccountsId(creditRequest.getCreditRequestId())
                        .branchId(creditRequest.getBranchId())
                        .startDate(startDate)
                        .endDate(endDate)
                        .company(creditRequest.getScfProgram().getCompany())
                        .companyId(creditRequest.getCompanyId())
                        .utilizedAmount(BigDecimal.ZERO)
                        .status(BigDecimal.ONE)
                        .scfProgramId(creditRequest.getScfProgramId())
                        .scfProgram(creditRequest.getScfProgram())
                        .creditApprovalNo(data.getCreditApprovalNo())
                        .creditApprovalDate(creditApprovalDate)
                        .createDate(LocalDateTime.now())
                        .creditApprovalDoc(creditApprovalDocBlob)
                        .build();
            }


            creditAccounts = creditAccountsRepository.saveAndFlush(buildCreditAccounts);

            /**
             *    reject request by bank
             */

        } else {
            creditRequest.setStatus(BigDecimal.valueOf(0));
            creditRequest.setMessage(data.getErrorText());
            creditRequest.setModifyDate(LocalDateTime.now());
        }

        CreditRequest savedCreditRequest = creditRequestRepository.saveAndFlush(creditRequest);

        // Build response - handle null creditAccounts for failure case
        if (data.getIsSuccess() && creditAccounts != null) {
            return new ReviewCreditResponseDTO(
                    data.getIsSuccess(),
                    data.getCreditRequestId(),
                    creditAccounts.getCreditAccountsCode(),
                    creditAccounts.getCreateDate()
            );
        } else {
            // For failure case, creditAccounts is null
            return new ReviewCreditResponseDTO(
                    data.getIsSuccess(),
                    data.getCreditRequestId(),
                    null,
                    null
            );
        }
    }

    public EstelamAsliResponseDTO getEstelamAsliCredit(BigDecimal inquiryCompanyId, BigDecimal creditRequestId, BigDecimal companyId, Role role) {


        Optional<Company> CompanyById = companyRepository.findById(inquiryCompanyId);
        if (!CompanyById.isPresent()) {
            throw new BaseException(NOT_FOUND_COMPANY_ERROR.getMessage(),
                    NOT_FOUND_COMPANY_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s companyId=%s role=%s", inquiryCompanyId, companyId, role));
        }


        Company company = CompanyById.get();


        Optional<CreditRequest> creditRequestById = creditRequestRepository.findById(creditRequestId);

        if (!creditRequestById.isPresent()) {
            throw new BaseException("در خواست حد اعتباری وجود ندارد",
                    CREDIT_REQUEST_STATUS_NOT_FOUND_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s creditRequestId=%s role=%s",
                            inquiryCompanyId, creditRequestId, role));

        }

        CreditRequest creditRequest = creditRequestById.get();

        if (creditRequest.getStatus().compareTo(BigDecimal.valueOf(2)) != 0) {
            throw new BaseException("در خواست حد اعتباری در وضعیت استعلام نمی باشد",
                    CREDIT_REQUEST_STATUS_NOT_FOUND_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s creditRequestId=%s role=%s",
                            inquiryCompanyId, creditRequestId, role));

        }


        if (creditRequest.getSamatInquiry() != null && creditRequest.getSamatInquiry().compareTo(BigDecimal.ONE) == 0) {
            throw new BaseException("در خواست حد اعتباری قبلا استعلام گرفته شده است",
                    CREDIT_REQUEST_STATUS_NOT_FOUND_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s creditRequestId=%s role=%s",
                            inquiryCompanyId, creditRequestId, role));
        }

        if (creditRequest.getSamatInquiry() != null && creditRequest.getSamatInquiryCount().compareTo(BigDecimal.valueOf(3)) > 0) {
            throw new BaseException("شما سقف تعدا د استعلام سمات را عبور کرئده اید",
                    CREDIT_REQUEST_STATUS_NOT_FOUND_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s creditRequestId=%s role=%s",
                            inquiryCompanyId, creditRequestId, role));
        }


        EstelamAsliResquestDTO estelamAsliResquestDTO = new EstelamAsliResquestDTO(0,
                company.getCompanyType().getDbValue(),
                Long.parseLong(company.getNationalId()), company.getName(), company.getName(), false);


        EstelamAsliResponseDTO estelamAsliResponseDTO = parsianApiService.estelamAsli(estelamAsliResquestDTO);


        if (!estelamAsliResponseDTO.isHasError()) {
            creditRequest.setSamatInquiry(BigDecimal.ONE);
        }
        creditRequest.setSamatInquiryCount(creditRequest.getSamatInquiryCount().add(BigDecimal.ONE));

        creditRequestRepository.saveAndFlush(creditRequest);

        return estelamAsliResponseDTO;


    }

    public EstelamAsliResponseDTO getEstelamAslifinancing(BigDecimal inquiryCompanyId, BigDecimal financingRequestsId, BigDecimal companyId, Role role) {


        Optional<Company> CompanyById = companyRepository.findById(inquiryCompanyId);
        if (!CompanyById.isPresent()) {
            throw new BaseException(NOT_FOUND_COMPANY_ERROR.getMessage(),
                    NOT_FOUND_COMPANY_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s companyId=%s role=%s", inquiryCompanyId, companyId, role));
        }


        Company company = CompanyById.get();

        Optional<FinancingRequests> FinancingRequestsById = financingRequestsRepository.findById(financingRequestsId);


        if (!FinancingRequestsById.isPresent()) {
            throw new BaseException("در خواست مالی وجود ندارد",
                    CREDIT_REQUEST_STATUS_NOT_FOUND_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s financingRequestsId=%s role=%s",
                            inquiryCompanyId, financingRequestsId, role));
        }


        FinancingRequests financingRequests = FinancingRequestsById.get();

        if (financingRequests.getStatus().compareTo(BigDecimal.valueOf(2)) != 0) {
            throw new BaseException("در خواست مالی در وضعیت استعلام نمی باشد",
                    CREDIT_REQUEST_STATUS_NOT_FOUND_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s financingRequestsId=%s role=%s",
                            inquiryCompanyId, financingRequestsId, role));

        }


        if (financingRequests.getBeneficiarySamatInquiry().compareTo(BigDecimal.ONE) == 0) {
            throw new BaseException("در خواست مالی قبلا استعلام گرفته شده است",
                    CREDIT_REQUEST_STATUS_NOT_FOUND_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s financingRequestsId=%s role=%s",
                            inquiryCompanyId, financingRequestsId, role));
        }

        if (financingRequests.getBeneficiarySamatInquiryCount().compareTo(BigDecimal.valueOf(3)) > 0) {
            throw new BaseException("شما سقف تعداد استعلام سمات را رد کرده اید",
                    CREDIT_REQUEST_STATUS_NOT_FOUND_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s financingRequestsId=%s role=%s",
                            inquiryCompanyId, financingRequestsId, role));
        }


        EstelamAsliResquestDTO estelamAsliResquestDTO = new EstelamAsliResquestDTO(0,
                company.getCompanyType().getDbValue(),
                Long.parseLong(company.getNationalId()), company.getName(), company.getName(), false);


        EstelamAsliResponseDTO estelamAsliResponseDTO = parsianApiService.estelamAsli(estelamAsliResquestDTO);


        if (estelamAsliResponseDTO.getErrors().size() == 0) {
            financingRequests.setBeneficiarySamatInquiry(BigDecimal.ONE);
        }
        financingRequests.setBeneficiarySamatInquiryCount(financingRequests.getBeneficiarySamatInquiryCount().add(BigDecimal.ONE));

        financingRequestsRepository.saveAndFlush(financingRequests);


        return estelamAsliResponseDTO;


    }


    public EstelamAsliResponseDTO getEstelamAsli(BigDecimal inquiryCompanyId, BigDecimal companyId, Role role) {


        Optional<Company> CompanyById = companyRepository.findById(inquiryCompanyId);
        if (!CompanyById.isPresent()) {
            throw new BaseException(NOT_FOUND_COMPANY_ERROR.getMessage(),
                    NOT_FOUND_COMPANY_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s companyId=%s role=%s", inquiryCompanyId, companyId, role));
        }


        Company company = CompanyById.get();


        EstelamAsliResquestDTO estelamAsliResquestDTO = new EstelamAsliResquestDTO(0,
                company.getCompanyType().getDbValue(),
                Long.parseLong(company.getNationalId()), company.getName(), company.getName(), false);


        EstelamAsliResponseDTO estelamAsliResponseDTO = parsianApiService.estelamAsli(estelamAsliResquestDTO);

        return estelamAsliResponseDTO;


    }


    public BouncedChequesByPersonInfoResponseDTO getBouncedChequesByPersonInfoFinancing(BigDecimal inquiryCompanyId,
                                                                                        BigDecimal financingRequestsId, BigDecimal companyId, Role role) {


        Optional<Company> CompanyById = companyRepository.findById(inquiryCompanyId);
        if (!CompanyById.isPresent()) {
            throw new BaseException(NOT_FOUND_COMPANY_ERROR.getMessage(),
                    NOT_FOUND_COMPANY_ERROR.getCode(),
                    fmt("getBouncedChequesByPersonInfo inquiryCompanyId=%s companyId=%s role=%s", inquiryCompanyId, companyId, role));
        }


        Company company = CompanyById.get();

        Optional<FinancingRequests> FinancingRequestsById = financingRequestsRepository.findById(financingRequestsId);

        if (!FinancingRequestsById.isPresent()) {
            throw new BaseException("در خواست مالی وجود ندارد",
                    CREDIT_REQUEST_STATUS_NOT_FOUND_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s financingRequestsId=%s role=%s",
                            inquiryCompanyId, financingRequestsId, role));
        }


        FinancingRequests financingRequests = FinancingRequestsById.get();

        if (financingRequests.getStatus().compareTo(BigDecimal.valueOf(2)) != 0) {
            throw new BaseException("در خواست مالی در وضعیت استعلام نمی باشد",
                    CREDIT_REQUEST_STATUS_NOT_FOUND_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s financingRequestsId=%s role=%s",
                            inquiryCompanyId, financingRequestsId, role));

        }


        if (financingRequests.getBeneficiarySamcheckInquiry().compareTo(BigDecimal.ONE) == 0) {
            throw new BaseException("در خواست مالی قبلا استعلام گرفته شده است",
                    CREDIT_REQUEST_STATUS_NOT_FOUND_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s financingRequestsId=%s role=%s",
                            inquiryCompanyId, financingRequestsId, role));
        }

        if (financingRequests.getBeneficiarySamcheckInquiryCount().compareTo(BigDecimal.valueOf(3)) > 0) {
            throw new BaseException("شما سقف تعداد استعلام سمات را رد کرده اید",
                    CREDIT_REQUEST_STATUS_NOT_FOUND_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s financingRequestsId=%s role=%s",
                            inquiryCompanyId, financingRequestsId, role));
        }

        BouncedChequesByPersonInfoRequestDTO bouncedChequesByPersonInfoRequestDTO =
                new BouncedChequesByPersonInfoRequestDTO(company.getNationalId(),
                        company.getCompanyType().getDbValue());


        BouncedChequesByPersonInfoResponseDTO bouncedChequesByPersonInfoResponseDTO =
                parsianApiService.bouncedChequesByPersonInfo(bouncedChequesByPersonInfoRequestDTO);


        if (bouncedChequesByPersonInfoResponseDTO.getErrors().size() == 0) {
            financingRequests.setBeneficiarySamcheckInquiry(BigDecimal.ONE);
        }
        financingRequests.setBeneficiarySamcheckInquiryCount(financingRequests.getBeneficiarySamcheckInquiryCount().add(BigDecimal.ONE));

        financingRequestsRepository.saveAndFlush(financingRequests);

        if (bouncedChequesByPersonInfoResponseDTO.getErrors().size() > 0) {
            throw new BaseException("مشتری دارای چک برگشتی میباشد",
                    CREDIT_REQUEST_STATUS_NOT_FOUND_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s financingRequestsId=%s role=%s",
                            inquiryCompanyId, financingRequestsId, role));
        }


        return bouncedChequesByPersonInfoResponseDTO;


    }

    public BouncedChequesByPersonInfoResponseDTO getBouncedChequesByPersonInfoCredit(BigDecimal inquiryCompanyId, BigDecimal creditRequestId, BigDecimal companyId, Role role) {


        Optional<Company> CompanyById = companyRepository.findById(inquiryCompanyId);
        if (!CompanyById.isPresent()) {
            throw new BaseException(NOT_FOUND_COMPANY_ERROR.getMessage(),
                    NOT_FOUND_COMPANY_ERROR.getCode(),
                    fmt("getBouncedChequesByPersonInfo inquiryCompanyId=%s companyId=%s role=%s", inquiryCompanyId, companyId, role));
        }


        Company company = CompanyById.get();


        Optional<CreditRequest> creditRequestById = creditRequestRepository.findById(creditRequestId);

        if (!creditRequestById.isPresent()) {
            throw new BaseException("در خواست حد اعتباری وجود ندارد",
                    CREDIT_REQUEST_STATUS_NOT_FOUND_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s creditRequestId=%s role=%s",
                            inquiryCompanyId, creditRequestId, role));

        }

        CreditRequest creditRequest = creditRequestById.get();

        if (creditRequest.getStatus().compareTo(BigDecimal.valueOf(2)) != 0) {
            throw new BaseException("در خواست حد اعتباری در وضعیت استعلام نمی باشد",
                    CREDIT_REQUEST_STATUS_NOT_FOUND_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s creditRequestId=%s role=%s",
                            inquiryCompanyId, creditRequestId, role));

        }


        if (creditRequest.getSamcheckInquiry().compareTo(BigDecimal.ONE) == 0) {
            throw new BaseException("در خواست حد اعتباری قبلا استعلام گرفته شده است",
                    CREDIT_REQUEST_STATUS_NOT_FOUND_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s creditRequestId=%s role=%s",
                            inquiryCompanyId, creditRequestId, role));
        }

        if (creditRequest.getSamatInquiryCount().compareTo(BigDecimal.valueOf(3)) > 0) {
            throw new BaseException("شما سقف تعدا د استعلام سمات را عبور کرئده اید",
                    CREDIT_REQUEST_STATUS_NOT_FOUND_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s creditRequestId=%s role=%s",
                            inquiryCompanyId, creditRequestId, role));
        }


        BouncedChequesByPersonInfoRequestDTO bouncedChequesByPersonInfoRequestDTO =
                new BouncedChequesByPersonInfoRequestDTO(company.getNationalId(),
                        company.getCompanyType().getDbValue());


        BouncedChequesByPersonInfoResponseDTO bouncedChequesByPersonInfoResponseDTO =
                parsianApiService.bouncedChequesByPersonInfo(bouncedChequesByPersonInfoRequestDTO);


        if (bouncedChequesByPersonInfoResponseDTO.getErrors().size() == 0) {
            creditRequest.setSamcheckInquiry(BigDecimal.ONE);
        }
        creditRequest.setSamcheckInquiryCount(creditRequest.getSamcheckInquiry().add(BigDecimal.ONE));

        creditRequestRepository.saveAndFlush(creditRequest);


        if (bouncedChequesByPersonInfoResponseDTO.getErrors().size() > 0) {
            throw new BaseException("مشتری دارای چک برگشتی میباشد",
                    CREDIT_REQUEST_STATUS_NOT_FOUND_ERROR.getCode(),
                    fmt("getEstelamAsli inquiryCompanyId=%s creditRequestId=%s role=%s",
                            inquiryCompanyId, creditRequestId, role));
        }

        return bouncedChequesByPersonInfoResponseDTO;


    }

    public BouncedChequesByPersonInfoResponseDTO getBouncedChequesByPersonInfo(BigDecimal inquiryCompanyId, BigDecimal companyId, Role role) {


        Optional<Company> CompanyById = companyRepository.findById(inquiryCompanyId);
        if (!CompanyById.isPresent()) {
            throw new BaseException(NOT_FOUND_COMPANY_ERROR.getMessage(),
                    NOT_FOUND_COMPANY_ERROR.getCode(),
                    fmt("getBouncedChequesByPersonInfo inquiryCompanyId=%s companyId=%s role=%s", inquiryCompanyId, companyId, role));
        }


        Company company = CompanyById.get();


        BouncedChequesByPersonInfoRequestDTO bouncedChequesByPersonInfoRequestDTO =
                new BouncedChequesByPersonInfoRequestDTO(company.getNationalId(),
                        company.getCompanyType().getDbValue());


        BouncedChequesByPersonInfoResponseDTO bouncedChequesByPersonInfoResponseDTO =
                parsianApiService.bouncedChequesByPersonInfo(bouncedChequesByPersonInfoRequestDTO);

        return bouncedChequesByPersonInfoResponseDTO;


    }


    @Transactional
    public List<CreditConditionCustomerDTO> updateCompanySignature(BigDecimal companyId, Role role) {
        log.info("updateCompanySignature for companyId: {}", companyId);
        List<CompanySignature> companySignatures = null;
        List<CompanySignature> updateCompanySignatures = null;
        // Verify company exists
        Company company = companyRepository.findById(companyId).orElseThrow(() -> new AuthenticationException(ErrorCode.USER_NOT_FOUND));


        CompanyAccounts byCompanyIdAAndStatusAndIsPrimary =
                companyAccountsRepository.findByCompanyIdAndStatusAndIsPrimary(companyId, BigDecimal.ONE, BigDecimal.ONE);

        GetAllWithdrawalConditionCustomersRequest allWithdrawalConditionCustomersRequest =
                new GetAllWithdrawalConditionCustomersRequest(byCompanyIdAAndStatusAndIsPrimary.getAccountNumber());

        GetAllWithdrawalConditionCustomersResponse allWithdrawalConditionCustomers =
                parsianApiService.getAllWithdrawalConditionCustomers(allWithdrawalConditionCustomersRequest);

        // Map response to entities and save
        if (allWithdrawalConditionCustomers != null) {
            companySignatures = allWithdrawalConditionCustomers.toEntities(companyId, company);

            // Save or merge company signatures based on COMPANY_ID, CONDITION_ID, and NATIONAL_CODE
            if (!companySignatures.isEmpty()) {
                company.setSignatureIsComplete(BigDecimal.ONE);
                List<CompanySignature> toSave = new ArrayList<>();

                for (CompanySignature signature : companySignatures) {
                    // Check if record exists with same COMPANY_ID, CONDITION_ID, and NATIONAL_CODE
                    CompanySignature existing = companySignatureRepository
                            .findByCompanyIdAndConditionIdAndNationalCode(
                                    signature.getCompanyId(),
                                    signature.getConditionId(),
                                    signature.getNationalCode()
                            );

                    if (existing != null) {
                        // Merge: update existing record
                        existing.setCif(signature.getCif());
                        existing.setClientName(signature.getClientName());
                        existing.setStatus(signature.getStatus());
                        existing.setPlace(signature.getPlace());
                        existing.setSignNeedNo(signature.getSignNeedNo());
                        existing.setStamp(signature.getStamp());
                        toSave.add(existing);
                        log.debug("updateCompanySignature Merging existing signature for companyId: {}, conditionId: {}, nationalCode: {}",
                                signature.getCompanyId(), signature.getConditionId(), signature.getNationalCode());
                    } else {
                        // New record: add to save list
                        toSave.add(signature);
                        log.debug(" updateCompanySignature Adding new signature for companyId: {}, conditionId: {}, nationalCode: {}",
                                signature.getCompanyId(), signature.getConditionId(), signature.getNationalCode());
                    }
                }

                if (!toSave.isEmpty()) {
                    updateCompanySignatures = companySignatureRepository.saveAll(toSave);
                    log.info("updateCompanySignature Saved/merged {} company signatures for companyId: {}", toSave.size(), companyId);
                }

                // If nationalCode matches company's NATIONAL_ID, get the clientTitle (required)
                if (company.getNationalId() != null) {
                    CompanySignature matchingSignature = companySignatures.stream()
                            .filter(signature -> company.getNationalId().equals(signature.getNationalCode()))
                            .findFirst()
                            .orElseThrow(() -> new BaseException(
                                    "صاحب امضای متناظر با کد ملی  یافت نشد", ErrorCode.INVALID_REQUEST.getCode(),
                                    fmt("updateCompanySignature nationalId=%s companyId=%s", company.getNationalId(), companyId)));


                    log.info("updateCompanySignatureFound matching signature for companyId: {} with nationalId: {}",
                            companyId, company.getNationalId());
                }
            }
        }

        return updateCompanySignatures.stream()
                .map(CompanySignature::toCreditConditionCustomerDTO)
                .collect(Collectors.toList());


    }


    public SettlementInquiryByTaxIdResponse getTaxInquiry(BigDecimal financingRequestsId, BigDecimal invoiceId, BigDecimal companyId, Role role) {

        Optional<Invoices> InvoicesbyId = invoicesRepository.findById(invoiceId);

        if (!InvoicesbyId.isPresent()) {
            throw new BaseException(
                    "درخواست مالی وجود ندارد", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("TaxInquiry not Present  InvoicesbyId=%s", InvoicesbyId));


        }

        Invoices invoices = InvoicesbyId.get();

        FinancingRequests financingRequest = financingRequestsRepository.findById(financingRequestsId)
                .orElseThrow(() -> new BaseException(
                        "درخواست مالی وجود ندارد", ErrorCode.INVALID_REQUEST.getCode(),
                        fmt("TaxInquiry financingRequestsId=%s not found", financingRequestsId)));

        if (invoices.getFinancingRequestsId() != null
                && invoices.getFinancingRequestsId().compareTo(financingRequestsId) != 0) {
            throw new BaseException(
                    "صورتحساب متعلق به این درخواست مالی نیست", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("TaxInquiry invoiceId=%s financingRequestsId=%s invoiceFinancingRequestsId=%s",
                            invoiceId, financingRequestsId, invoices.getFinancingRequestsId()));
        }

        if (invoices.getInvoicesTaxInquiryCount().compareTo(BigDecimal.valueOf(5)) > 0) {
            throw new BaseException(
                    "شما سقف تعداد استعلام از سامانه مودیان را رد کرده اید", MD_INQUIRY_LIMIT_EXCEED.getCode(),
                    fmt("TaxInquiry retry count is rate limie over for Inquiry  InvoicesbyId=%s Count=%s",
                            InvoicesbyId, invoices.getInvoicesTaxInquiryCount()));
        }


        BigDecimal status = financingRequest.getStatus();
        if (status.compareTo(BigDecimal.ONE) != 0
                && status.compareTo(BigDecimal.valueOf(2)) != 0) {
            throw new BaseException(
                    "درخواست مالی در وضعیت استعلام صورتحساب مالیاتی نیست", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("TaxInquiry not valid status for Inquiry  InvoicesbyId=%s status=%s",
                            InvoicesbyId, invoices.getInvoicesTaxStatus()));

        }


        if (invoices.getInvoicesTaxStatus().compareTo(BigDecimal.ONE) == 0) {
            throw new BaseException(
                    " شناسه منحصر بفرد مالیاتی قبلا از سامانه مودیان با موفقیت استعلام شده است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("TaxInquiry not valid   status for Inquiry  TaxId=%s status=%s",
                            invoices.getTaxId(), invoices.getInvoicesTaxStatus()));
        }


        SettlementInquiryByTaxIdRequest buildSettlementInquiryByTaxIdRequest = SettlementInquiryByTaxIdRequest.builder()
                .taxId(invoices.getTaxId())
                .build();

        SettlementInquiryByTaxIdResponse settlementInquiryByTaxIdResponse =
                parsianApiService.settlementInquiryByTaxIdBlock(buildSettlementInquiryByTaxIdRequest);

        if (settlementInquiryByTaxIdResponse.getStatus().getStatusCode() == 200
                && settlementInquiryByTaxIdResponse.getResult().getStatus().getStatusCode() == 200) {

            if (settlementInquiryByTaxIdResponse.getResult().getData().getExecutionStatus()) {


                // TODO check seller and buyer same national code ane tbille

                FinancingRequests fr =
                        financingRequestsRepository.findByIdWithSellerAndBuyerCompany(financingRequestsId).get();

//                FinancingRequests fr = invoices.getFinancingRequests();


                Company sellerCompany = fr.getBeneficiaryCompany();
                Company buyerCompany = fr.getCreditAccounts().getCompany();

                if (!sellerCompany.getNationalId().equals(
                        settlementInquiryByTaxIdResponse.getResult().getData().getResponse().getSellerEconomicNumber())) {

                    throw new BaseException(
                            "کد اقتصادی فروشنده استعلام شده از سامانه مودیان با ثبت شده در سیستم تطابق ندارد", ErrorCode.INVALID_REQUEST.getCode(),
                            fmt("TaxInquiry not same sellerCompany  NationalId=%s taxSellerEconomicNumber=%s",
                                    sellerCompany.getNationalId(),
                                    settlementInquiryByTaxIdResponse.getResult().getData().getResponse().getSellerEconomicNumber()));
                }


                if (!buyerCompany.getNationalId().equals(
                        settlementInquiryByTaxIdResponse.getResult().getData().getResponse().getBuyerEconomicNumber())) {
                    throw new BaseException(
                            "کد اقتصادی خریدار استعلام شده از سامانه مودیان با ثبت شده در سیستم تطابق ندارد", ErrorCode.INVALID_REQUEST.getCode(),
                            fmt("TaxInquiry not same buyerCompany  NationalId=%s taxBuyerEconomicNumber=%s",
                                    buyerCompany.getNationalId(),
                                    settlementInquiryByTaxIdResponse.getResult().getData().getResponse().getBuyerEconomicNumber()));
                }

                if (invoices.getInvoiceAmount().compareTo(settlementInquiryByTaxIdResponse.getResult().getData().getResponse().getTotalAmount()) != 0) {
                    throw new BaseException(
                            "مبلغ فاکتور اعلامی با مبلغ  استعلام شده از سامانه مودیان تطابق ندارد", ErrorCode.INVALID_REQUEST.getCode(),
                            fmt("TaxInquiry not same buyerCompany  NationalId=%s taxBuyerEconomicNumber=%s",
                                    buyerCompany.getNationalId(),
                                    settlementInquiryByTaxIdResponse.getResult().getData().getResponse().getBuyerEconomicNumber()));
                }

                //TODO status for success

                BigDecimal taxStatus = BigDecimal.ZERO;
                if (settlementInquiryByTaxIdResponse.getResult().getData().getResponse().getStatus() == 2 ||
                        settlementInquiryByTaxIdResponse.getResult().getData().getResponse().getStatus() == 3 ||
                        settlementInquiryByTaxIdResponse.getResult().getData().getResponse().getStatus() == 6) {

                    taxStatus = BigDecimal.ONE;
                }
                String description = String.valueOf(
                        settlementInquiryByTaxIdResponse.getResult().getData().getResponse().getStatus());

                invoices.setInvoicesTaxStatus(taxStatus);
                invoices.setInvoicesTaxStatusName(truncateDescription(description));

                BigDecimal inquiryCount = invoices.getInvoicesTaxInquiryCount();
                if (inquiryCount == null) {
                    inquiryCount = BigDecimal.ZERO;
                }
                invoices.setInvoicesTaxInquiryCount(inquiryCount.add(BigDecimal.ONE));

                invoicesRepository.save(invoices);
            } else {
                throw new BaseException(
                        "استعلام از سامانه مودیان ناموفق بود", ErrorCode.INVALID_REQUEST.getCode(),
                        fmt("TaxInquiry not same buyerCompany  financingRequestsId=%s invoiceid=%s",
                                financingRequestsId,
                                invoiceId));
            }


        } else {
            throw new BaseException(
                    "خطا در استعلام از سامانه مودیان", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("TaxInquiry not same buyerCompany  financingRequestsId=%s invoiceid=%s",
                            financingRequestsId,
                            invoiceId));
        }

        return settlementInquiryByTaxIdResponse;


    }


    @Transactional
    public PageResponse<CreditRequestResponseDTO> searchCreditRequest(
            BigDecimal companyId,
            Long barnchId,
            CreditSearchRequestDTO creditSearchRequestDTO,
            Role role) {


        String sortBy = "creditRequestId";

        String sortDir = "DESC";


        // Create sort
        Sort sort = sortDir.equalsIgnoreCase("ASC")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(creditSearchRequestDTO.getPage(), creditSearchRequestDTO.getSize(), sort);

        Page<CreditRequest> creditRequestPage;


        creditRequestPage = creditRequestRepository.searchCredit(
                creditSearchRequestDTO.getStatus(),
                creditSearchRequestDTO.getNationalId(),
                creditSearchRequestDTO.getCompanyName(),
                (creditSearchRequestDTO.getStartDate() == null ||
                        creditSearchRequestDTO.getStartDate().isBlank())
                        ? null
                        : oracleDateConverter.shamsiToGeorgian(
                        creditSearchRequestDTO.getStartDate()
                ),
                (creditSearchRequestDTO.getEndDate() == null ||
                        creditSearchRequestDTO.getEndDate().isBlank())
                        ? null
                        : oracleDateConverter.shamsiToGeorgian(
                        creditSearchRequestDTO.getEndDate()
                ),
                barnchId == null ? null : BigDecimal.valueOf(barnchId),
                pageable
        );


        // Convert to DTOs and enrich with CreditAccounts sums and company information
        List<CreditRequestResponseDTO> dtos = creditRequestPage.getContent().stream()
                .map(creditRequest -> {
                    CreditRequestResponseDTO dto = creditRequest.toCreditRequestResponseDTO();

                    // Fetch buyer company information (from CreditRequest.companyId)
                    if (creditRequest.getCompanyId() != null) {
                        Optional<Company> buyerCompany = companyRepository.findById(creditRequest.getCompanyId());
                        if (buyerCompany.isPresent()) {
                            dto.setBuyerCompanyName(buyerCompany.get().getName());
                            dto.setBuyerNationalId(buyerCompany.get().getNationalId());
                        }
                    }

                    // Fetch seller company information (from ScfPrograms.company)
                    // The seller info is already in companyName and nationalId from toCreditRequestResponseDTO()
                    // Set explicit seller fields for clarity
                    dto.setSellerCompanyName(dto.getCompanyName());
                    dto.setSellerNationalId(dto.getNationalId());

                    // Calculate sums and count from CreditAccounts if scfProgramId exists
                    if (creditRequest.getScfProgramId() != null) {
                        BigDecimal totalLimitSum = creditAccountsRepository.sumTotalLimitByScfProgramId(
                                creditRequest.getScfProgramId());
                        BigDecimal utilizedAmountSum = creditAccountsRepository.sumUtilizedAmountByScfProgramId(
                                creditRequest.getScfProgramId());
                        BigDecimal availableAmountSum = creditAccountsRepository.sumAvailableAmountByScfProgramId(
                                creditRequest.getScfProgramId());
                        long creditAccountsCount = creditAccountsRepository.countByScfProgramId(
                                creditRequest.getScfProgramId());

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
                })
                .collect(Collectors.toList());

        // Build paginated response
        return PageResponse.<CreditRequestResponseDTO>builder()
                .content(dtos)
                .pageNumber(creditRequestPage.getNumber())
                .pageSize(creditRequestPage.getSize())
                .totalElements(creditRequestPage.getTotalElements())
                .totalPages(creditRequestPage.getTotalPages())
                .first(creditRequestPage.isFirst())
                .last(creditRequestPage.isLast())
                .build();
    }


//    @Transactional
//    public List<SearchBaratResponseDTO> searchBartRequest(
//            BigDecimal companyId,
//            Long barnchId,
//            BaratSearchRequestDTO baratSearchRequestDTO,
//            Role role) {
//
//
//        String sortBy = "financingRequestsId";
//
//        String sortDir = "DESC";
//
//
//        // Create sort
//        Sort sort = sortDir.equalsIgnoreCase("ASC")
//                ? Sort.by(sortBy).ascending()
//                : Sort.by(sortBy).descending();
//
//        Pageable pageable = PageRequest.of(baratSearchRequestDTO.getPage(),
//                baratSearchRequestDTO.getSize(), sort);
//
//
//
//
//        List<BigDecimal> statuses = List.of(BigDecimal.ONE, BigDecimal.valueOf(2));
//
//
//
//
//
//        if (baratSearchRequestDTO.getStatus().compareTo(BigDecimal.ZERO) == 0) {
//            statuses = List.of(BigDecimal.ONE, BigDecimal.valueOf(2));
//        } else if (baratSearchRequestDTO.getStatus().compareTo(BigDecimal.ONE) == 0) {
//            statuses = List.of(BigDecimal.valueOf(3));
//        } else if (baratSearchRequestDTO.getStatus().compareTo(BigDecimal.valueOf(2)) == 0) {
//            statuses = List.of(BigDecimal.valueOf(4), BigDecimal.valueOf(6));
//        } else if (baratSearchRequestDTO.getStatus().compareTo(BigDecimal.valueOf(3)) == 0) {
//            statuses = List.of(BigDecimal.valueOf(5), BigDecimal.valueOf(7));
//        } else if (baratSearchRequestDTO.getStatus().compareTo(BigDecimal.valueOf(4)) == 0) {
//            statuses = List.of(BigDecimal.valueOf(8));
//        } else if (baratSearchRequestDTO.getStatus().compareTo(BigDecimal.valueOf(5)) == 0) {
//            statuses = List.of(BigDecimal.valueOf(9));
//        }
//
//
//        Page<FinancingRequests> financingRequestsPage = financingRequestsRepository.searchBarat(
//                statuses,
//                baratSearchRequestDTO.getBuyerNationalId(),
//                baratSearchRequestDTO.getSellerNationalId(),
//                baratSearchRequestDTO.getBuyerCompanyName(),
//                baratSearchRequestDTO.getSellerCompanyName(),
//                (baratSearchRequestDTO.getStartDate() == null ||
//                        baratSearchRequestDTO.getStartDate().isBlank())
//                        ? null
//                        : oracleDateConverter.shamsiToGeorgian(
//                        baratSearchRequestDTO.getStartDate()
//                ),
//                (baratSearchRequestDTO.getEndDate() == null ||
//                        baratSearchRequestDTO.getEndDate().isBlank())
//                        ? null
//                        : oracleDateConverter.shamsiToGeorgian(
//                        baratSearchRequestDTO.getEndDate()
//                ),
//                barnchId == null ? null : BigDecimal.valueOf(barnchId),
//                pageable
//        );
//
//
//        List<SearchBaratResponseDTO> financingRequestDTOs = financingRequestsPage.getContent().stream()
//                .map(this::mapToFinancingRequestDTO)
//                .collect(Collectors.toList());
//
//        return PageResponse.<FinancingRequestDTO>builder()
//                .content(financingRequestDTOs)
//                .pageNumber(financingRequestsPage.getNumber())
//                .pageSize(financingRequestsPage.getSize())
//                .totalElements(financingRequestsPage.getTotalElements())
//                .totalPages(financingRequestsPage.getTotalPages())
//                .first(financingRequestsPage.isFirst())
//                .last(financingRequestsPage.isLast())
//                .build();
//
//
//
//    }
//
//
//
//
//    private SearchBaratResponseDTO mapToFinancingRequestDTO(
//            FinancingRequests financingRequest) {
//        // Get seller company information
//        String sellerCompanyName = null;
//        String sellerNationalId = null;
//        if (financingRequest.getBeneficiaryCompany() != null) {
//            sellerCompanyName = financingRequest.getBeneficiaryCompany().getName();
//            sellerNationalId = financingRequest.getBeneficiaryCompany().getNationalId();
//        }
//
//        // Get buyer company information from CreditAccounts
//        BigDecimal buyerCompanyId = null;
//        String buyerCompanyName = null;
//        String buyerNationalId = null;
//
//        if (financingRequest.getCreditAccountsId() != null) {
//            CreditAccounts creditAccount = creditAccountsRepository.findById(financingRequest.getCreditAccountsId())
//                    .orElse(null);
//
//            if (creditAccount != null && creditAccount.getCompanyId() != null) {
//                buyerCompanyId = creditAccount.getCompanyId();
//
//                // Fetch buyer company details
//                Company buyerCompany = companyRepository.findById(buyerCompanyId).orElse(null);
//                if (buyerCompany != null) {
//                    buyerCompanyName = buyerCompany.getName();
//                    buyerNationalId = buyerCompany.getNationalId();
//                }
//            }
//        }
//
//
//        BigDecimal workflowStatusId = null;
//        String workflowStatusDescription = null;
//        String workflowStatusDescriptionForUser = null;
//        String workflowStateStatus = null;
//        String allowedActions = null;
//        String allowedRoles = null;
//        String confirmComments = null;
//        boolean isConfirmComments = false;
//
//
//        return FinancingRequestDTO.builder()
//                .financingRequestsId(financingRequest.getFinancingRequestsId())
//                .creditAccountsId(financingRequest.getCreditAccountsId())
//                .sellerCompanyId(financingRequest.getBeneficiaryCompanyId())
//                .sellerCompanyName(sellerCompanyName)
//                .sellerNationalId(sellerNationalId)
//                .buyerCompanyId(buyerCompanyId)
//                .buyerCompanyName(buyerCompanyName)
//                .buyerNationalId(buyerNationalId)
//                .requestedAmount(financingRequest.getRequestedAmount())
//                .requestedDueDate(financingRequest.getRequestedDueDate())
//                .status(financingRequest.getStatus())
//                .statusDescription(statusDescription)
//                .workflowStatusId(workflowStatusId)
//                .workflowStatusDescription(workflowStatusDescription)
//                .workflowStatusDescriptionForUser(workflowStatusDescriptionForUser)
//                .workflowStateStatus(workflowStateStatus)
//                .allowedActions(allowedActions)
//                .allowedRoles(allowedRoles)
//                .createdDate(financingRequest.getCreatedDate())
//                .modifyDate(financingRequest.getModifyDate())
//                .approvedAmount(financingRequest.getApprovedAmount())
//                .approvedDueDate(financingRequest.getApprovedDueDate())
//                .sepamBaratNumber(financingRequest.getSepamBaratNumber())
//                .coreDocNo(financingRequest.getCoreDocNo())
//                .coreGranteeFee(financingRequest.getCoreGranteeFee())
//                .callReferenceId("")
//                .creditTypeId(financingRequest.getCreditType())
//                .creditType(financingRequest.getCreditTypeEntity().getName())
//                .actionComment(confirmComments)
//                .actionCommentRequired(isConfirmComments)
//
//                .branchId(financingRequest.getBranchId())
//                .beneficiarySamatInquiry(financingRequest.getBeneficiarySamatInquiry())
//                .beneficiarySamcheckInquiry(financingRequest.getBeneficiarySamcheckInquiry())
//                .buyerSamatInquiry(financingRequest.getBuyerSamatInquiry())
//                .buyerSamcheckInquiry(financingRequest.getBuyerSamcheckInquiry())
//                .taxInquiryComplete(financingRequest.getTaxInquiryComplete())
//                .orderName(financingRequest.getOrderName())
//                .beneficiarySamatInquiryCount(financingRequest.getBeneficiarySamatInquiryCount())
//                .beneficiarySamcheckInquiryCount(financingRequest.getBeneficiarySamcheckInquiryCount())
//                .buyerSamatInquiryCount(financingRequest.getBuyerSamatInquiryCount())
//                .buyerSamcheckInquiryCount(financingRequest.getBuyerSamcheckInquiryCount())
//                .build();
//    }

    @Transactional
    public FinancingSettelments setSettelRequest(SetSettelRequestDTO request) {
        if (request == null || request.getFinancingRequestId() == null) {
            throw new BaseException("شناسه درخواست مالی الزامی است", INVALID_REQUEST.getCode(),
                    fmt("setSettelRequest financingRequestId is null"));
        }
        if (request.getSepamCode() == null || request.getSepamCode().isBlank()) {
            throw new BaseException("کد سپام الزامی است", INVALID_REQUEST.getCode(),
                    fmt("setSettelRequest sepamCode is blank financingRequestId=%s",
                            request.getFinancingRequestId()));
        }

        FinancingRequests financingRequest = financingRequestsRepository.findById(request.getFinancingRequestId())
                .orElseThrow(() -> new BaseException("درخواست مالی یافت نشد",
                        NOT_FOUND_FINANCIAL_REQUEST_REQUEST_ERROR.getCode(),
                        fmt("setSettelRequest not found financingRequestId=%s",
                                request.getFinancingRequestId())));

        if (financingRequest.getStatus() == null
                || (financingRequest.getStatus().compareTo(BigDecimal.valueOf(8)) != 0 && financingRequest.getStatus().compareTo(BigDecimal.valueOf(9)) != 0)) {
            throw new BaseException("وضعیت درخواست مالی برای ثبت درخواست تسویه معتبر نیست",
                    INVALID_REQUEST.getCode(),
                    fmt("setSettelRequest invalid status financingRequestId=%s status=%s",
                            request.getFinancingRequestId(), financingRequest.getStatus()));
        }

        if (financingRequest.getSepamBaratNumber() == null
                || !financingRequest.getSepamBaratNumber().equals(request.getSepamCode())) {
            throw new BaseException("کد سپام با درخواست مالی مطابقت ندارد",
                    INVALID_REQUEST.getCode(),
                    fmt("setSettelRequest sepamCode mismatch financingRequestId=%s requestSepamCode=%s financingSepamCode=%s",
                            request.getFinancingRequestId(), request.getSepamCode(),
                            financingRequest.getSepamBaratNumber()));
        }

        if(request.getIssuerPaidStatus()==null ||
                !List.of(IssuerPaidStatus.COMPLIANCE,IssuerPaidStatus.NON_COMPLIANCE).contains(request.getIssuerPaidStatus())) {
            throw new BaseException(INVALID_ISSUER_PAID_STATUS.getMessage(), INVALID_ISSUER_PAID_STATUS.getCode(),
                    fmt("issuer paid status of request is invalid financingRequestId=%s",
                            request.getFinancingRequestId()));
        }

        Optional<FinancingSettelments> settelmentsOptional = financingSettelmentsRepository.findByFinancingRequestId(financingRequest.getFinancingRequestsId());

        if(financingRequest.getStatus().compareTo(BigDecimal.valueOf(8)) == 0 && settelmentsOptional.isEmpty()) {
            FinancingSettelments settlement = FinancingSettelments.builder()
                    .financingRequestId(financingRequest.getFinancingRequestsId())
                    .issuerPaidStatus(request.getIssuerPaidStatus())
                    .build();

            return financingSettelmentsRepository.save(settlement);
        }


        if (financingRequest.getStatus().compareTo(BigDecimal.valueOf(9)) == 0 &&
                settelmentsOptional.isPresent() &&
                IssuerPaidStatus.NON_COMPLIANCE.equals(settelmentsOptional.get().getIssuerPaidStatus()) &&
                IssuerPaidStatus.COMPLIANCE.equals(request.getIssuerPaidStatus())) {
            settelmentsOptional.get().setIssuerPaidStatus(request.getIssuerPaidStatus());
            return financingSettelmentsRepository.save(settelmentsOptional.get());
        }

        throw new BaseException(INVALID_ISSUER_PAID_STATUS.getMessage(), INVALID_ISSUER_PAID_STATUS.getCode(),
                fmt("issuer paid status is invalid financingRequestId=%s",
                        request.getFinancingRequestId()));
    }

    @Transactional
    public Settelments insertSettelment(InsertSettelmentRequestDTO request) {
        if (request == null || request.getFinancingRequestsId() == null) {
            throw new BaseException("شناسه درخواست مالی الزامی است", INVALID_REQUEST.getCode(),
                    fmt("insertSettelment financingRequestsId is null"));
        }
        if (request.getFeeAmount() == null) {
            throw new BaseException("مبلغ کارمزد الزامی است", INVALID_REQUEST.getCode(),
                    fmt("insertSettelment feeAmount is null financingRequestsId=%s",
                            request.getFinancingRequestsId()));
        }
        if (request.getNetAmount() == null) {
            throw new BaseException("مبلغ پرداختی الزامی است", INVALID_REQUEST.getCode(),
                    fmt("insertSettelment netAmount is null financingRequestsId=%s",
                            request.getFinancingRequestsId()));
        }
        if (request.getCoreReferenceNo() == null || request.getCoreReferenceNo().isBlank()) {
            throw new BaseException("شماره سند کر الزامی است", INVALID_REQUEST.getCode(),
                    fmt("insertSettelment coreReferenceNo is blank financingRequestsId=%s",
                            request.getFinancingRequestsId()));
        }
        if (request.getCoreDate() == null) {
            throw new BaseException("تاریخ کر الزامی است", INVALID_REQUEST.getCode(),
                    fmt("insertSettelment coreDate is null financingRequestsId=%s",
                            request.getFinancingRequestsId()));
        }

        FinancingRequests financingRequest = financingRequestsRepository.findById(request.getFinancingRequestsId())
                .orElseThrow(() -> new BaseException("درخواست مالی یافت نشد",
                        NOT_FOUND_FINANCIAL_REQUEST_REQUEST_ERROR.getCode(),
                        fmt("insertSettelment not found financingRequestsId=%s",
                                request.getFinancingRequestsId())));

        if (financingRequest.getBeneficiaryCompanyId() == null) {
            throw new BaseException("شرکت ذینفع درخواست مالی مشخص نیست", INVALID_REQUEST.getCode(),
                    fmt("insertSettelment beneficiaryCompanyId is null financingRequestsId=%s",
                            request.getFinancingRequestsId()));
        }

        if (financingRequest.getApprovedAmount() == null) {
            throw new BaseException("مبلغ تایید شده درخواست مالی مشخص نیست", INVALID_REQUEST.getCode(),
                    fmt("insertSettelment approvedAmount is null financingRequestsId=%s",
                            request.getFinancingRequestsId()));
        }

        BigDecimal amount = request.getFeeAmount().add(request.getNetAmount());
        if (amount.compareTo(financingRequest.getApprovedAmount()) != 0) {
            throw new BaseException("جمع مبلغ کارمزد و مبلغ خالص باید برابر مبلغ تایید شده درخواست مالی باشد",
                    INVALID_REQUEST.getCode(),
                    fmt("insertSettelment amount mismatch financingRequestsId=%s feeAmount=%s netAmount=%s sum=%s approvedAmount=%s",
                            request.getFinancingRequestsId(),
                            request.getFeeAmount(),
                            request.getNetAmount(),
                            amount,
                            financingRequest.getApprovedAmount()));
        }

        String beneficiaryIban = resolveBeneficiaryIban(financingRequest);
        if (beneficiaryIban == null || beneficiaryIban.isBlank()) {
            throw new BaseException("شبا ذینفع یافت نشد", INVALID_REQUEST.getCode(),
                    fmt("insertSettelment beneficiaryIban not found financingRequestsId=%s beneficiaryCompanyId=%s beneficiaryIbanId=%s",
                            request.getFinancingRequestsId(),
                            financingRequest.getBeneficiaryCompanyId(),
                            financingRequest.getBeneficiaryIbanId()));
        }

        Settelments settelment = Settelments.builder()
                .financingRequestsId(financingRequest.getFinancingRequestsId())
                .beneficiaryCompanyId(financingRequest.getBeneficiaryCompanyId())
                .beneficiaryIban(beneficiaryIban)
                .feeAmount(request.getFeeAmount())
                .netAmount(request.getNetAmount())
                .amount(amount)
                .coreReferenceNo(request.getCoreReferenceNo().trim())
                .coreDate(request.getCoreDate())
                .status(BigDecimal.ONE)
                .build();

        Settelments saved = settelmentsRepository.save(settelment);
        financingRequestsRepository.updatefinancingRequestsIdStatus(
                financingRequest.getFinancingRequestsId(), BigDecimal.valueOf(9));
        return saved;
    }

    @Transactional
    public Repayments insertRepayment(InsertRepaymentRequestDTO request) {
        if (request == null || request.getFinancingRequestsId() == null) {
            throw new BaseException("شناسه درخواست مالی الزامی است", INVALID_REQUEST.getCode(),
                    fmt("insertRepayment financingRequestsId is null"));
        }
        if (request.getTotalDueAmount() == null
                || request.getInterestAmount() == null
                || request.getPenaltyAmount() == null
                || request.getPaidAmount() == null
                || request.getRemainingAmount() == null) {
            throw new BaseException("مبالغ بازپرداخت الزامی است", INVALID_REQUEST.getCode(),
                    fmt("insertRepayment amount fields missing financingRequestsId=%s",
                            request.getFinancingRequestsId()));
        }
        if (request.getPaidDate() == null || request.getPaidDate().isBlank()) {
            throw new BaseException("تاریخ پرداخت الزامی است", INVALID_REQUEST.getCode(),
                    fmt("insertRepayment paidDate is blank financingRequestsId=%s",
                            request.getFinancingRequestsId()));
        }
        if (request.getCoreReferenceNo() == null || request.getCoreReferenceNo().isBlank()) {
            throw new BaseException("شماره سند هسته الزامی است", INVALID_REQUEST.getCode(),
                    fmt("insertRepayment coreReferenceNo is blank financingRequestsId=%s",
                            request.getFinancingRequestsId()));
        }
        if (request.getStatus() == null
                || (request.getStatus().compareTo(BigDecimal.ZERO) != 0
                && request.getStatus().compareTo(BigDecimal.ONE) != 0)) {
            throw new BaseException("وضعیت باید 0 یا 1 باشد", INVALID_REQUEST.getCode(),
                    fmt("insertRepayment invalid status financingRequestsId=%s status=%s",
                            request.getFinancingRequestsId(), request.getStatus()));
        }

        FinancingRequests financingRequest = financingRequestsRepository.findById(request.getFinancingRequestsId())
                .orElseThrow(() -> new BaseException("درخواست مالی یافت نشد",
                        NOT_FOUND_FINANCIAL_REQUEST_REQUEST_ERROR.getCode(),
                        fmt("insertRepayment not found financingRequestsId=%s",
                                request.getFinancingRequestsId())));

        if (financingRequest.getStatus() == null
                || (financingRequest.getStatus().compareTo(BigDecimal.valueOf(8)) != 0
                && financingRequest.getStatus().compareTo(BigDecimal.valueOf(9)) != 0)) {
            throw new BaseException("وضعیت درخواست مالی برای ثبت بازپرداخت معتبر نیست",
                    INVALID_REQUEST.getCode(),
                    fmt("insertRepayment invalid financing status financingRequestsId=%s status=%s",
                            request.getFinancingRequestsId(), financingRequest.getStatus()));
        }

        if (financingRequest.getCreditType() == null
                || financingRequest.getCreditType().compareTo(BigDecimal.ONE) != 0) {
            throw new BaseException("نوع اعتبار درخواست مالی برای ثبت بازپرداخت معتبر نیست",
                    INVALID_REQUEST.getCode(),
                    fmt("insertRepayment invalid creditType financingRequestsId=%s creditType=%s",
                            request.getFinancingRequestsId(), financingRequest.getCreditType()));
        }

        if (repaymentsRepository.existsByFinancingRequestsId(request.getFinancingRequestsId())) {
            throw new BaseException("بازپرداخت این درخواست مالی قبلاً ثبت شده است",
                    INVALID_REQUEST.getCode(),
                    fmt("insertRepayment already exists financingRequestsId=%s",
                            request.getFinancingRequestsId()));
        }

        BigDecimal payerCompanyId = resolvePayerCompanyId(financingRequest);
        if (payerCompanyId == null) {
            throw new BaseException("شرکت پرداخت‌کننده یافت نشد", INVALID_REQUEST.getCode(),
                    fmt("insertRepayment payerCompanyId is null financingRequestsId=%s creditAccountsId=%s",
                            request.getFinancingRequestsId(), financingRequest.getCreditAccountsId()));
        }

        if (financingRequest.getApprovedAmount() == null) {
            throw new BaseException("مبلغ تایید شده درخواست مالی مشخص نیست", INVALID_REQUEST.getCode(),
                    fmt("insertRepayment approvedAmount is null financingRequestsId=%s",
                            request.getFinancingRequestsId()));
        }

        if (financingRequest.getRequestedDueDate() == null) {
            throw new BaseException("تاریخ سررسید درخواست مالی مشخص نیست", INVALID_REQUEST.getCode(),
                    fmt("insertRepayment requestedDueDate is null financingRequestsId=%s",
                            request.getFinancingRequestsId()));
        }

//        Date requestedDueDate = financingRequest.getRequestedDueDate();
//        LocalDate dueDate = requestedDueDate instanceof java.sql.Date
//                ? ((java.sql.Date) requestedDueDate).toLocalDate()
//                : requestedDueDate.toInstant().atZone(java.time.ZoneId.of("Asia/Tehran")).toLocalDate();

        Repayments repayment = Repayments.builder()
                .financingRequestsId(financingRequest.getFinancingRequestsId())
                .payerCompanyId(payerCompanyId)
                .totalDueAmount(request.getTotalDueAmount())
                .principalAmount(financingRequest.getApprovedAmount())
                .interestAmount(request.getInterestAmount())
                .penaltyAmount(request.getPenaltyAmount())
                .paidAmount(request.getPaidAmount())
                .remainingAmount(request.getRemainingAmount())
                .dueDate(financingRequest.getApprovedDueDate())
                .paidDate(request.getPaidDate().trim())
                .coreReferenceNo(request.getCoreReferenceNo().trim())
                .status(request.getStatus())
                .build();

        return repaymentsRepository.save(repayment);
    }

    private BigDecimal resolvePayerCompanyId(FinancingRequests financingRequest) {
        if (financingRequest.getCreditAccounts() != null
                && financingRequest.getCreditAccounts().getCompanyId() != null) {
            return financingRequest.getCreditAccounts().getCompanyId();
        }
        if (financingRequest.getCreditAccountsId() == null) {
            return null;
        }
        return creditAccountsRepository.findById(financingRequest.getCreditAccountsId())
                .map(CreditAccounts::getCompanyId)
                .orElse(null);
    }

    private String resolveBeneficiaryIban(FinancingRequests financingRequest) {
        if (financingRequest.getBeneficiaryIbanId() != null) {
            Optional<CompanyAccounts> accountOpt =
                    companyAccountsRepository.findById(financingRequest.getBeneficiaryIbanId());
            if (accountOpt.isPresent() && accountOpt.get().getIban() != null
                    && !accountOpt.get().getIban().isBlank()) {
                return accountOpt.get().getIban();
            }
        }
        CompanyAccounts primaryAccount = companyAccountsRepository.findByCompanyIdAndStatusAndIsPrimary(
                financingRequest.getBeneficiaryCompanyId(), BigDecimal.ONE, BigDecimal.ONE);
        return primaryAccount != null ? primaryAccount.getIban() : null;
    }

    private static final int TAX_STATUS_DESCRIPTION_MAX_LENGTH = 520;

    private static String truncateDescription(String description) {
        if (description == null) {
            return null;
        }
        if (description.length() <= TAX_STATUS_DESCRIPTION_MAX_LENGTH) {
            return description;
        }
        return description.substring(0, TAX_STATUS_DESCRIPTION_MAX_LENGTH);
    }

}
