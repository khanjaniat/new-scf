package caspco.ir.scf.service;

import caspco.ir.scf.dto.*;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;

import static caspco.ir.scf.exception.ErrorCode.INVALID_REQUEST;
import static caspco.ir.scf.exception.ExceptionLog.fmt;

import caspco.ir.scf.model.Company;
import caspco.ir.scf.model.CompanySignature;
import caspco.ir.scf.model.CreditAccounts;
import caspco.ir.scf.model.FinancingAllocations;
import caspco.ir.scf.model.FinancingCompanyDoc;
import caspco.ir.scf.model.FinancingRequests;
import caspco.ir.scf.model.FinancingRequestsDoc;
import caspco.ir.scf.model.FinancingRequestsDocSign;
import caspco.ir.scf.model.Invoices;
import caspco.ir.scf.model.ProviderBranch;
import caspco.ir.scf.model.WorkflowState;
import caspco.ir.scf.model.WorkflowStep;
import caspco.ir.scf.model.projection.FinancingRequestsIdWithIssuerPaidStatus;
import caspco.ir.scf.model.type.IssuerPaidStatus;
import caspco.ir.scf.repository.*;
import caspco.ir.scf.service.api.DssApiService;
import caspco.ir.scf.util.CertificateSubjectUtil;
import caspco.ir.scf.util.OracleDateConverter;
import caspco.ir.scf.util.Role;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.interactive.digitalsignature.PDSignature;
import org.apache.pdfbox.pdmodel.interactive.form.PDAcroForm;
import org.apache.pdfbox.pdmodel.interactive.form.PDField;
import org.apache.pdfbox.pdmodel.interactive.form.PDSignatureField;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class InvoiceService {

    @Value("${sign.check.certificateSerialNumber}")
    private Boolean checkSign;

    private static final long MAX_CONTRACT_SIGN_FILE_BYTES = 15 * 1024 * 1024L;

    private final InvoicesRepository invoicesRepository;
    private final FinancingRequestsRepository financingRequestsRepository;
    private final FinancingRequestsDocRepository financingRequestsDocRepository;
    private final FinancingRequestsDocSignRepository financingRequestsDocSignRepository;
    private final FinancingAllocationsRepository financingAllocationsRepository;
    private final FinancingTransfersRepository financingTransfersRepository;
    private final FinancingDiscountsRepository financingDiscountsRepository;
    private final CompanySignatureRepository companySignatureRepository;
    private final WorkflowStateRepository workflowStateRepository;
    private final WorkflowStepRepository workflowStepRepository;
    private final CreditAccountsRepository creditAccountsRepository;
    private final CreditRequestRepository creditRequestRepository;
    private final CompanyRepository companyRepository;
    private final WorkflowService workflowService;
    private final FinancingRequestSignatureStatusService financingRequestSignatureStatusService;
    private final DssApiService dssApiService;
    private final DigitalSignatureApiService digitalSignatureApiService;
    private final ProviderBranchRepository providerBranchRepository;
    private final OracleDateConverter oracleDateConverter;
    private final FinancingCompanyDocRepository financingCompanyDocRepository;
    private final FinancingSettelmentsRepository financingSettelmentsRepository;

    private static final BigDecimal ACCOUNT_WITHDRAWAL_PERMIT_DOC_TYPE = BigDecimal.ONE;

    @Transactional(readOnly = true)
    public InvoiceSystemSummaryDTO getInvoiceSystemSummary(String userRole, Long branchId) {
        BigDecimal branchIdFilter = null;
        Long registeredCompaniesCount = companyRepository.count();

        if ("BRANCH".equals(userRole) || "BRANCHM".equals(userRole) || "BRANCHH".equals(userRole)) {
            if (branchId == null) {
                throw new BaseException("شناسه شعبه در توکن وجود ندارد", ErrorCode.IDENTITY_INFORMATION_IS_INCOMPLETE.getCode(),
                        fmt("getInvoiceSystemSummary role=BRANCH branchId=null"));
            }
            branchIdFilter = BigDecimal.valueOf(branchId);
        }
//        else if ("ADMIN".equals(userRole)) {
//            registeredCompaniesCount = companyRepository.count();
//        }

        return InvoiceSystemSummaryDTO.builder()
                .financialRequestsByStatusAndCreditType(
                        financingRequestsRepository.countAllGroupedByStatusAndCreditType(branchIdFilter))
//                .financialRequestsByStatus(
//                        financingRequestsRepository.countAllGroupedByStatus(branchIdFilter))
//                .openFinancialRequestsByWorkflowStep(
//                        financingRequestsRepository.countOpenGroupedByWorkflowStep(branchIdFilter))
                .creditAccountsByStatusAndCreditType(
                        creditAccountsRepository.countAllGroupedByStatusAndCreditType(branchIdFilter))
                .creditAccountsNotCompleteByStatusAndCreditType(creditRequestRepository.countAllGroupedByStatusAndCreditType(branchIdFilter))
                .registeredCompaniesCount(registeredCompaniesCount)
                .build();
    }

    @Transactional(readOnly = true)
    public FinancialRequestSettlementHistoryDTO getFinancialRequestSettlementHistory(
            BigDecimal financingRequestId, String userRole, Long branchId) {
        FinancingRequests parent = financingRequestsRepository.findById(financingRequestId)
                .orElseThrow(() -> new BaseException("درخواست مالی یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("getFinancialRequestSettlementHistory financingRequestId=%s", financingRequestId)));

        List<BigDecimal> allowedStatuses = List.of(BigDecimal.valueOf(3), BigDecimal.valueOf(8), BigDecimal.valueOf(9));
        if (parent.getStatus() == null || !allowedStatuses.contains(parent.getStatus())) {
            throw new BaseException("تاریخچه فقط برای وضعیت‌های 3، 8 و 9 قابل مشاهده است",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("getFinancialRequestSettlementHistory financingRequestId=%s status=%s",
                            financingRequestId, parent.getStatus()));
        }

        if ("BRANCH".equals(userRole) || "BRANCHM".equals(userRole) || "BRANCHH".equals(userRole)) {
            if (branchId == null) {
                throw new BaseException("شناسه شعبه در توکن وجود ندارد", ErrorCode.IDENTITY_INFORMATION_IS_INCOMPLETE.getCode(),
                        fmt("getFinancialRequestSettlementHistory role=BRANCH branchId=null financingRequestId=%s",
                                financingRequestId));
            }
            BigDecimal requestBranchId = parent.getBranchId();
            if (requestBranchId == null || requestBranchId.compareTo(BigDecimal.valueOf(branchId)) != 0) {
                throw new BaseException("دسترسی به تاریخچه این درخواست برای شعبه جاری مجاز نیست",
                        ErrorCode.FORBIDDEN.getCode(),
                        fmt("getFinancialRequestSettlementHistory role=BRANCH tokenBranchId=%s requestBranchId=%s financingRequestId=%s",
                                branchId, requestBranchId, financingRequestId));
            }
        }

        List<FinancingRequests> discountRows =
                financingRequestsRepository.findByParentFinancingRequestsIdAndCreditTypeAndStatusInOrderByCreatedDateDesc(
                        financingRequestId, BigDecimal.valueOf(5), allowedStatuses);

        List<FinancingRequests> transferRows =
                financingRequestsRepository.findByParentFinancingRequestsIdAndCreditTypeAndStatusInOrderByCreatedDateDesc(
                        financingRequestId, BigDecimal.ONE, allowedStatuses);

        List<FinancingAllocations> allocationRows =
                financingAllocationsRepository.findByFinancingRequestsIdOrderByCreatedDateDesc(financingRequestId);

        FinancingAllocations baseAllocation = financingAllocationsRepository
                .findByFinancingRequestsIdAndBeneficiaryCompanyId(financingRequestId, parent.getBeneficiaryCompanyId());

        BigDecimal remainingAmount = baseAllocation != null ? baseAllocation.getRemainingAmount() : null;
        BigDecimal originalAmount = baseAllocation != null ? baseAllocation.getOriginalAmount() : parent.getRequestedAmount();

        List<FinancialRequestTransferLogDTO> transferLogs = financingTransfersRepository
                .findByFinancingRequestIdOrderByTransferDateDesc(financingRequestId).stream()
                .map(row -> {
                    FinancingAllocations fromAllocation = row.getFromAllocationId() != null
                            ? financingAllocationsRepository.findById(row.getFromAllocationId()).orElse(null)
                            : null;
                    BigDecimal fromCompanyId = fromAllocation != null ? fromAllocation.getBeneficiaryCompanyId() : null;
                    BigDecimal requestBranchId = resolveRequestBranchId(row.getFinancingRequestId());
                    return FinancialRequestTransferLogDTO.builder()
                            .financingTransfersId(row.getFinancingTransfersId())
                            .financingRequestId(row.getFinancingRequestId())
                            .fromAllocationId(row.getFromAllocationId())
                            .fromCompanyId(fromCompanyId)
                            .fromCompanyName(resolveCompanyName(fromCompanyId))
                            .toSellerId(row.getToSellerId())
                            .toSellerName(resolveCompanyName(row.getToSellerId()))
                            .branchId(requestBranchId)
                            .branchCode(resolveBranchCode(requestBranchId))
                            .branchName(resolveBranchName(requestBranchId))
                            .transferAmount(row.getTransferAmount())
                            .transferDate(row.getTransferDate())
                            .build();
                })
                .collect(Collectors.toList());

        return FinancialRequestSettlementHistoryDTO.builder()
                .financingRequestId(financingRequestId)
                .status(parent.getStatus())
                .statusName(getStatusDescription(parent.getStatus()))
                .originalAmount(originalAmount)
                .remainingAmount(remainingAmount)
                .discountHistory(mapHistoryRows(discountRows))
                .transferHistory(mapHistoryRows(transferRows))
                .allocationHistory(mapAllocationRows(allocationRows))
                .transferLogs(transferLogs)
                .build();
    }

    @Transactional(readOnly = true)
    public List<FinancialRequestAllocationIbanDTO> getAllocationIbanByFinancialRequestId(
            BigDecimal financingRequestId, String userRole, Long branchId) {
        validateBranchAccessForFinancialRequest(financingRequestId, userRole, branchId);

        return financingAllocationsRepository.findAllocationIbanRowsByFinancingRequestId(financingRequestId);
    }

    @Transactional(readOnly = true)
    public List<FinancialRequestAllocationIbanDTO> getAllocationIbanByFinancialRequestIdAll(
            BigDecimal financingRequestId, String userRole, Long branchId) {
        validateBranchAccessForFinancialRequest(financingRequestId, userRole, branchId);
        return financingAllocationsRepository.findAllocationIbanRowsByFinancingRequestIdAll(financingRequestId);
    }

    @Transactional(readOnly = true)
    public List<FinancingTransferDTO> getTransfersByFinancingRequestId(
            BigDecimal financingRequestId, String userRole, Long branchId) {
        validateBranchAccessForFinancialRequest(financingRequestId, userRole, branchId);
        return financingTransfersRepository
                .findByFinancingRequestIdOrderByTransferDateDesc(financingRequestId)
                .stream()
                .map(row -> {
                    FinancingAllocations fromAllocation = row.getFromAllocationId() != null
                            ? financingAllocationsRepository.findById(row.getFromAllocationId()).orElse(null)
                            : null;
                    BigDecimal fromCompanyId = fromAllocation != null ? fromAllocation.getBeneficiaryCompanyId() : null;
                    BigDecimal requestBranchId = resolveRequestBranchId(row.getFinancingRequestId());
                    return FinancingTransferDTO.builder()
                            .financingTransfersId(row.getFinancingTransfersId())
                            .financingRequestId(row.getFinancingRequestId())
                            .fromAllocationId(row.getFromAllocationId())
                            .fromCompanyId(fromCompanyId)
                            .fromCompanyName(resolveCompanyName(fromCompanyId))
                            .toSellerId(row.getToSellerId())
                            .toSellerName(resolveCompanyName(row.getToSellerId()))
                            .branchId(requestBranchId)
                            .branchCode(resolveBranchCode(requestBranchId))
                            .branchName(resolveBranchName(requestBranchId))
                            .transferAmount(row.getTransferAmount())
                            .transferDate(row.getTransferDate())
                            .build();
                })
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<FinancingDiscountDTO> getDiscountsByFinancingRequestId(
            BigDecimal financingRequestId, String userRole, Long branchId) {
        validateBranchAccessForFinancialRequest(financingRequestId, userRole, branchId);
        return financingDiscountsRepository
                .findByFinancingRequestIdOrderByDiscountDateDesc(financingRequestId)
                .stream()
                .map(row -> FinancingDiscountDTO.builder()
                        .financingDiscountsId(row.getFinancingDiscountsId())
                        .financingRequestId(row.getFinancingRequestId())
                        .allocationId(row.getAllocationId())
                        .providerId(row.getProviderId())
                        .providerName(resolveCompanyName(row.getProviderId()))
                        .discountAmount(row.getDiscountAmount())
                        .discountRate(row.getDiscountRate())
                        .netPaidAmount(row.getNetPaidAmount())
                        .discountDate(row.getDiscountDate())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public AccountWithdrawalPermitDocDTO getAccountWithdrawalPermitDoc(
            BigDecimal financingRequestId, String userRole, Long branchId, BigDecimal companyId) {
        FinancingCompanyDoc doc;
        if ("USER".equals(userRole)) {
            if (companyId == null) {
                throw new BaseException("شناسه شرکت در توکن وجود ندارد", ErrorCode.COMPANY_IDENTITY_INFORMATION_IS_INCOMPLETE.getCode(),
                        fmt("getAccountWithdrawalPermitDoc role=USER companyId=null financingRequestId=%s",
                                financingRequestId));
            }
            doc = financingCompanyDocRepository
                    .findFirstByFinancingRequestIdAndDocTypeAndCompanyIdOrderByCreateDateDesc(
                            financingRequestId, ACCOUNT_WITHDRAWAL_PERMIT_DOC_TYPE, companyId)
                    .orElseThrow(() -> new BaseException("مجوز برداشت از حساب یافت نشد", ErrorCode.INVALID_REQUEST.getCode(),
                            fmt("getAccountWithdrawalPermitDoc role=USER financingRequestId=%s companyId=%s",
                                    financingRequestId, companyId)));
        } else {
            validateBranchAccessForFinancialRequest(financingRequestId, userRole, branchId);
            doc = financingCompanyDocRepository
                    .findFirstByFinancingRequestIdAndDocTypeOrderByCreateDateDesc(
                            financingRequestId, ACCOUNT_WITHDRAWAL_PERMIT_DOC_TYPE)
                    .orElseThrow(() -> new BaseException("مجوز برداشت از حساب یافت نشد", ErrorCode.INVALID_REQUEST.getCode(),
                            fmt("getAccountWithdrawalPermitDoc financingRequestId=%s", financingRequestId)));
        }

        if (doc.getDcc() == null || doc.getDcc().isBlank()) {
            throw new BaseException("محتوای مجوز برداشت از حساب خالی است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("getAccountWithdrawalPermitDoc financingRequestId=%s docId=%s",
                            financingRequestId, doc.getFinancingCompanyDocId()));
        }

        return AccountWithdrawalPermitDocDTO.builder()
                .financingCompanyDocId(doc.getFinancingCompanyDocId())
                .financingRequestId(doc.getFinancingRequestId())
                .docName(doc.getDocName())
                .docBase64(doc.getDcc())
                .docType(doc.getDocType())
                .contentType(determineContentType(doc.getDocName()))
                .createDate(doc.getCreateDate())
                .build();
    }

    private void validateBranchAccessForFinancialRequest(BigDecimal financingRequestId, String userRole, Long branchId) {
        FinancingRequests request = financingRequestsRepository.findById(financingRequestId)
                .orElseThrow(() -> new BaseException("درخواست مالی یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("validateBranchAccessForFinancialRequest financingRequestId=%s", financingRequestId)));

        if ("BRANCH".equals(userRole) || "BRANCHM".equals(userRole) || "BRANCHH".equals(userRole)) {
            if (branchId == null) {
                throw new BaseException("شناسه شعبه در توکن وجود ندارد", ErrorCode.IDENTITY_INFORMATION_IS_INCOMPLETE.getCode(),
                        fmt("validateBranchAccessForFinancialRequest role=BRANCH branchId=null financingRequestId=%s",
                                financingRequestId));
            }
            if (request.getBranchId() == null || request.getBranchId().compareTo(BigDecimal.valueOf(branchId)) != 0) {
                throw new BaseException("دسترسی به تخصیص‌های این درخواست برای شعبه جاری مجاز نیست",
                        ErrorCode.FORBIDDEN.getCode(),
                        fmt("validateBranchAccessForFinancialRequest tokenBranchId=%s requestBranchId=%s financingRequestId=%s",
                                branchId, request.getBranchId(), financingRequestId));
            }
        }
    }

    private List<FinancialRequestHistoryItemDTO> mapHistoryRows(List<FinancingRequests> rows) {
        return rows.stream()
                .map(row -> {
                    FinancingAllocations allocation = financingAllocationsRepository
                            .findByFinancingRequestsIdAndBeneficiaryCompanyId(
                                    row.getFinancingRequestsId(), row.getBeneficiaryCompanyId());
                    return FinancialRequestHistoryItemDTO.builder()
                            .financingRequestId(row.getFinancingRequestsId())
                            .beneficiaryCompanyId(row.getBeneficiaryCompanyId())
                            .beneficiaryCompanyName(resolveCompanyName(row.getBeneficiaryCompanyId()))
                            .creditType(row.getCreditType())
                            .creditTypeName(row.getCreditTypeEntity() != null ? row.getCreditTypeEntity().getName() : null)
                            .status(row.getStatus())
                            .statusName(getStatusDescription(row.getStatus()))
                            .requestedAmount(row.getRequestedAmount())
                            .originalAmount(allocation != null ? allocation.getOriginalAmount() : row.getRequestedAmount())
                            .remainingAmount(allocation != null ? allocation.getRemainingAmount() : null)
                            .transferType(row.getTransferType())
                            .createdDate(row.getCreatedDate())
                            .build();
                })
                .collect(Collectors.toList());
    }

    private List<FinancialRequestAllocationHistoryItemDTO> mapAllocationRows(List<FinancingAllocations> rows) {
        return rows.stream()
                .map(row -> FinancialRequestAllocationHistoryItemDTO.builder()
                        .financingAllocationsId(row.getFinancingAllocationsId())
                        .financingRequestsId(row.getFinancingRequestsId())
                        .beneficiaryCompanyId(row.getBeneficiaryCompanyId())
                        .beneficiaryCompanyName(resolveCompanyName(row.getBeneficiaryCompanyId()))
                        .originalAmount(row.getOriginalAmount())
                        .remainingAmount(row.getRemainingAmount())
                        .allocationStatus(row.getAllocationStatus())
                        .parentAllocationId(row.getParentAllocationId())
                        .rootAllocationId(row.getRootAllocationId())
                        .levelNo(row.getLevelNo())
                        .createdDate(row.getCreatedDate())
                        .modifyDate(row.getModifyDate())
                        .build())
                .collect(Collectors.toList());
    }

    private String resolveCompanyName(BigDecimal companyId) {
        if (companyId == null) {
            return null;
        }
        return companyRepository.findById(companyId).map(Company::getName).orElse(null);
    }

    private BigDecimal resolveRequestBranchId(BigDecimal financingRequestId) {
        if (financingRequestId == null) {
            return null;
        }
        return financingRequestsRepository.findById(financingRequestId)
                .map(FinancingRequests::getBranchId)
                .orElse(null);
    }

    private String resolveBranchCode(BigDecimal branchId) {
        if (branchId == null) {
            return null;
        }
        return providerBranchRepository.findById(branchId).map(ProviderBranch::getBranchCode).orElse(null);
    }

    private String resolveBranchName(BigDecimal branchId) {
        if (branchId == null) {
            return null;
        }
        return providerBranchRepository.findById(branchId).map(ProviderBranch::getBranchName).orElse(null);
    }


    @Transactional(readOnly = true)
    public List<InvoiceDTO> getInvoicesByFinancingRequestId(BigDecimal financingRequestsId) {
        log.debug("Getting invoices for financing request ID: {}", financingRequestsId);

        List<Invoices> invoices = invoicesRepository.findByFinancingRequestsId(financingRequestsId);

        return invoices.stream()
                .map(this::mapToInvoiceDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PageResponse<InvoiceDTO> getInvoicesByFinancingRequestIdByPage(
            BigDecimal financingRequestsId, Pageable pageable) {
        log.debug("Getting paginated invoices for financing request ID: {}", financingRequestsId);

        Page<Invoices> invoicesPage = invoicesRepository.findByFinancingRequestsId(financingRequestsId, pageable);

        List<InvoiceDTO> invoiceDTOs = invoicesPage.getContent().stream()
                .map(this::mapToInvoiceDTO)
                .collect(Collectors.toList());

        return PageResponse.<InvoiceDTO>builder()
                .content(invoiceDTOs)
                .pageNumber(invoicesPage.getNumber())
                .pageSize(invoicesPage.getSize())
                .totalElements(invoicesPage.getTotalElements())
                .totalPages(invoicesPage.getTotalPages())
                .first(invoicesPage.isFirst())
                .last(invoicesPage.isLast())
                .build();
    }


    @Transactional(readOnly = true)
    public List<InvoiceDTO> getInvoicesByFinancingRequestIdAndCompanyId(
            BigDecimal financingRequestsId, BigDecimal companyId) {
        log.debug("Getting invoices for financing request ID: {} and company ID: {}",
                financingRequestsId, companyId);

        if (companyId == null) {
            throw new BaseException("شناسه شرکت اجباری می باشد", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("getInvoicesByFinancingRequestIdAndCompany financingRequestsId=%s", financingRequestsId));
        }

        List<Invoices> invoices = invoicesRepository.findByFinancingRequestsIdAndCompanyId(
                financingRequestsId, companyId);

        return invoices.stream()
                .map(this::mapToInvoiceDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PageResponse<InvoiceDTO> getInvoicesByFinancingRequestIdAndCompanyIdByPage(
            BigDecimal financingRequestsId, BigDecimal companyId, Pageable pageable) {
        log.debug("Getting invoices for financing request ID: {} and company ID: {}",
                financingRequestsId, companyId);

        if (companyId == null) {
            throw new BaseException("شناسه شرکت اجباری می باشد", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("getInvoicesByFinancingRequestIdAndCompany financingRequestsId=%s", financingRequestsId));
        }

        Page<Invoices> invoicesPage = invoicesRepository.findByFinancingRequestsIdAndCompanyIdByPage(
                financingRequestsId, companyId, pageable);

        List<InvoiceDTO> invoiceDTOs = invoicesPage.getContent().stream()
                .map(this::mapToInvoiceDTO)
                .collect(Collectors.toList());

        return PageResponse.<InvoiceDTO>builder()
                .content(invoiceDTOs)
                .pageNumber(invoicesPage.getNumber())
                .pageSize(invoicesPage.getSize())
                .totalElements(invoicesPage.getTotalElements())
                .totalPages(invoicesPage.getTotalPages())
                .first(invoicesPage.isFirst())
                .last(invoicesPage.isLast())
                .build();
    }


    @Transactional(readOnly = true)
    public InvoiceDocumentDTO getInvoiceDocument(BigDecimal invoicesId) {
        log.debug("Getting invoice document for invoice ID: {}", invoicesId);

        Invoices invoice = invoicesRepository.findById(invoicesId)
                .orElseThrow(() -> {
                    log.warn("Invoice not found with ID: {}", invoicesId);
                    return new BaseException("صورتحساب وجود ندارد", ErrorCode.USER_NOT_FOUND.getCode(),
                            fmt("getInvoiceDocument invoicesId=%s", invoicesId));
                });

        if (invoice.getInvoiceDoc() == null || invoice.getInvoiceDoc().length == 0) {
            log.warn("Invoice document is empty for invoice ID: {}", invoicesId);
            throw new BaseException("مستندات صورتحساب وجود ندارد", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("getInvoiceDocument invoicesId=%s", invoicesId));
        }

        // Determine content type based on file extension
        String contentType = determineContentType(invoice.getInvoiceDocName());

        // Encode document to base64
        String base64Document = Base64.getEncoder().encodeToString(invoice.getInvoiceDoc());

        return InvoiceDocumentDTO.builder()
                .invoiceDocName(invoice.getInvoiceDocName())
                .invoiceDocBase64(base64Document)
                .contentType(contentType)
                .build();
    }


    @Transactional(readOnly = true)
    public InvoiceDocumentDTO getInvoiceDocumentByCompanyId(BigDecimal invoicesId, BigDecimal companyId) {
        log.debug("Getting invoice document for invoice ID: {} and company ID: {}", invoicesId, companyId);

        if (companyId == null) {
            throw new BaseException("اطلاعات شرکت وجود ندارد", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("getInvoiceDocumentByCompanyId invoicesId=%s", invoicesId));
        }

        Invoices invoice = invoicesRepository.findByInvoicesIdAndCompanyId(invoicesId, companyId)
                .orElseThrow(() -> {
                    log.warn("Invoice not found with ID: {} for company ID: {}", invoicesId, companyId);
                    return new BaseException("صورتحساب وجود ندارد", ErrorCode.USER_NOT_FOUND.getCode(),
                            fmt("getInvoiceDocumentByCompanyId invoicesId=%s companyId=%s", invoicesId, companyId));
                });

        if (invoice.getInvoiceDoc() == null || invoice.getInvoiceDoc().length == 0) {
            log.warn("Invoice document is empty for invoice ID: {}", invoicesId);
            throw new BaseException("مستندات صورتحساب یافت نشد", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("getInvoiceDocumentByCompanyId invoicesId=%s companyId=%s", invoicesId, companyId));
        }

        // Determine content type based on file extension
        String contentType = determineContentType(invoice.getInvoiceDocName());

        // Encode document to base64
        String base64Document = Base64.getEncoder().encodeToString(invoice.getInvoiceDoc());

        return InvoiceDocumentDTO.builder()
                .invoiceDocName(invoice.getInvoiceDocName())
                .invoiceDocBase64(base64Document)
                .contentType(contentType)
                .build();
    }

    @Transactional(readOnly = true)
    public InvoiceDocumentDTO getFinancingRequestDocForBuyerSignStep(BigDecimal financingRequestsId, BigDecimal companyId) {
        if (financingRequestsId == null) {
            throw new BaseException("شناسه درخواست مالی نامعتبر است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("getFinancingRequestDocForBuyerSignStep companyId=%s", companyId));
        }

        WorkflowState workflowState = workflowStateRepository.findByFinancingRequestsId(financingRequestsId)
                .orElseThrow(() -> new BaseException("گردش کار درخواست مالی یافت نشد", ErrorCode.INVALID_REQUEST.getCode(),
                        fmt("getFinancingRequestDocForBuyerSignStep financingRequestsId=%s companyId=%s",
                                financingRequestsId, companyId)));

        WorkflowStep workflowStep = workflowState.getCurrentStep();
        if (workflowStep == null && workflowState.getCurrentStepId() != null) {
            workflowStep = workflowStepRepository.findById(workflowState.getCurrentStepId()).orElse(null);
        }
        if (workflowStep == null || !("BUYER_SIGN_PDF".equals(workflowStep.getStepCode())
                || "DISCOUNT_SIGN_PDF".equals(workflowStep.getStepCode())
                || "TRANSFER_SIGN_PDF".equals(workflowStep.getStepCode()))) {
            throw new BaseException("دریافت قرارداد فقط در مرحله امضای قرارداد خریدار مجاز است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("getFinancingRequestDocForBuyerSignStep financingRequestsId=%s stepCode=%s companyId=%s",
                            financingRequestsId, workflowStep != null ? workflowStep.getStepCode() : null, companyId));
        }

//        if (companyId != null) {
//            BigDecimal match = financingRequestsRepository.resolveFinancingRequestBuyerCompanyMatch(
//                    financingRequestsId, companyId);
//            if (match == null) {
//                throw new BaseException("اعتبارسنجی درخواست مالی ناموفق بود", ErrorCode.INVALID_REQUEST.getCode(),
//                        fmt("getFinancingRequestDocForBuyerSignStep match=null financingRequestsId=%s companyId=%s",
//                                financingRequestsId, companyId));
//            }
//            if (match.compareTo(BigDecimal.valueOf(-1)) == 0) {
//                throw new BaseException("درخواست مالی یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
//                        fmt("getFinancingRequestDocForBuyerSignStep match=-1 financingRequestsId=%s companyId=%s",
//                                financingRequestsId, companyId));
//            }
//            if (match.compareTo(BigDecimal.ONE) != 0) {
//                throw new BaseException("دسترسی به قرارداد این درخواست مالی برای شرکت جاری مجاز نیست", ErrorCode.FORBIDDEN.getCode(),
//                        fmt("getFinancingRequestDocForBuyerSignStep match=%s financingRequestsId=%s companyId=%s",
//                                match, financingRequestsId, companyId));
//            }
//        }

        FinancingRequestsDoc financingRequestsDoc = financingRequestsDocRepository
                .findTopByFinancingRequestsIdAndIsEnableOrderByCreateDateDesc(financingRequestsId, BigDecimal.ONE)
                .orElseThrow(() -> new BaseException("قرارداد برای درخواست مالی یافت نشد", ErrorCode.INVALID_REQUEST.getCode(),
                        fmt("getFinancingRequestDocForBuyerSignStep financingRequestsId=%s", financingRequestsId)));

        if (financingRequestsDoc.getDoc() == null || financingRequestsDoc.getDoc().isBlank()) {
            throw new BaseException("فایل قرارداد خالی است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("getFinancingRequestDocForBuyerSignStep financingRequestsId=%s", financingRequestsId));
        }

        return InvoiceDocumentDTO.builder()
                .invoiceDocName("financing-request-" + financingRequestsId + "-unsigned.pdf")
                .invoiceDocBase64(financingRequestsDoc.getSignDoc())
                .contentType("application/pdf")
                .build();
    }


    @Transactional(readOnly = true)
    public BigDecimal resolveBuyerCompanyIdForFinancingRequest(BigDecimal financingRequestsId) {
        if (financingRequestsId == null) {
            throw new BaseException("شناسه درخواست مالی نامعتبر است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("resolveBuyerCompanyIdForFinancingRequest"));
        }
        FinancingRequests fr = financingRequestsRepository.findByIdWithPayParties(financingRequestsId)
                .orElseThrow(() -> new BaseException("درخواست مالی یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("resolveBuyerCompanyIdForFinancingRequest financingRequestsId=%s", financingRequestsId)));
        CreditAccounts ca = fr.getCreditAccounts();
        if (ca == null || ca.getCompanyId() == null) {
            throw new BaseException("شرکت خریدار برای این درخواست مالی ثبت نشده است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("resolveBuyerCompanyIdForFinancingRequest financingRequestsId=%s creditAccountsId=%s",
                            financingRequestsId, fr.getCreditAccountsId()));
        }
        return ca.getCompanyId();
    }


    @Transactional(readOnly = true)
    public InvoiceDocumentDTO getFinancingRequestFinalSignedContractDoc(
            BigDecimal financingRequestsId,
            BigDecimal companyId) {
        if (financingRequestsId == null || companyId == null) {
            throw new BaseException("شناسه درخواست مالی یا شرکت نامعتبر است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("getFinancingRequestFinalSignedContractDoc financingRequestsId=%s companyId=%s",
                            financingRequestsId, companyId));
        }

        FinancingRequests fr = financingRequestsRepository.findByIdWithPayParties(financingRequestsId)
                .orElseThrow(() -> new BaseException("درخواست مالی یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("getFinancingRequestFinalSignedContractDoc financingRequestsId=%s companyId=%s",
                                financingRequestsId, companyId)));

        BigDecimal sellerCompanyId = fr.getBeneficiaryCompanyId();
        BigDecimal buyerCompanyId = fr.getCreditAccounts() != null ? fr.getCreditAccounts().getCompanyId() : null;
        boolean allowed = (sellerCompanyId != null && sellerCompanyId.compareTo(companyId) == 0)
                || (buyerCompanyId != null && buyerCompanyId.compareTo(companyId) == 0);
        if (!allowed) {
            throw new BaseException("دسترسی به فایل قرارداد نهایی برای شرکت جاری مجاز نیست", ErrorCode.FORBIDDEN.getCode(),
                    fmt("getFinancingRequestFinalSignedContractDoc financingRequestsId=%s companyId=%s sellerCompanyId=%s buyerCompanyId=%s",
                            financingRequestsId, companyId, sellerCompanyId, buyerCompanyId));
        }

        FinancingRequestsDoc doc = financingRequestsDocRepository
                .findTopByFinancingRequestsIdAndIsEnableOrderByCreateDateDesc(financingRequestsId, BigDecimal.ONE)
                .orElseThrow(() -> new BaseException("قرارداد برای درخواست مالی یافت نشد", ErrorCode.INVALID_REQUEST.getCode(),
                        fmt("getFinancingRequestFinalSignedContractDoc financingRequestsId=%s", financingRequestsId)));

        if (doc.getFinalDoc() == null || doc.getFinalDoc().isBlank()) {
            throw new BaseException("فایل قرارداد نهایی هنوز ثبت نشده است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("getFinancingRequestFinalSignedContractDoc financingRequestsId=%s docId=%s",
                            financingRequestsId, doc.getFinancingRequestsDocId()));
        }

        return InvoiceDocumentDTO.builder()
                .invoiceDocName("financing-request-" + financingRequestsId + "-final-signed.pdf")
                .invoiceDocBase64(doc.getFinalDoc())
                .contentType("application/pdf")
                .build();
    }

    @Transactional
    public ContractSignWithDastinehStepOneResponseDto financingRequestContractUserSignByDastinehStepOne(
            ContractSignWithDastinehStepOneDto contractSignWithDastinehStepOneDto, BigDecimal buyerCompanyId) {

        CompanySignature signer = companySignatureRepository.findById(contractSignWithDastinehStepOneDto.getSignatureId())
                .orElseThrow(() -> new BaseException(
                        ErrorCode.COMPANY_SIGNATURE_NOT_FOUND.getMessage(),
                        ErrorCode.COMPANY_SIGNATURE_NOT_FOUND.getCode(),
                        fmt("financingRequestContractUserSignByDastinehStepOne signatureId=%s buyerCompanyId=%s",
                                contractSignWithDastinehStepOneDto.getSignatureId(), buyerCompanyId)));

        String certificateSerialNumber = CertificateSubjectUtil.extractSerialNumber(
                contractSignWithDastinehStepOneDto.getCertificate());
        String signerNationalCode = signer.getNationalCode() == null ? "" : signer.getNationalCode().trim();
        if (checkSign && !certificateSerialNumber.equals(signerNationalCode)) {
            throw new BaseException(
                    "کد ملی گواهی امضا با صاحب امضای انتخاب‌شده مطابقت ندارد",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("financingRequestContractUserSignByDastinehStepOne signatureId=%s SerialNumber=%s nationalCode=%s",
                            contractSignWithDastinehStepOneDto.getSignatureId(),
                            certificateSerialNumber,
                            signerNationalCode));
        }

        ValidateCertificateEntirelyExRequest buildvalidateCertificateEntirelyExRequest = ValidateCertificateEntirelyExRequest.builder()
                .certificate(contractSignWithDastinehStepOneDto.getCertificate())
                .vaProfile("").build();

        ValidateCertificateEntirelyExResponse validateCertificateEntirelyExBlocking =
                dssApiService.getValidateCertificateEntirelyExBlocking(buildvalidateCertificateEntirelyExRequest);


        if (validateCertificateEntirelyExBlocking.getStatusCode() != 200
                || !"0".equals(validateCertificateEntirelyExBlocking.getResult().getCertificateValidationStatus())) {

            throw new BaseException("گواهی امضا  برای امضا قرارداد معتبر نیست", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("getFinancingRequestFinalSignedContractDoc financingRequestsId=%s",
                            contractSignWithDastinehStepOneDto.getFinancingRequestsId()));
        }

        InvoiceDocumentDTO financingRequestDocForBuyerSignStep = getFinancingRequestDocForBuyerSignStep(
                contractSignWithDastinehStepOneDto.getFinancingRequestsId(), buyerCompanyId);

        Company companyById = companyRepository.findById(buyerCompanyId).get();


        String ownerName = String.join(",",
                companyById.getNationalId(),
                getFormattedDate(),
                companyById.getName(),
                String.valueOf(contractSignWithDastinehStepOneDto.getFinancingRequestsId()),
                String.valueOf(contractSignWithDastinehStepOneDto.getSignatureId())
        );


        String formattedTimestamp = getFormattedTimestamp();

        PdfDigestForMultiSignRequest pdfDigestForMultiSignRequestbuild = PdfDigestForMultiSignRequest.builder()
                .pdfData(financingRequestDocForBuyerSignStep.getInvoiceDocBase64())
                .signerCertificate(contractSignWithDastinehStepOneDto.getCertificate())
                .certificationLevel(0)
                .dateTime(formattedTimestamp)
                .reason(String.format("امضای قرارداد برات الکترونیک توسط مشتری %s", contractSignWithDastinehStepOneDto.getFinancingRequestsId()))
                .location(null)
                .imageDataUrl(null)
                .page(1)
                .lowerLeftX(0)
                .lowerLeftY(0)
                .upperRightX(0)
                .upperRightY(0)
                .signatureFieldName(ownerName)
                .hashAlgorithm(1)
                .build();

        PdfDigestForMultiSignResponse pdfDigestForMultiSignBlocking =
                dssApiService.getPdfDigestForMultiSignBlocking(pdfDigestForMultiSignRequestbuild);

        if (pdfDigestForMultiSignBlocking.getStatusCode() != 200) {
            throw new BaseException("خطا در دریافت فایل چکیده جهت امضا", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("getFinancingRequestFinalSignedContractDoc financingRequestsId=%s",
                            contractSignWithDastinehStepOneDto.getFinancingRequestsId()));
        }


        return ContractSignWithDastinehStepOneResponseDto.builder()
                .financingRequestsId(contractSignWithDastinehStepOneDto.getFinancingRequestsId())
                .digest(pdfDigestForMultiSignBlocking.getResult())
                .signatureId(contractSignWithDastinehStepOneDto.getSignatureId())
                .formattedTimestamp(formattedTimestamp)
                .ownName(ownerName)
                .build();


    }


    @Transactional
    public ContractSignWithDastinehStepOneResponseDto contractSignByDastinehStepTow(
            ContractSignWithDastinehStepTowDto request, BigDecimal buyerCompanyId) {

        assertFinancingRequestAtBuyerSignPdfStep(request.getFinancingRequestsId());

        FinancingRequests financingRequests = financingRequestsRepository.findById(request.getFinancingRequestsId()).get();

        BigDecimal buyerMatch;

        if (financingRequests.getCreditType().compareTo(BigDecimal.ONE) == 0 ||
                financingRequests.getCreditType().compareTo(BigDecimal.valueOf(4)) == 0
        ) {

            buyerMatch = financingRequestsRepository.resolveFinancingRequestBuyerCompanyMatch(
                    request.getFinancingRequestsId(), buyerCompanyId);
        } else {
            buyerMatch = financingRequestsRepository.resolveFinancingRequestBeneficiaryDiscountCompanyMatch(
                    request.getFinancingRequestsId(), buyerCompanyId);
        }


        if (buyerMatch == null || buyerMatch.compareTo(BigDecimal.ONE) != 0) {
            throw new BaseException("دسترسی به امضای این درخواست برای شرکت جاری مجاز نیست", ErrorCode.FORBIDDEN_SIGNATURE.getCode(),
                    fmt("contractSignByDastinehStepTow match=%s financingRequestsId=%s buyerCompanyId=%s",
                            buyerMatch, request.getFinancingRequestsId(), buyerCompanyId));
        }

        InvoiceDocumentDTO financingRequestDocForBuyerSignStep = getFinancingRequestDocForBuyerSignStep(
                request.getFinancingRequestsId(), buyerCompanyId);

        FinancingRequestsDoc doc = financingRequestsDocRepository
                .findTopByFinancingRequestsIdAndIsEnableOrderByCreateDateDesc(request.getFinancingRequestsId(), BigDecimal.ONE)
                .orElseThrow(() -> new BaseException("قرارداد برای درخواست مالی یافت نشد", ErrorCode.INVALID_REQUEST.getCode(),
                        fmt("uploadFinancingRequestContractUserSign financingRequestsId=%s", request.getFinancingRequestsId())));


        CompanySignature dastinehSigner;
        if (financingRequests.getCreditType().compareTo(BigDecimal.ONE) == 0
                || financingRequests.getCreditType().compareTo(BigDecimal.valueOf(4)) == 0
        ) {
            dastinehSigner = resolveDastinehCompanySignatureByNationalCode(
                    request.getFinancingRequestsId(),
                    buyerCompanyId,
                    doc.getFinancingRequestsDocId(),
                    request.getSignatureNationalCode());
        } else {
            dastinehSigner = resolveDastinehDiscountCompanySignatureByNationalCode(
                    request.getFinancingRequestsId(),
                    buyerCompanyId,
                    doc.getFinancingRequestsDocId(),
                    request.getSignatureNationalCode());

        }

        assertCompanySignRecordedBeforeOtherSignersForDastineh(
                doc.getFinancingRequestsDocId(),
                buyerCompanyId,
                request.getSignatureNationalCode());

        PutPDFSignatureForMultiSignRequest putPDFSignatureForMultiSignRequestbuild =
                PutPDFSignatureForMultiSignRequest.builder()
                        .pdfData(financingRequestDocForBuyerSignStep.getInvoiceDocBase64())
                        .signerCertificate(request.getCertificate())
                        .certificationLevel(0)
                        .dateTime(request.getFormattedTimestamp())
                        .reason(String.format("امضای قرارداد برات الکترونیک توسط مشتری %s",
                                request.getFinancingRequestsId()))
                        .location(null)
                        .imageDataUrl(null)
                        .page(1)
                        .lowerLeftX(0)
                        .lowerLeftY(0)
                        .upperRightX(0)
                        .upperRightY(0)
                        .signatureFieldName(request.getOwnName())
                        .hashAlgorithm(1)
                        .signature(request.getSign())

                        .build();


        PutPDFSignatureForMultiSignResponse putPDFSignatureForMultiSignResponse
                = dssApiService.getputPDFSignatureForMultiSignBlocking(putPDFSignatureForMultiSignRequestbuild);

        if (putPDFSignatureForMultiSignResponse.getStatusCode() != 200) {
            throw new BaseException("خطا در امضای فایل", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("getFinancingRequestFinalSignedContractDoc financingRequestsId=%s",
                            request.getFinancingRequestsId()));
        }

        PdfVerifyAndValidateCertificateRequest buildPdfVerifyAndValidateCertificateRequest = PdfVerifyAndValidateCertificateRequest.builder()
                .signedData(putPDFSignatureForMultiSignResponse.getResult())
                .vaProfile("")
                .build();


        PdfVerifyAndValidateCertificateResponse pdfVerifyAndValidateCertificateBlocking =
                dssApiService.getPdfVerifyAndValidateCertificateBlocking(buildPdfVerifyAndValidateCertificateRequest);

        if (pdfVerifyAndValidateCertificateBlocking.getStatusCode() != 200 ||
                pdfVerifyAndValidateCertificateBlocking.getResult().get(0).getStatus() != 0) {
            throw new BaseException("خطا در اعتبارسنجی فایل امضا شده", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("getFinancingRequestFinalSignedContractDoc financingRequestsId=%s",
                            request.getFinancingRequestsId()));
        }

        byte[] pdfBytes = decodePdfBase64(putPDFSignatureForMultiSignResponse.getResult());
        if (pdfBytes.length == 0) {
            throw new BaseException("فایل امضا خالی است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("contractSignByDastinehStepTow financingRequestsId=%s", request.getFinancingRequestsId()));
        }


        BigDecimal docId = doc.getFinancingRequestsDocId();
        BigDecimal resolvedSignatureId = dastinehSigner.getCompanySignatureId();


        //check file sign is same of db sign log
        int distinctOtherSignersWithFileOnDoc =
                countDistinctOtherSignersWithEligibleFileOnDoc(docId, resolvedSignatureId);

        int requiredEmbeddedPdfSignatures = distinctOtherSignersWithFileOnDoc;
        int pdfEmbeddedSignatureCount = validateEmbeddedPdfSignatures(pdfBytes);

        log.error("contractSignByDastinehStepTow pdfEmbeddedSignatureCount=%s requiredEmbeddedPdfSignatures=%s",
                pdfEmbeddedSignatureCount, requiredEmbeddedPdfSignatures);
        if (pdfEmbeddedSignatureCount < requiredEmbeddedPdfSignatures) {
            throw new BaseException(
                    "تعداد امضای دیجیتال جاسازی‌شده در فایل PDF باید حداقل "
                            + requiredEmbeddedPdfSignatures
                            + " باشد (شامل امضاهای قبلی روی همین قرارداد: "
                            + distinctOtherSignersWithFileOnDoc
                            + " و امضای جاری شما). در فایل ارسال‌شده "
                            + pdfEmbeddedSignatureCount
                            + " امضا شناسایی شد.",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("contractSignByDastinehStepTow financingRequestsId=%s required=%s found=%s docId=%s",
                            request.getFinancingRequestsId(), requiredEmbeddedPdfSignatures, pdfEmbeddedSignatureCount, docId));
        }

        //save new sign doc
        String signPayload = Base64.getEncoder().encodeToString(pdfBytes);
        doc.setSignDoc(signPayload);
        financingRequestsDocRepository.save(doc);

        String safeName = "contract-signed-dastineh-" + request.getSignatureNationalCode().trim() + ".pdf";
        FinancingRequestsDocSign docSignRow = financingRequestsDocSignRepository
                .findByFinancingRequestsSignIdAndSignatureId(docId, resolvedSignatureId)
                .orElseGet(() -> FinancingRequestsDocSign.builder()
                        .financingRequestsSignId(docId)
                        .signatureId(resolvedSignatureId)
                        .build());
        //TODO remove to next step
        docSignRow.setSignFile(signPayload);
        docSignRow.setFileName(safeName);
        docSignRow.setFileSize(pdfBytes.length);
        docSignRow.setSignDate(LocalDateTime.now());
        docSignRow.setIsEnable(BigDecimal.ONE);
        docSignRow.setSignerNationalCode(dastinehSigner.getNationalCode());
        financingRequestsDocSignRepository.save(docSignRow);

        Company company = companyRepository.findById(buyerCompanyId).orElseThrow(() -> new BaseException(
                "شرکت یافت نشد", ErrorCode.INVALID_REQUEST.getCode(),
                fmt("contractSignByDastinehStepTow buyerCompanyId=%s", buyerCompanyId)));

        boolean nextStep = false;
        CompanyType companyType = company.getCompanyType();
        if (companyType == null || companyType == CompanyType.REAL) {
            // حقیقی: یک امضاکننده کافی است
            nextStep = true;
        } else if (companyType == CompanyType.LEGAL) {
            // حقوقی: پیشروی وقتی همه صاحبین امضای فعال در یک گروه CONDITION_ID امضا کرده باشند
//            String companyNat = company.getNationalId() != null ? company.getNationalId().trim() : "";
//            Set<String> codesOnDoc = collectEligibleSignerNationalCodesOnDoc(docId);
//            if (!companyNat.isEmpty()) {
//                nextStep = codesOnDoc.contains(companyNat)
//                        && codesOnDoc.stream().anyMatch(c -> !c.equals(companyNat));
//            } else {
//                nextStep = pdfEmbeddedSignatureCount >= 2 && codesOnDoc.size() >= 2;
//            }
            nextStep = isLegalNextStepByConditionGroups(
                    request.getFinancingRequestsId(), buyerCompanyId,financingRequests.getCreditType());
        }
//        else {
//            nextStep = pdfEmbeddedSignatureCount >= 1;
//        }

        if (nextStep) {
            workflowService.processAction(
                    doc.getFinancingRequestsId(),
                    "SIGN",
                    "USER",
                    BigDecimal.ZERO,
                    "امضای قرارداد توسط صاحبین امضا انجام شد",
                    null,
                    null,
                    null
            );
        }

        return ContractSignWithDastinehStepOneResponseDto.builder()
                .financingRequestsId(request.getFinancingRequestsId())
                .digest(request.getDigest())
                .signatureId(resolvedSignatureId)
                .formattedTimestamp(request.getFormattedTimestamp())
                .ownName(request.getOwnName())
                .build();
    }


    @Transactional
    public ContractSignWithDastinehStepOneResponseDto contractSignByDigiSign(
            ContractSignWithDigiSign request, BigDecimal buyerCompanyId) {

        assertFinancingRequestAtBuyerSignPdfStep(request.getFinancingRequestsId());

        FinancingRequests financingRequests = financingRequestsRepository.findById(request.getFinancingRequestsId()).get();

        BigDecimal buyerMatch;

        if (financingRequests.getCreditType().compareTo(BigDecimal.ONE) == 0
                || financingRequests.getCreditType().compareTo(BigDecimal.valueOf(4)) == 0
        ) {

            buyerMatch = financingRequestsRepository.resolveFinancingRequestBuyerCompanyMatch(
                    request.getFinancingRequestsId(), buyerCompanyId);
        } else {
            buyerMatch = financingRequestsRepository.resolveFinancingRequestBeneficiaryDiscountCompanyMatch(
                    request.getFinancingRequestsId(), buyerCompanyId);
        }
        if (buyerMatch == null || buyerMatch.compareTo(BigDecimal.ONE) != 0) {
            throw new BaseException("دسترسی به امضای این درخواست برای شرکت جاری مجاز نیست", ErrorCode.FORBIDDEN_SIGNATURE.getCode(),
                    fmt("contractSignByDigiSign match=%s financingRequestsId=%s buyerCompanyId=%s",
                            buyerMatch, request.getFinancingRequestsId(), buyerCompanyId));
        }

        InvoiceDocumentDTO financingRequestDocForBuyerSignStep = getFinancingRequestDocForBuyerSignStep(
                request.getFinancingRequestsId(), buyerCompanyId);

        FinancingRequestsDoc doc = financingRequestsDocRepository
                .findTopByFinancingRequestsIdAndIsEnableOrderByCreateDateDesc(request.getFinancingRequestsId(), BigDecimal.ONE)
                .orElseThrow(() -> new BaseException("قرارداد برای درخواست مالی یافت نشد", ErrorCode.INVALID_REQUEST.getCode(),
                        fmt("uploadFinancingRequestContractUserSign financingRequestsId=%s", request.getFinancingRequestsId())));


        CompanySignature dastinehSigner;
        if (financingRequests.getCreditType().compareTo(BigDecimal.ONE) == 0
                || financingRequests.getCreditType().compareTo(BigDecimal.valueOf(4)) == 0
        ) {
            dastinehSigner = resolveDastinehCompanySignatureByNationalCode(
                    request.getFinancingRequestsId(),
                    buyerCompanyId,
                    doc.getFinancingRequestsDocId(),
                    request.getSignatureNationalCode());
        } else {
            dastinehSigner = resolveDastinehDiscountCompanySignatureByNationalCode(
                    request.getFinancingRequestsId(),
                    buyerCompanyId,
                    doc.getFinancingRequestsDocId(),
                    request.getSignatureNationalCode());

        }

        assertCompanySignRecordedBeforeOtherSignersForDastineh(
                doc.getFinancingRequestsDocId(),
                buyerCompanyId,
                request.getSignatureNationalCode());

        byte[] unsignedPdfBytes = decodePdfBase64(financingRequestDocForBuyerSignStep.getInvoiceDocBase64());
        if (unsignedPdfBytes.length == 0) {
            throw new BaseException("فایل قرارداد خالی است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("contractSignByDigiSign financingRequestsId=%s", request.getFinancingRequestsId()));
        }
        if (unsignedPdfBytes.length > MAX_CONTRACT_SIGN_FILE_BYTES) {
            throw new BaseException("حجم فایل قرارداد بیش از حد مجاز است", ErrorCode.CNT_FILE_SIZE_EXCEED.getCode(),
                    fmt("contractSignByDigiSign financingRequestsId=%s bytes=%s max=%s",
                            request.getFinancingRequestsId(), unsignedPdfBytes.length, MAX_CONTRACT_SIGN_FILE_BYTES));
        }

        String docNote = "برات " + request.getFinancingRequestsId();
        ThpSignFileResponse thpSignFileResponse = digitalSignatureApiService.thpSignFileBlocking(
                unsignedPdfBytes,
                request.getSignatureMobileNumber().trim(),
                request.getSignatureNationalCode().trim(),
                request.getDigiSignPassword(),
                docNote);


        if (!thpSignFileResponse.getSuccess()) {
            throw new BaseException(thpSignFileResponse.getErrors(), ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("contractSignByDigiSign financingRequestsId=%s", request.getFinancingRequestsId()));
        }


        byte[] pdfBytes = decodePdfBase64(thpSignFileResponse.getData().getSignFile());
        if (pdfBytes.length == 0) {
            throw new BaseException("فایل امضا خالی است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("contractSignByDastinehStepTow financingRequestsId=%s", request.getFinancingRequestsId()));
        }


        BigDecimal docId = doc.getFinancingRequestsDocId();
        BigDecimal resolvedSignatureId = dastinehSigner.getCompanySignatureId();
        int distinctOtherSignersWithFileOnDoc =
                countDistinctOtherSignersWithEligibleFileOnDoc(docId, resolvedSignatureId);

        Company company = companyRepository.findById(buyerCompanyId).orElseThrow(() -> new BaseException(
                "شرکت یافت نشد", ErrorCode.INVALID_REQUEST.getCode(),
                fmt("contractSignByDigiSign buyerCompanyId=%s", buyerCompanyId)));

        int requiredEmbeddedPdfSignatures;

        if (company.getCompanyType().getDbValue() == 1) {
            requiredEmbeddedPdfSignatures = distinctOtherSignersWithFileOnDoc;
        } else {
            requiredEmbeddedPdfSignatures = distinctOtherSignersWithFileOnDoc + 1;
        }

        int pdfEmbeddedSignatureCount = validateEmbeddedPdfSignatures(pdfBytes);
        if (pdfEmbeddedSignatureCount < requiredEmbeddedPdfSignatures) {
            throw new BaseException(
                    "تعداد امضای دیجیتال جاسازی‌شده در فایل PDF باید حداقل "
                            + requiredEmbeddedPdfSignatures
                            + " باشد (شامل امضاهای قبلی روی همین قرارداد: "
                            + distinctOtherSignersWithFileOnDoc
                            + " و امضای جاری شما). در فایل ارسال‌شده "
                            + pdfEmbeddedSignatureCount
                            + " امضا شناسایی شد.",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("contractSignByDigiSign financingRequestsId=%s required=%s found=%s docId=%s",
                            request.getFinancingRequestsId(), requiredEmbeddedPdfSignatures, pdfEmbeddedSignatureCount, docId));
        }

        String signPayload = Base64.getEncoder().encodeToString(pdfBytes);
        doc.setSignDoc(signPayload);
        financingRequestsDocRepository.save(doc);

        String safeName = "contract-signed-digisign-" + request.getSignatureNationalCode().trim() + ".pdf";
        FinancingRequestsDocSign docSignRow = financingRequestsDocSignRepository
                .findByFinancingRequestsSignIdAndSignatureId(docId, resolvedSignatureId)
                .orElseGet(() -> FinancingRequestsDocSign.builder()
                        .financingRequestsSignId(docId)
                        .signatureId(resolvedSignatureId)
                        .build());
        docSignRow.setSignFile(signPayload);
        docSignRow.setFileName(safeName);
        docSignRow.setFileSize(pdfBytes.length);
        docSignRow.setSignDate(LocalDateTime.now());
        docSignRow.setIsEnable(BigDecimal.ONE);
        docSignRow.setSignerNationalCode(dastinehSigner.getNationalCode());
        financingRequestsDocSignRepository.save(docSignRow);


        boolean nextStep = false;
        CompanyType companyType = company.getCompanyType();
        if (companyType == null || companyType == CompanyType.REAL) {
            // حقیقی: یک امضاکننده کافی است
            nextStep = true;
        } else if (companyType == CompanyType.LEGAL) {
            // حقوقی: پیشروی وقتی همه صاحبین امضای فعال در یک گروه CONDITION_ID امضا کرده باشند
//            String companyNat = company.getNationalId() != null ? company.getNationalId().trim() : "";
//            Set<String> codesOnDoc = collectEligibleSignerNationalCodesOnDoc(docId);
//            if (!companyNat.isEmpty()) {
//                nextStep = codesOnDoc.contains(companyNat)
//                        && codesOnDoc.stream().anyMatch(c -> !c.equals(companyNat));
//            } else {
//                nextStep = pdfEmbeddedSignatureCount >= 2 && codesOnDoc.size() >= 2;
//            }
            nextStep = isLegalNextStepByConditionGroups(
                    request.getFinancingRequestsId(), buyerCompanyId,
                    financingRequests.getCreditType());
        }
//        else {
//            nextStep = pdfEmbeddedSignatureCount >= 1;
//        }

        if (nextStep) {
            workflowService.processAction(
                    doc.getFinancingRequestsId(),
                    "SIGN",
                    "USER",
                    BigDecimal.ZERO,
                    "امضای قرارداد توسط صاحبین امضا انجام شد",
                    null,
                    null,
                    null
            );
        }

        return ContractSignWithDastinehStepOneResponseDto.builder()
                .financingRequestsId(request.getFinancingRequestsId())
                .signatureId(resolvedSignatureId)
                .build();
    }

    @Transactional
    public FinancingRequestDocSignUploadResultDTO uploadFinancingRequestContractUserSign(
            BigDecimal financingRequestsId,
            BigDecimal buyerCompanyId,
            BigDecimal signatureId,
            String pdfSignBase64Doc,
            boolean signComplete) {
        if (financingRequestsId == null || buyerCompanyId == null || signatureId == null) {
            throw new BaseException(ErrorCode.REQUEST_NOT_VALID.getMessage(), ErrorCode.REQUEST_NOT_VALID.getCode(),
                    fmt("uploadFinancingRequestContractUserSign financingRequestsId=%s buyerCompanyId=%s signatureId=%s signComplete=%s",
                            financingRequestsId, buyerCompanyId, signatureId, signComplete));
        }
        if (pdfSignBase64Doc == null || pdfSignBase64Doc.isBlank()) {
            throw new BaseException("فایل امضا ارسال نشده است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("uploadFinancingRequestContractUserSign financingRequestsId=%s signatureId=%s",
                            financingRequestsId, signatureId));
        }

        byte[] pdfBytes = decodePdfBase64(pdfSignBase64Doc);
        if (pdfBytes.length == 0) {
            throw new BaseException("فایل امضا خالی است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("uploadFinancingRequestContractUserSign financingRequestsId=%s signatureId=%s",
                            financingRequestsId, signatureId));
        }
        if (pdfBytes.length > MAX_CONTRACT_SIGN_FILE_BYTES) {
            throw new BaseException("حجم فایل امضا بیش از حد مجاز است", ErrorCode.SGN_FILE_SIZE_EXCEED.getCode(),
                    fmt("uploadFinancingRequestContractUserSign financingRequestsId=%s bytes=%s max=%s",
                            financingRequestsId, pdfBytes.length, MAX_CONTRACT_SIGN_FILE_BYTES));
        }

        assertFinancingRequestAtBuyerSignPdfStep(financingRequestsId);

        BigDecimal match = financingRequestsRepository.resolveFinancingRequestBuyerCompanyMatch(
                financingRequestsId, buyerCompanyId);
        if (match == null || match.compareTo(BigDecimal.ONE) != 0) {
            throw new BaseException("دسترسی به امضای این درخواست برای شرکت جاری مجاز نیست", ErrorCode.FORBIDDEN_SIGNATURE.getCode(),
                    fmt("uploadFinancingRequestContractUserSign match=%s financingRequestsId=%s buyerCompanyId=%s",
                            match, financingRequestsId, buyerCompanyId));
        }

        FinancingRequestsDoc doc = financingRequestsDocRepository
                .findTopByFinancingRequestsIdAndIsEnableOrderByCreateDateDesc(financingRequestsId, BigDecimal.ONE)
                .orElseThrow(() -> new BaseException("قرارداد برای درخواست مالی یافت نشد", ErrorCode.INVALID_REQUEST.getCode(),
                        fmt("uploadFinancingRequestContractUserSign financingRequestsId=%s", financingRequestsId)));


        CompanySignature signer = companySignatureRepository.findById(signatureId)
                .orElseThrow(() -> new BaseException(
                        ErrorCode.COMPANY_SIGNATURE_NOT_FOUND.getMessage(),
                        ErrorCode.COMPANY_SIGNATURE_NOT_FOUND.getCode(),
                        fmt("uploadFinancingRequestContractUserSign signatureId=%s buyerCompanyId=%s",
                                signatureId, buyerCompanyId)));

        if (signer.getCompanyId() == null || signer.getCompanyId().compareTo(buyerCompanyId) != 0) {
            throw new BaseException("شناسه امضا متعلق به شرکت خریدار جاری نیست", ErrorCode.FORBIDDEN.getCode(),
                    fmt("uploadFinancingRequestContractUserSign signatureId=%s signerCompanyId=%s buyerCompanyId=%s",
                            signatureId, signer.getCompanyId(), buyerCompanyId));
        }

        if (signer.getStatus() == null || signer.getStatus().compareTo(BigDecimal.ONE) != 0) {
            throw new BaseException("صاحب امضای انتخاب‌ شده غیرفعال است", ErrorCode.INACTIVE_USER.getCode(),
                    fmt("uploadFinancingRequestContractUserSign signatureId=%s status=%s",
                            signatureId, signer.getStatus()));
        }

        List<ContractSignConditionGroupDTO> conditionGroups =
                financingRequestSignatureStatusService.listContractSignStatusGroupedByCondition(
                        financingRequestsId, buyerCompanyId);
        Set<BigDecimal> allowedConditionIds = conditionGroups.stream()
                .map(ContractSignConditionGroupDTO::getConditionId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new));
        if (allowedConditionIds.isEmpty()) {
            throw new BaseException("شرایط امضا برای قرارداد ثبت نشده است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("uploadFinancingRequestContractUserSign financingRequestsId=%s buyerCompanyId=%s",
                            financingRequestsId, buyerCompanyId));
        }
        if (signer.getConditionId() == null || !allowedConditionIds.contains(signer.getConditionId())) {
            throw new BaseException("شناسه امضا با شرایط امضای این قرارداد مطابقت ندارد", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("uploadFinancingRequestContractUserSign signatureConditionId=%s allowed=%s financingRequestsId=%s",
                            signer.getConditionId(), allowedConditionIds, financingRequestsId));
        }

        BigDecimal docId = doc.getFinancingRequestsDocId();
        int distinctOtherSignersWithFileOnDoc =
                countDistinctOtherSignersWithEligibleFileOnDoc(docId, signer.getCompanySignatureId());
        int requiredEmbeddedPdfSignatures = distinctOtherSignersWithFileOnDoc + 1;

        int pdfEmbeddedSignatureCount = validateEmbeddedPdfSignatures(pdfBytes);
        if (pdfEmbeddedSignatureCount < requiredEmbeddedPdfSignatures) {
            throw new BaseException(
                    "تعداد امضای دیجیتال جاسازی‌شده در فایل PDF باید حداقل "
                            + requiredEmbeddedPdfSignatures
                            + " باشد (شامل امضای سایر صاحبان امضا که قبلاً ثبت شده‌اند: "
                            + distinctOtherSignersWithFileOnDoc
                            + " و امضای جاری شما). در فایل ارسال‌شده "
                            + pdfEmbeddedSignatureCount
                            + " امضا شناسایی شد.",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("uploadFinancingRequestContractUserSign financingRequestsId=%s required=%s found=%s docId=%s",
                            financingRequestsId, requiredEmbeddedPdfSignatures, pdfEmbeddedSignatureCount, docId));
        }

        String signPayload = Base64.getEncoder().encodeToString(pdfBytes);
        String safeName = "contract-signed-" + signer.getNationalCode() + ".pdf";

        FinancingRequestsDocSign row = financingRequestsDocSignRepository
                .findByFinancingRequestsSignIdAndSignatureId(docId, signer.getCompanySignatureId())
                .orElseGet(() -> FinancingRequestsDocSign.builder()
                        .financingRequestsSignId(docId)
                        .signatureId(signer.getCompanySignatureId())
                        .build());
        row.setSignFile(signPayload);
        row.setFileName(safeName);
        row.setFileSize(pdfBytes.length);
        row.setSignDate(LocalDateTime.now());
        row.setIsEnable(BigDecimal.ONE);
        row.setSignerNationalCode(signer.getNationalCode());
        financingRequestsDocSignRepository.save(row);

        Set<BigDecimal> uploadedSignatureIdsAcrossRequest =
                mergeSignedSignatureIdsAcrossFinancingRequest(financingRequestsId);
        Set<String> signedNationalCodesAcrossRequest =
                mergeSignedNationalCodesAcrossFinancingRequest(financingRequestsId);

        List<CompanySignature> requiredForSignerGroup =
                listActiveSignersForCondition(buyerCompanyId, signer.getConditionId());
        Set<BigDecimal> requiredIds = requiredForSignerGroup.stream()
                .map(CompanySignature::getCompanySignatureId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new));

        int uploadedCountForSignerGroup = (int) requiredForSignerGroup.stream()
                .filter(cs -> isSignerContractUploaded(cs,
                        signedNationalCodesAcrossRequest, uploadedSignatureIdsAcrossRequest))
                .count();

        if (signComplete) {
            BigDecimal completedConditionId = resolveFullySignedConditionId(
                    conditionGroups,
                    buyerCompanyId,
                    uploadedSignatureIdsAcrossRequest,
                    signedNationalCodesAcrossRequest,
                    signer.getConditionId());
            if (completedConditionId == null) {
                throw new BaseException(
                        "تکمیل امضا ممکن نیست: برای هیچ گروه شرایط امضا، فایل امضا برای همه کدهای ملی الزام‌آور ثبت نشده است.",
                        ErrorCode.INVALID_REQUEST.getCode(),
                        fmt("uploadFinancingRequestContractUserSign signComplete financingRequestsId=%s buyerCompanyId=%s signatureId=%s",
                                financingRequestsId, buyerCompanyId, signatureId));
            }

            List<CompanySignature> requiredForCompleted =
                    listActiveSignersForCondition(buyerCompanyId, completedConditionId);


//            assertAllActiveSignersProfileCompleteForCondition(requiredForCompleted);

            Set<BigDecimal> requiredForCompletedIds = requiredForCompleted.stream()
                    .map(CompanySignature::getCompanySignatureId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(HashSet::new));
            requiredIds = requiredForCompletedIds;
            uploadedCountForSignerGroup = (int) requiredForCompleted.stream()
                    .filter(cs -> isSignerContractUploaded(cs, signedNationalCodesAcrossRequest, uploadedSignatureIdsAcrossRequest))
                    .count();

            doc.setSignIsComplete(BigDecimal.ONE);
            doc.setSignDoc(signPayload);
            doc.setModifyDate(LocalDateTime.now());
            doc.setCompanySignatureConditionId(completedConditionId);
            financingRequestsDocRepository.save(doc);

            workflowService.processAction(
                    doc.getFinancingRequestsId(),
                    "SIGN",
                    "USER",
                    BigDecimal.ZERO,
                    "امضای قرارداد توسط صاحبین امضا انجام شد",
                    null,
                    null,
                    null
            );

        }

        FinancingRequestsDoc latestDoc = financingRequestsDocRepository.findById(docId).orElse(doc);
        boolean docMarkedComplete = latestDoc.getSignIsComplete() != null
                && latestDoc.getSignIsComplete().compareTo(BigDecimal.ONE) == 0;

        return FinancingRequestDocSignUploadResultDTO.builder()
                .signIsCompleteOnDocument(docMarkedComplete)
                .requiredSignerCount(requiredIds.size())
                .uploadedSignerCount(uploadedCountForSignerGroup)
                .pdfEmbeddedSignatureCount(pdfEmbeddedSignatureCount)
                .build();
    }


    @Transactional(readOnly = true)
    public SellerBuyerCompaniesResponseDTO getSellerBuyerCompanies(BigDecimal financingRequestsId) {
        FinancingRequests fr = financingRequestsRepository.findById(financingRequestsId)
                .orElseThrow(() -> new BaseException("درخواست مالی پیدا نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("getSellerBuyerCompanies financingRequestsId=%s", financingRequestsId)));

        Company sellerCompany = null;
        if (fr.getBeneficiaryCompanyId() != null) {
            sellerCompany = companyRepository.findById(fr.getBeneficiaryCompanyId()).orElse(null);
        }

        Company buyerCompany = null;
        if (fr.getCreditAccountsId() != null) {
            CreditAccounts creditAccount = creditAccountsRepository.findById(fr.getCreditAccountsId()).orElse(null);
            if (creditAccount != null && creditAccount.getCompanyId() != null) {
                buyerCompany = companyRepository.findById(creditAccount.getCompanyId()).orElse(null);
            }
        }

        return SellerBuyerCompaniesResponseDTO.builder()
                .sellerCompany(sellerCompany != null ? mapToCompanyFullDTO(sellerCompany) : null)
                .buyerCompany(buyerCompany != null ? mapToCompanyFullDTO(buyerCompany) : null)
                .build();
    }

    private CompanyFullDTO mapToCompanyFullDTO(Company c) {
        String companyTypeStr = c.getCompanyType() != null ? c.getCompanyType().name() : null;
        return CompanyFullDTO.builder()
                .companyId(c.getCompanyId())
                .name(c.getName())
                .customeName(c.getCustomeName())
                .enName(c.getEnName())
                .nationalId(c.getNationalId())
                .createDate(c.getCreateDate())
                .modifyDate(c.getModifyDate())
                .companyType(companyTypeStr)
                .registerId(c.getRegisterId())
                .status(c.getStatus())
                .phone(c.getPhone())
                .email(c.getEmail())
                .address(c.getAddress())
                .birthCityCode(c.getBirthCityCode())
                .birthdate(c.getBirthdate())
                .registrationDate(c.getRegistrationDate())
                .registrationCityCode(c.getRegistrationCityCode())
                .postalCode(c.getPostalCode())
                .genderType(c.getGenderType())
                .isProvider(c.getIsProvider())
                .website(c.getWebsite())
                .fax(c.getFax())
                .bussinessIsComplete(c.getBussinessIsComplete())
                .signatureIsComplete(c.getSignatureIsComplete())
                .bankIsComplete(c.getBankIsComplete())
                .isBankCustomer(c.getIsBankCustomer())
                .build();
    }


//    @Transactional(readOnly = true)
//    public PageResponse<FinancingRequestDTO> getFinancialRequestsByBuyerCompanyId(
//            BigDecimal companyId, Pageable pageable) {
//        return getFinancialRequestsByBuyerCompanyId(companyId, pageable, null);
//    }

    @Transactional(readOnly = true)
    public PageResponse<FinancingRequestDTO> getFinancialRequestsByBuyerCompanyId(
            BigDecimal companyId, Pageable pageable, String userRole, BigDecimal creditTypeId) {
        log.debug("Getting paginated financial requests for buyer company ID: {}, page: {}, size: {}",
                companyId, pageable.getPageNumber(), pageable.getPageSize());

        if (companyId == null) {
            throw new BaseException("اطلاعات شرکت وجود ندارد", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("getFinancialRequestsByBuyerCompanyId page=%s", pageable.getPageNumber()));
        }

//        List<BigDecimal> reviewStatuses = List.of(BigDecimal.ONE, BigDecimal.valueOf(2), BigDecimal.valueOf(3), BigDecimal.valueOf(4),
//                BigDecimal.valueOf(5), BigDecimal.valueOf(6), BigDecimal.valueOf(7), BigDecimal.valueOf(8), BigDecimal.valueOf(9));

        List<BigDecimal> creditTypeIds = List.of(BigDecimal.ZERO);
        if (creditTypeId.compareTo(BigDecimal.ONE) == 0) {
            creditTypeIds = List.of(BigDecimal.ONE, BigDecimal.valueOf(4), BigDecimal.valueOf(5));
        } else if (creditTypeId.compareTo(BigDecimal.valueOf(2)) == 0) {
            creditTypeIds = List.of(BigDecimal.valueOf(2));
        }

        Page<FinancingRequestWithRemainingDTO> financingRequestsPage =
                financingRequestsRepository.findByBuyerCompanyIdAndStatusInWithInvoices(
                        companyId, creditTypeIds, pageable);


        List<FinancingRequestDTO> financingRequestDTOs = financingRequestsPage.getContent().stream()
                .map(row -> {
                    FinancingRequestDTO dto = mapToFinancingRequestDTO(
                            row.getFinancingRequest(), userRole, AllowedActionsAudience.BUYER_USER_LIST);
                    applyRemainingAmountAndEndorsement(dto, row, companyId);
                    return dto;
                })
                .collect(Collectors.toList());

        return PageResponse.<FinancingRequestDTO>builder()
                .content(financingRequestDTOs)
                .pageNumber(financingRequestsPage.getNumber())
                .pageSize(financingRequestsPage.getSize())
                .totalElements(financingRequestsPage.getTotalElements())
                .totalPages(financingRequestsPage.getTotalPages())
                .first(financingRequestsPage.isFirst())
                .last(financingRequestsPage.isLast())
                .build();
    }


//    @Transactional(readOnly = true)
//    public PageResponse<FinancingRequestDTO> getFinancialRequestsBySellerCompanyId(
//            BigDecimal companyId, Pageable pageable) {
//        return getFinancialRequestsBySellerCompanyId(companyId, pageable, null);
//    }

    @Transactional(readOnly = true)
    public PageResponse<FinancingRequestDTO> getFinancialRequestsBySellerCompanyId(
            BigDecimal companyId, Pageable pageable, String userRole, BigDecimal creditTypeId) {
        log.debug("Getting paginated financial requests for seller company ID: {}, page: {}, size: {}",
                companyId, pageable.getPageNumber(), pageable.getPageSize());

        if (companyId == null) {
            throw new BaseException("Company ID is required", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("getFinancialRequestsBySellerCompanyId page=%s", pageable.getPageNumber()));
        }

//        List<BigDecimal> reviewStatuses = List.of(BigDecimal.ONE, BigDecimal.valueOf(2), BigDecimal.valueOf(3), BigDecimal.valueOf(4),
//                BigDecimal.valueOf(5), BigDecimal.valueOf(6), BigDecimal.valueOf(7), BigDecimal.valueOf(8), BigDecimal.valueOf(9));
//        Page<FinancingRequests> financingRequestsPage =
//                financingRequestsRepository.findBySellerCompanyIdAndStatusInWithInvoices(
//                        companyId, reviewStatuses, pageable);
        List<BigDecimal> creditTypeIds = List.of(BigDecimal.ZERO);
        if (creditTypeId.compareTo(BigDecimal.ONE) == 0) {
            creditTypeIds = List.of(BigDecimal.ONE, BigDecimal.valueOf(4), BigDecimal.valueOf(5));
        } else if (creditTypeId.compareTo(BigDecimal.valueOf(2)) == 0) {
            creditTypeIds = List.of(BigDecimal.valueOf(2));
        }

        Page<FinancingRequestWithRemainingDTO> financingRequestsPage =
                financingRequestsRepository.findBySellerCompanyIdAndcreditTypeWithInvoices(
                        companyId, creditTypeIds, pageable);

        // Reflect actual invoice tax statuses (including manual branch inquiries) for the seller gate
        List<BigDecimal> financingRequestIds = financingRequestsPage.getContent().stream()
                .map(FinancingRequestWithRemainingDTO::getFinancingRequest)
                .filter(Objects::nonNull)
                .map(FinancingRequests::getFinancingRequestsId)
                .collect(Collectors.toList());
        Map<BigDecimal, Boolean> invoicesTaxInquiryCompleteByRequestId =
                resolveInvoicesTaxInquiryCompleteByFinancingRequestIds(financingRequestIds);

        List<FinancingRequestDTO> financingRequestDTOs = financingRequestsPage.getContent().stream()
                .map(row -> {
                    FinancingRequestDTO dto = mapToFinancingRequestDTO(
                            row.getFinancingRequest(), userRole, AllowedActionsAudience.SELLER_USER_LIST);
                    applyRemainingAmountAndEndorsement(dto, row, companyId);
                    if (row.getFinancingRequest() != null) {
                        dto.setInvoicesTaxInquiryComplete(invoicesTaxInquiryCompleteByRequestId.getOrDefault(
                                row.getFinancingRequest().getFinancingRequestsId(), false));
                    }
                    return dto;
                })
                .collect(Collectors.toList());

        return PageResponse.<FinancingRequestDTO>builder()
                .content(financingRequestDTOs)
                .pageNumber(financingRequestsPage.getNumber())
                .pageSize(financingRequestsPage.getSize())
                .totalElements(financingRequestsPage.getTotalElements())
                .totalPages(financingRequestsPage.getTotalPages())
                .first(financingRequestsPage.isFirst())
                .last(financingRequestsPage.isLast())
                .build();
    }


    @Transactional(readOnly = true)
    public PageResponse<FinancingRequestDTO> getSuccessFinancialRequests(Pageable pageable) {
        log.debug("Getting all paginated financial requests (all companies), page: {}, size: {}",
                pageable.getPageNumber(), pageable.getPageSize());

        Page<FinancingRequests> financingRequestsPage =
                financingRequestsRepository.findSuccessInvoices(pageable);

        List<FinancingRequestDTO> financingRequestDTOs = financingRequestsPage.getContent().stream()
                .map(this::mapToFinancingRequestDTO)
                .collect(Collectors.toList());

        return PageResponse.<FinancingRequestDTO>builder()
                .content(financingRequestDTOs)
                .pageNumber(financingRequestsPage.getNumber())
                .pageSize(financingRequestsPage.getSize())
                .totalElements(financingRequestsPage.getTotalElements())
                .totalPages(financingRequestsPage.getTotalPages())
                .first(financingRequestsPage.isFirst())
                .last(financingRequestsPage.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public PageResponse<FinancingRequestDTO> getDiscountSuccessFinancialRequests(Pageable pageable, String userRole, Long branchId) {
        log.debug("Getting paginated discount financial requests (creditType=5, status=3), page: {}, size: {}, role: {}, branchId: {}",
                pageable.getPageNumber(), pageable.getPageSize(), userRole, branchId);

        BigDecimal branchIdFilter = resolveBranchIdFilter(userRole, branchId, "getDiscountSuccessFinancialRequests");

        Page<FinancingRequests> financingRequestsPage =
                financingRequestsRepository.findByCreditTypeAndStatusWithInvoices(
                        BigDecimal.valueOf(5), BigDecimal.valueOf(3), branchIdFilter, pageable);

        List<FinancingRequestDTO> financingRequestDTOs = financingRequestsPage.getContent().stream()
                .map(this::mapToFinancingRequestDTO)
                .collect(Collectors.toList());

        return PageResponse.<FinancingRequestDTO>builder()
                .content(financingRequestDTOs)
                .pageNumber(financingRequestsPage.getNumber())
                .pageSize(financingRequestsPage.getSize())
                .totalElements(financingRequestsPage.getTotalElements())
                .totalPages(financingRequestsPage.getTotalPages())
                .first(financingRequestsPage.isFirst())
                .last(financingRequestsPage.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public PageResponse<FinancingRequestDTO> getElectronicBaratRepaymentFinancialRequests(Pageable pageable, String userRole, Long branchId) {
        log.debug("Getting electronic barat repayment candidates (status in 8,9, creditType=1, not in REPAYMENTS), page: {}, size: {}, role: {}, branchId: {}",
                pageable.getPageNumber(), pageable.getPageSize(), userRole, branchId);

        BigDecimal branchIdFilter = resolveBranchIdFilter(userRole, branchId, "getElectronicBaratRepaymentFinancialRequests");

        Page<FinancingRequests> financingRequestsPage =
                financingRequestsRepository.findElectronicBaratForRepayment(branchIdFilter, pageable);

        List<FinancingRequestDTO> financingRequestDTOs = financingRequestsPage.getContent().stream()
                .map(this::mapToFinancingRequestDTO)
                .collect(Collectors.toList());

        return PageResponse.<FinancingRequestDTO>builder()
                .content(financingRequestDTOs)
                .pageNumber(financingRequestsPage.getNumber())
                .pageSize(financingRequestsPage.getSize())
                .totalElements(financingRequestsPage.getTotalElements())
                .totalPages(financingRequestsPage.getTotalPages())
                .first(financingRequestsPage.isFirst())
                .last(financingRequestsPage.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public PageResponse<FinancingRequestDTO> getFailFinancialRequests(Pageable pageable) {
        log.debug("Getting all paginated financial requests (all companies), page: {}, size: {}",
                pageable.getPageNumber(), pageable.getPageSize());

        Page<FinancingRequests> financingRequestsPage =
                financingRequestsRepository.findFailInvoices(pageable);

        List<FinancingRequestDTO> financingRequestDTOs = financingRequestsPage.getContent().stream()
                .map(this::mapToFinancingRequestDTO)
                .collect(Collectors.toList());

        return PageResponse.<FinancingRequestDTO>builder()
                .content(financingRequestDTOs)
                .pageNumber(financingRequestsPage.getNumber())
                .pageSize(financingRequestsPage.getSize())
                .totalElements(financingRequestsPage.getTotalElements())
                .totalPages(financingRequestsPage.getTotalPages())
                .first(financingRequestsPage.isFirst())
                .last(financingRequestsPage.isLast())
                .build();
    }

    @Transactional(readOnly = true)
    public PageResponse<FinancingRequestDTO> getReviweFinancialRequests(Pageable pageable) {
        log.debug("Getting all paginated financial requests (all companies), page: {}, size: {}",
                pageable.getPageNumber(), pageable.getPageSize());

        Page<FinancingRequests> financingRequestsPage =
                financingRequestsRepository.findreViweInvoices(pageable);

        List<FinancingRequestDTO> financingRequestDTOs = financingRequestsPage.getContent().stream()
                .map(this::mapToFinancingRequestDTO)
                .collect(Collectors.toList());

        return PageResponse.<FinancingRequestDTO>builder()
                .content(financingRequestDTOs)
                .pageNumber(financingRequestsPage.getNumber())
                .pageSize(financingRequestsPage.getSize())
                .totalElements(financingRequestsPage.getTotalElements())
                .totalPages(financingRequestsPage.getTotalPages())
                .first(financingRequestsPage.isFirst())
                .last(financingRequestsPage.isLast())
                .build();
    }


    @Transactional(readOnly = true)
    public PageResponse<FinancingRequestDTO> getDueDateFinancialRequests(Pageable pageable, String userRole, Long branchId) {
        log.debug("Getting due-date financial requests, page: {}, size: {}, role: {}, branchId: {}",
                pageable.getPageNumber(), pageable.getPageSize(), userRole, branchId);

        BigDecimal branchIdFilter = resolveBranchIdFilter(userRole, branchId, "getDueDateFinancialRequests");

        Page<FinancingRequests> financingRequestsPage =
                financingRequestsRepository.findDueDateInvoices(branchIdFilter, pageable);

        List<BigDecimal> financingRequestIds = financingRequestsPage.getContent().stream()
                .map(FinancingRequests::getFinancingRequestsId)
                .collect(Collectors.toList());

        List<FinancingRequestsIdWithIssuerPaidStatus> frIdsWithIssuerPaidStatusList = financingSettelmentsRepository.findFinancingRequestIdsAndPaidStatusByFinancingRequestIdIn(financingRequestIds);

        Map<BigDecimal, Integer> frIdsWithIssuerPaidStatusMap = new HashMap<>();
        frIdsWithIssuerPaidStatusList.forEach(frIdsWithIssuerPaidStatus -> {
            frIdsWithIssuerPaidStatusMap.put(frIdsWithIssuerPaidStatus.getFinancingRequestsId(), frIdsWithIssuerPaidStatus.getIssuerPaidStatus());
        });

//        Set<BigDecimal> settledRequestIds = financingRequestIds.isEmpty()
//                ? Collections.emptySet()
//                : new HashSet<>(financingSettelmentsRepository
//                .findFinancingRequestIdsByFinancingRequestIdIn(financingRequestIds));

        Set<BigDecimal> settledRequestIds = financingRequestIds.isEmpty()
                ? Collections.emptySet()
                : new HashSet<>(frIdsWithIssuerPaidStatusMap.keySet());

//        List<FinancingRequestDTO> financingRequestDTOs = financingRequestsPage.getContent().stream()
//                .map(fr -> {
//                    FinancingRequestDTO dto = mapToFinancingRequestDTO(fr);
//                    dto.setSettle(settledRequestIds.contains(fr.getFinancingRequestsId()));
//                    return dto;
//                })
//                .collect(Collectors.toList());

        List<FinancingRequestDTO> financingRequestDTOs = financingRequestsPage.getContent().stream()
                .map(fr -> {
                    FinancingRequestDTO dto = mapToFinancingRequestDTO(fr);
                    dto.setSettle(settledRequestIds.contains(fr.getFinancingRequestsId()));
                    dto.setIssuerPaidStatus(IssuerPaidStatus.fromValue(frIdsWithIssuerPaidStatusMap.get(fr.getFinancingRequestsId())));
                    dto.setIssuerPaidStatusDescription(IssuerPaidStatus.getTitle(frIdsWithIssuerPaidStatusMap.get(fr.getFinancingRequestsId())));
                    return dto;
                })
                .collect(Collectors.toList());

        return PageResponse.<FinancingRequestDTO>builder()
                .content(financingRequestDTOs)
                .pageNumber(financingRequestsPage.getNumber())
                .pageSize(financingRequestsPage.getSize())
                .totalElements(financingRequestsPage.getTotalElements())
                .totalPages(financingRequestsPage.getTotalPages())
                .first(financingRequestsPage.isFirst())
                .last(financingRequestsPage.isLast())
                .build();
    }

    private BigDecimal resolveBranchIdFilter(String userRole, Long branchId, String context) {
        if ("BRANCH".equalsIgnoreCase(userRole)
                || "BRANCHM".equalsIgnoreCase(userRole)
                || "BRANCHH".equalsIgnoreCase(userRole)) {
            if (branchId == null) {
                throw new BaseException("شناسه شعبه در توکن وجود ندارد", ErrorCode.IDENTITY_INFORMATION_IS_INCOMPLETE.getCode(),
                        fmt("%s role=%s branchId=null", context, userRole));
            }
            return BigDecimal.valueOf(branchId);
        } else {
            if (branchId == null) {
                throw new BaseException("فقط کاربر شعبه دسترسی مشاهده دارد", ErrorCode.INVALID_TOKEN.getCode(),
                        fmt("%s role=%s branchId=null", context, userRole));
            }
        }
        return null;
    }


    @Transactional(readOnly = true)
    public PageResponse<FinancingRequestDTO> searchBartRequest(BigDecimal companyId, Long branchId,
                                                               BaratSearchRequestDTO baratSearchRequestDTO, Role role,
                                                               BigDecimal creditTypeId) {
        String sortBy = "financingRequestsId";
        String sortDir = "DESC";

        Sort sort = sortDir.equalsIgnoreCase("ASC")
                ? Sort.by(sortBy).ascending()
                : Sort.by(sortBy).descending();

        Pageable pageable = PageRequest.of(baratSearchRequestDTO.getPage(), baratSearchRequestDTO.getSize(), sort);

        List<BigDecimal> statuses = resolveBaratSearchStatuses(baratSearchRequestDTO.getStatus());

        List<BigDecimal> baratTYpe;

        if (creditTypeId.compareTo(BigDecimal.ONE) == 0) {
            baratTYpe = Arrays.asList(BigDecimal.ONE, BigDecimal.valueOf(4), BigDecimal.valueOf(5));
        } else {
            baratTYpe = Arrays.asList(BigDecimal.valueOf(2));
        }

        Page<FinancingRequests> financingRequestsPage =
                financingRequestsRepository.searchBarart(
                        statuses,
                        branchId == null ? null : BigDecimal.valueOf(branchId),
                        blankToNull(baratSearchRequestDTO.getSellerNationalId()),
                        blankToNull(baratSearchRequestDTO.getSellerCompanyName()),
                        blankToNull(baratSearchRequestDTO.getBuyerNationalId()),
                        blankToNull(baratSearchRequestDTO.getBuyerCompanyName()),
                        (baratSearchRequestDTO.getStartDate() == null ||
                                baratSearchRequestDTO.getStartDate().isBlank())
                                ? null
                                : oracleDateConverter.shamsiToGeorgian(
                                baratSearchRequestDTO.getStartDate()
                        ),
                        (baratSearchRequestDTO.getEndDate() == null ||
                                baratSearchRequestDTO.getEndDate().isBlank())
                                ? null
                                : oracleDateConverter.shamsiToGeorgian(
                                baratSearchRequestDTO.getEndDate()
                        ),
                        baratTYpe,
                        pageable);

        List<FinancingRequestDTO> financingRequestDTOs = financingRequestsPage.getContent().stream()
                .map(this::mapToFinancingRequestDTO)
                .collect(Collectors.toList());

        return PageResponse.<FinancingRequestDTO>builder()
                .content(financingRequestDTOs)
                .pageNumber(financingRequestsPage.getNumber())
                .pageSize(financingRequestsPage.getSize())
                .totalElements(financingRequestsPage.getTotalElements())
                .totalPages(financingRequestsPage.getTotalPages())
                .first(financingRequestsPage.isFirst())
                .last(financingRequestsPage.isLast())
                .build();
    }

    private List<BigDecimal> resolveBaratSearchStatuses(BigDecimal statusFilter) {
        if (statusFilter == null || statusFilter.compareTo(BigDecimal.ZERO) == 0) {
            return List.of(BigDecimal.ONE, BigDecimal.valueOf(2), BigDecimal.valueOf(3), BigDecimal.valueOf(4),
                    BigDecimal.valueOf(5), BigDecimal.valueOf(6), BigDecimal.valueOf(7), BigDecimal.valueOf(8),
                    BigDecimal.valueOf(9));
        }

        if (statusFilter.compareTo(BigDecimal.ONE) == 0) {
            return List.of(BigDecimal.valueOf(2), BigDecimal.valueOf(3));
        }
        if (statusFilter.compareTo(BigDecimal.valueOf(2)) == 0) {
            return List.of(BigDecimal.valueOf(4), BigDecimal.valueOf(6));
        }
        if (statusFilter.compareTo(BigDecimal.valueOf(3)) == 0) {

            return List.of(BigDecimal.valueOf(5), BigDecimal.valueOf(7));
        }
        if (statusFilter.compareTo(BigDecimal.valueOf(4)) == 0) {
            return List.of(BigDecimal.valueOf(8));
        }
        if (statusFilter.compareTo(BigDecimal.valueOf(5)) == 0) {
            return List.of(BigDecimal.valueOf(9));
        }
        return List.of(statusFilter);
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }


    @Transactional
    public FinancingRequestDTO confirmGamRequest(ConfirmGamDTO confirmGamDTO, String userRole, Long
            branchId) {


        FinancingRequests financingRequest = financingRequestsRepository.findById(confirmGamDTO.getFinancingRequestId())
                .orElseThrow(() -> new BaseException("درخواست مالی یافت نشد", INVALID_REQUEST.getCode(),
                        fmt("confirmGamRequest service not found  financingRequestsId=%s ",
                                confirmGamDTO.getFinancingRequestId())));


        if (!(financingRequest.getStatus().compareTo(BigDecimal.ONE) == 0 ||
                financingRequest.getStatus().compareTo(new BigDecimal("2")) == 0)) {

            throw new BaseException("درخواست مالی امکان تغییر وضعیت را ندارد", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("confirmGamRequest service not valid inancingRequestsId=%s  status=%s", confirmGamDTO.getFinancingRequestId(), financingRequest.getStatus()));

        }

        if (confirmGamDTO.isSuccess()) {
            financingRequest.setStatus(BigDecimal.valueOf(3));
            financingRequest.setSepamBaratNumber(confirmGamDTO.getGamCode());
        } else {
            financingRequest.setStatus(BigDecimal.valueOf(7));
        }

        FinancingRequests saved = financingRequestsRepository.saveAndFlush(financingRequest);


        FinancingAllocations buildFinancingAllocations = FinancingAllocations.builder()
                .financingRequestsId(financingRequest.getFinancingRequestsId())
                .allocationStatus(BigDecimal.ONE)
                .levelNo(BigDecimal.ONE)
                .parentAllocationId(financingRequest.getParentFinancingRequestsId())
                .rootAllocationId(financingRequest.getRootParentFinancingRequestsId())
                .originalAmount(financingRequest.getApprovedAmount())
                .remainingAmount(financingRequest.getApprovedAmount())
                .beneficiaryCompanyId(financingRequest.getBeneficiaryCompanyId())
                .originalAmount(financingRequest.getApprovedAmount())
                .build();


        financingAllocationsRepository.save(buildFinancingAllocations);

        applyCreditUtilizationAfterFinalApproval(financingRequest);


        AllowedActionsAudience audience = resolveBranchReviewAudience(userRole);
        return mapToFinancingRequestDTO(saved, userRole, audience);


    }


    private void applyCreditUtilizationAfterFinalApproval(FinancingRequests fr) {
        CreditAccounts ca = fr.getCreditAccounts();
        if (ca == null || ca.getCreditAccountsId() == null || fr.getApprovedAmount() == null) {
            return;
        }
        BigDecimal approved = fr.getApprovedAmount();
        BigDecimal prevUtil = ca.getUtilizedAmount() != null ? ca.getUtilizedAmount() : BigDecimal.ZERO;
        BigDecimal newUtilized = prevUtil.add(approved);
        BigDecimal newAvailable;
        if (ca.getTotalLimit() != null) {
            newAvailable = ca.getTotalLimit().subtract(newUtilized);
        } else {
            BigDecimal prevAvail = ca.getAvailableAmount() != null ? ca.getAvailableAmount() : BigDecimal.ZERO;
            newAvailable = prevAvail.subtract(approved);
        }
        creditAccountsRepository.updateUtilizedAndAvailableById(
                ca.getCreditAccountsId(),
                newUtilized,
                newAvailable,
                LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public PageResponse<FinancingRequestDTO> getReviweFinancialRequests(Pageable pageable, String userRole, Long
            branchId, BigDecimal creditType) {
        log.debug("Getting all paginated financial requests (all companies), page: {}, size: {}, userRole: {}",
                pageable.getPageNumber(), pageable.getPageSize(), userRole);


        List<BigDecimal> creditTypeIds = List.of(BigDecimal.ZERO);

        if (creditType.compareTo(BigDecimal.ONE) == 0) {
            creditTypeIds = List.of(BigDecimal.ONE, BigDecimal.valueOf(4), BigDecimal.valueOf(5));
        } else if (creditType.compareTo(BigDecimal.valueOf(2)) == 0) {
            creditTypeIds = List.of(BigDecimal.valueOf(2));
        }

        Page<FinancingRequests> financingRequestsPage =
                financingRequestsRepository.findReviweInvoices(creditTypeIds, pageable);

        List<BigDecimal> financingRequestIds = financingRequestsPage.getContent().stream()
                .map(FinancingRequests::getFinancingRequestsId)
                .collect(Collectors.toList());

        Map<BigDecimal, Boolean> invoicesTaxInquiryCompleteByRequestId =
                resolveInvoicesTaxInquiryCompleteByFinancingRequestIds(financingRequestIds);

        AllowedActionsAudience audience = resolveBranchReviewAudience(userRole);

        List<FinancingRequestDTO> financingRequestDTOs = financingRequestsPage.getContent().stream()
                .map(fr -> {
                    FinancingRequestDTO dto = mapToFinancingRequestDTO(fr, userRole, audience);
                    dto.setInvoicesTaxInquiryComplete(
                            invoicesTaxInquiryCompleteByRequestId.getOrDefault(fr.getFinancingRequestsId(), false));
                    return dto;
                })
                .collect(Collectors.toList());

        return PageResponse.<FinancingRequestDTO>builder()
                .content(financingRequestDTOs)
                .pageNumber(financingRequestsPage.getNumber())
                .pageSize(financingRequestsPage.getSize())
                .totalElements(financingRequestsPage.getTotalElements())
                .totalPages(financingRequestsPage.getTotalPages())
                .first(financingRequestsPage.isFirst())
                .last(financingRequestsPage.isLast())
                .build();
    }


    @Transactional(readOnly = true)
    public PageResponse<FinancingRequestDTO> getFinancialRequestsByStatus(
            Pageable pageable, BigDecimal companyId, Role role) {
        List<BigDecimal> statuses = List.of(BigDecimal.ONE, BigDecimal.valueOf(2));

        log.debug("Getting financial requests (status 1,2) - role: {}, companyId: {}, page: {}, size: {}",
                role, companyId, pageable.getPageNumber(), pageable.getPageSize());

        Page<FinancingRequests> financingRequestsPage;
        if (role == Role.ADMIN) {
            financingRequestsPage = financingRequestsRepository.findByStatusInWithInvoices(statuses, pageable);
        } else if (role == Role.BRANCH && companyId != null) {
            financingRequestsPage = financingRequestsRepository.findByCompanyIdAndStatusInWithInvoices(
                    companyId, statuses, pageable);
        } else {
            financingRequestsPage = financingRequestsRepository.findByStatusInWithInvoices(statuses, pageable);
        }

        List<FinancingRequestDTO> financingRequestDTOs = financingRequestsPage.getContent().stream()
                .map(this::mapToFinancingRequestDTO)
                .collect(Collectors.toList());

        return PageResponse.<FinancingRequestDTO>builder()
                .content(financingRequestDTOs)
                .pageNumber(financingRequestsPage.getNumber())
                .pageSize(financingRequestsPage.getSize())
                .totalElements(financingRequestsPage.getTotalElements())
                .totalPages(financingRequestsPage.getTotalPages())
                .first(financingRequestsPage.isFirst())
                .last(financingRequestsPage.isLast())
                .build();
    }


    private InvoiceDTO mapToInvoiceDTO(Invoices invoice) {
        return InvoiceDTO.builder()
                .invoicesId(invoice.getInvoicesId())
                .financingRequestsId(invoice.getFinancingRequestsId())
                .taxId(invoice.getTaxId())
                .invoiceDate(invoice.getInvoiceDate())
                .invoiceAmount(invoice.getInvoiceAmount())
                .invoiceNo(invoice.getInvoiceNo())
                .invoiceDocName(invoice.getInvoiceDocName())
                .invoiceTaxInquiryStatus(invoice.getInvoicesTaxStatus().compareTo(BigDecimal.ZERO) == 1 ? true : false)
                .invoiceTaxInquiryStatusName(invoice.getInvoicesTaxStatusName())
                .invoicesTaxInquiryCount(invoice.getInvoicesTaxInquiryCount())
                .build();
    }

    @Transactional(readOnly = true)
    public PageResponse<FinancingRequestDTO> getFinancialRequests(Pageable pageable, Role role, BigDecimal
            compamnyId) {
        log.debug("Getting all paginated financial requests (all companies), page: {}, size: {}",
                pageable.getPageNumber(), pageable.getPageSize());

        Page<FinancingRequests> financingRequestsPage =
                financingRequestsRepository.findAllReviewWithInvoices(pageable);

        List<FinancingRequestDTO> financingRequestDTOs = financingRequestsPage.getContent().stream()
                .map(this::mapToFinancingRequestDTO)
                .collect(Collectors.toList());

        return PageResponse.<FinancingRequestDTO>builder()
                .content(financingRequestDTOs)
                .pageNumber(financingRequestsPage.getNumber())
                .pageSize(financingRequestsPage.getSize())
                .totalElements(financingRequestsPage.getTotalElements())
                .totalPages(financingRequestsPage.getTotalPages())
                .first(financingRequestsPage.isFirst())
                .last(financingRequestsPage.isLast())
                .build();
    }

    private Map<BigDecimal, Boolean> resolveInvoicesTaxInquiryCompleteByFinancingRequestIds(
            List<BigDecimal> financingRequestIds) {
        if (financingRequestIds == null || financingRequestIds.isEmpty()) {
            return Collections.emptyMap();
        }

        List<Invoices> invoices = invoicesRepository.findByFinancingRequestsIdIn(financingRequestIds);
        Map<BigDecimal, List<Invoices>> invoicesByRequestId = invoices.stream()
                .collect(Collectors.groupingBy(Invoices::getFinancingRequestsId));

        Map<BigDecimal, Boolean> result = new HashMap<>();
        for (BigDecimal financingRequestId : financingRequestIds) {
            List<Invoices> requestInvoices = invoicesByRequestId.getOrDefault(financingRequestId, List.of());
            result.put(financingRequestId, areAllInvoicesTaxInquiryComplete(requestInvoices));
        }
        return result;
    }

    private static boolean areAllInvoicesTaxInquiryComplete(List<Invoices> invoices) {
        if (invoices == null || invoices.isEmpty()) {
            return false;
        }
        return invoices.stream()
                .allMatch(invoice -> invoice.getInvoicesTaxStatus() != null
                        && invoice.getInvoicesTaxStatus().compareTo(BigDecimal.ONE) == 0);
    }

    private FinancingRequestDTO mapToFinancingRequestDTO(FinancingRequests financingRequest) {
        return mapToFinancingRequestDTO(financingRequest, null, AllowedActionsAudience.NONE);
    }

    private void applyRemainingAmountAndEndorsement(
            FinancingRequestDTO dto, FinancingRequestWithRemainingDTO row, BigDecimal companyId) {
        BigDecimal remainingAmount = row.getRemainingAmount();
        BigDecimal beneficiaryCompanyId = row.getFinancingRequest() != null
                ? row.getFinancingRequest().getBeneficiaryCompanyId()
                : null;
        dto.setRemainingAmount(remainingAmount);
        dto.setBeneficiaryCompanyId(beneficiaryCompanyId);
        dto.setAllowEndorsement(remainingAmount != null
                && remainingAmount.compareTo(BigDecimal.ZERO) > 0
                && companyId != null
                && beneficiaryCompanyId != null
                && companyId.compareTo(beneficiaryCompanyId) == 0);
    }


    private enum AllowedActionsAudience {
        NONE,
        BRANCH_REVIEW,
        BRANCHM_REVIEW,
        BRANCHH_REVIEW,
        SELLER_USER_LIST,
        BUYER_USER_LIST
    }


    //action for user
    private FinancingRequestDTO mapToFinancingRequestDTO(
            FinancingRequests financingRequest, String userRole, AllowedActionsAudience allowedActionsAudience) {
        // Get seller company information
        String sellerCompanyName = null;
        String sellerNationalId = null;
        if (financingRequest.getBeneficiaryCompany() != null) {
            sellerCompanyName = financingRequest.getBeneficiaryCompany().getName();
            sellerNationalId = financingRequest.getBeneficiaryCompany().getNationalId();
        }

        // Get buyer company information from CreditAccounts
        BigDecimal buyerCompanyId = null;
        String buyerCompanyName = null;
        String buyerNationalId = null;

        CreditAccounts creditAccount = financingRequest.getCreditAccounts();
        if (creditAccount == null && financingRequest.getCreditAccountsId() != null) {
            creditAccount = creditAccountsRepository.findById(financingRequest.getCreditAccountsId())
                    .orElse(null);
        }

        if (creditAccount != null && creditAccount.getCompanyId() != null) {
            buyerCompanyId = creditAccount.getCompanyId();

            Company buyerCompany = creditAccount.getCompany();
            if (buyerCompany == null) {
                buyerCompany = companyRepository.findById(buyerCompanyId).orElse(null);
            }
            if (buyerCompany != null) {
                buyerCompanyName = buyerCompany.getName();
                buyerNationalId = buyerCompany.getNationalId();
            }
        }

        // Fetch workflow state for this financing request (use association when already loaded, e.g. findReviweInvoices)
        BigDecimal workflowStatusId = null;
        String workflowStatusDescription = null;
        String workflowStatusDescriptionForUser = null;
        String workflowStateStatus = null;
        String allowedActions = null;
        String allowedRoles = null;
        String confirmComments = null;
        boolean isConfirmComments = false;

        WorkflowState workflowState = financingRequest.getWorkflowState();
        if (workflowState == null) {
            workflowState = workflowStateRepository
                    .findByFinancingRequestsId(financingRequest.getFinancingRequestsId())
                    .orElse(null);
        }

        if (workflowState != null) {
            workflowStateStatus = workflowState.getStatus(); // PENDING, IN_PROGRESS, COMPLETED, etc.
            workflowStatusId = workflowState.getCurrentStepId();

            WorkflowStep workflowStep = workflowState.getCurrentStep();
            if (workflowStep == null && workflowStatusId != null) {
                workflowStep = workflowStepRepository.findById(workflowStatusId).orElse(null);
            }
            if (workflowStep != null) {
                confirmComments = workflowStep.getConfirmComments();
                isConfirmComments = workflowStep.getIsConfirmComments() == 1;
                workflowStatusDescription = workflowStep.getStepName();
                workflowStatusDescriptionForUser = workflowStep.getStepNameForUser();
                allowedRoles = workflowStep.getAllowedRoles();
                //barat
                if (financingRequest.getCreditType().compareTo(BigDecimal.ONE) == 0 &&
                        useRawAllowedActionsForAudience(workflowStep, allowedActionsAudience)) {
                    allowedActions = workflowStep.getAllowedActions();
                    //barat discount
                } else if (financingRequest.getCreditType().compareTo(BigDecimal.valueOf(5)) == 0 &&
                        useRawAllowedActionsForAudienceDiscount(workflowStep, allowedActionsAudience)) {
                    allowedActions = workflowStep.getAllowedActions();

                } else if (financingRequest.getCreditType().compareTo(BigDecimal.valueOf(2)) == 0 &&
                        useRawAllowedActionsForAudience(workflowStep, allowedActionsAudience)) {
                    allowedActions = workflowStep.getAllowedActions();

                } else if (financingRequest.getCreditType().compareTo(BigDecimal.valueOf(4)) == 0 &&
                        useRawAllowedActionsForAudience(workflowStep, allowedActionsAudience)) {
                    allowedActions = workflowStep.getAllowedActions();

                } else if (allowedActionsAudience == AllowedActionsAudience.SELLER_USER_LIST) {
                    // Seller portal: step is not SELLER/USER — do not expose actions (USER matches buyer-only steps too).
                    allowedActions = null;
                } else if (allowedActionsAudience == AllowedActionsAudience.BUYER_USER_LIST) {
                    // Buyer portal: step is not BUYER/USER — same pattern as seller.
                    allowedActions = null;
                } else if (userRole != null) {
                    List<String> actionsForRole = workflowService.getAllowedActionsForRole(workflowStep, userRole);
                    allowedActions = actionsForRole.isEmpty() ? null : String.join(",", actionsForRole);
                } else {
                    allowedActions = workflowStep.getAllowedActions();
                }
            }
        }

        // Get status description (simple mapping - can be enhanced with lookup table if available)
        String statusDescription = getStatusDescription(financingRequest.getStatus());

        ProviderBranch branch = financingRequest.getProviderBranch();
        String branchCode = branch != null ? branch.getBranchCode() : resolveBranchCode(financingRequest.getBranchId());
        String branchName = branch != null ? branch.getBranchName() : resolveBranchName(financingRequest.getBranchId());

        return FinancingRequestDTO.builder()
                .financingRequestsId(financingRequest.getFinancingRequestsId())
                .creditAccountsId(financingRequest.getCreditAccountsId())
                .sellerCompanyId(financingRequest.getBeneficiaryCompanyId())
                .beneficiaryCompanyId(financingRequest.getBeneficiaryCompanyId())
                .sellerCompanyName(sellerCompanyName)
                .sellerNationalId(sellerNationalId)
                .buyerCompanyId(buyerCompanyId)
                .buyerCompanyName(buyerCompanyName)
                .buyerNationalId(buyerNationalId)
                .requestedAmount(financingRequest.getRequestedAmount())
                .requestedDueDate(financingRequest.getRequestedDueDate())
                .status(financingRequest.getStatus())
                .statusDescription(statusDescription)
                .workflowStatusId(workflowStatusId)
                .workflowStatusDescription(workflowStatusDescription)
                .workflowStatusDescriptionForUser(workflowStatusDescriptionForUser)
                .workflowStateStatus(workflowStateStatus)
                .allowedActions(allowedActions)
                .allowedRoles(allowedRoles)
                .createdDate(financingRequest.getCreatedDate())
                .modifyDate(financingRequest.getModifyDate())
                .approvedAmount(financingRequest.getApprovedAmount())
                .amountPerAssets(financingRequest.getAmountPerAsset())
                .approvedDueDate(financingRequest.getApprovedDueDate())
                .sepamBaratNumber(financingRequest.getSepamBaratNumber())
                .coreDocNo(financingRequest.getCoreDocNo())
                .coreGranteeFee(financingRequest.getCoreGranteeFee())
                .callReferenceId("")
                .creditTypeId(financingRequest.getCreditType())
                .creditType(financingRequest.getCreditTypeEntity().getName())
                .actionComment(confirmComments)
                .actionCommentRequired(isConfirmComments)
                .amountPerAssets(financingRequest.getAmountPerAsset())
                .branchId(financingRequest.getBranchId())
                .branchCode(branchCode)
                .branchName(branchName)
                .samatInquiry(financingRequest.getBeneficiarySamatInquiry())
                .samcheckInquiry(financingRequest.getBeneficiarySamcheckInquiry())
//                .buyerSamatInquiry(BigDecimal.ZERO)
//                .buyerSamcheckInquiry(BigDecimal.ZERO)
                .taxInquiryComplete(financingRequest.getTaxInquiryComplete())
                .orderName(financingRequest.getOrderName())
                .samatInquiryCount(financingRequest.getBeneficiarySamatInquiryCount())
                .samcheckInquiryCount(financingRequest.getBeneficiarySamcheckInquiryCount())
//                .buyerSamatInquiryCount(BigDecimal.ZERO)
//                .buyerSamcheckInquiryCount(BigDecimal.ZERO)
                .build();
    }


    private static AllowedActionsAudience resolveBranchReviewAudience(String userRole) {
        if (userRole == null || userRole.isBlank()) {
            return AllowedActionsAudience.NONE;
        }
        return switch (userRole.trim().toUpperCase()) {
            case "BRANCH" -> AllowedActionsAudience.BRANCH_REVIEW;
            case "BRANCHM" -> AllowedActionsAudience.BRANCHM_REVIEW;
            case "BRANCHH" -> AllowedActionsAudience.BRANCHH_REVIEW;
            default -> AllowedActionsAudience.NONE;
        };
    }

    private static boolean allowedRolesContain(String allowedRolesCsv, String role) {
        if (allowedRolesCsv == null || role == null) {
            return false;
        }
        for (String token : allowedRolesCsv.split(",")) {
            if (role.equalsIgnoreCase(token.trim())) {
                return true;
            }
        }
        return false;
    }

    private static boolean useRawAllowedActionsForAudience(WorkflowStep step, AllowedActionsAudience audience) {
        if (step == null || audience == null || audience == AllowedActionsAudience.NONE) {
            return false;
        }
        String actor = step.getActorType();
        String roles = step.getAllowedRoles();
        if (actor == null || roles == null) {
            return false;
        }
        return switch (audience) {
            case BRANCH_REVIEW -> "BANK".equals(actor) && allowedRolesContain(roles, "BRANCH");
            case BRANCHM_REVIEW -> "BANK".equals(actor) && allowedRolesContain(roles, "BRANCHM");
            case BRANCHH_REVIEW -> "BANK".equals(actor) && allowedRolesContain(roles, "BRANCHH");
            case SELLER_USER_LIST -> "SELLER".equals(actor) && allowedRolesContain(roles, "USER");
            case BUYER_USER_LIST -> "BUYER".equals(actor) && allowedRolesContain(roles, "USER");
            case NONE -> false;
        };
    }

    private static boolean useRawAllowedActionsForAudienceDiscount(WorkflowStep step, AllowedActionsAudience audience) {
        if (step == null || audience == null || audience == AllowedActionsAudience.NONE) {
            return false;
        }
        String actor = step.getActorType();
        String roles = step.getAllowedRoles();
        if (actor == null || roles == null) {
            return false;
        }
        return switch (audience) {
            case BRANCH_REVIEW -> "BANK".equals(actor) && allowedRolesContain(roles, "BRANCH");
            case BRANCHM_REVIEW -> "BANK".equals(actor) && allowedRolesContain(roles, "BRANCHM");
            case BRANCHH_REVIEW -> "BANK".equals(actor) && allowedRolesContain(roles, "BRANCHH");
            case SELLER_USER_LIST -> "BUYER".equals(actor) && allowedRolesContain(roles, "USER");
            case BUYER_USER_LIST -> "SELLER00".equals(actor) && allowedRolesContain(roles, "USER");
            case NONE -> false;
        };
    }

    private static byte[] decodePdfBase64(String pdfSignBase64Doc) {
        String raw = pdfSignBase64Doc.trim();
        int comma = raw.indexOf(',');
        if (raw.regionMatches(true, 0, "data:", 0, 5) && comma > 0) {
            raw = raw.substring(comma + 1).trim();
        }
        raw = raw.replaceAll("\\s+", "");
        try {
            return Base64.getDecoder().decode(raw);
        } catch (IllegalArgumentException e) {
            throw new BaseException("رشته Base64 فایل PDF نامعتبر است", ErrorCode.INVALID_PDF_FILE_STRING.getCode(),
                    fmt("decodePdfBase64 %s", e.getMessage()));
        }
    }


    private static int validateEmbeddedPdfSignatures(byte[] pdfBytes) {
        try (PDDocument document = PDDocument.load(pdfBytes)) {
            PDAcroForm acroForm = document.getDocumentCatalog().getAcroForm();
            List<Calendar> signDates = new ArrayList<>();
            int count = 0;
            if (acroForm != null) {
                for (PDField field : acroForm.getFields()) {
                    if (field instanceof PDSignatureField sf) {
                        count++;
                        PDSignature sig = sf.getSignature();
                        signDates.add(sig != null ? sig.getSignDate() : null);
                    }
                }
            }
            if (count > 0) {
                assertSignatureDatesUniform(signDates);
                return count;
            }

            String text = new String(pdfBytes, StandardCharsets.ISO_8859_1);
            if (text.contains("/ByteRange") && text.contains("/Contents")) {
                return 1;
            }
            return 0;
        } catch (IOException e) {
            log.warn("PDF signature parse failed: {}", e.getMessage());
            throw new BaseException(
                    "فایل PDF نامعتبر است یا امضای دیجیتال خوانده نشد",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("validateEmbeddedPdfSignatures IOException=%s pdfBytesLen=%s",
                            e.getMessage(), pdfBytes != null ? pdfBytes.length : -1));
        }
    }


    private static void assertSignatureDatesUniform(List<Calendar> signDates) {
        if (signDates == null || signDates.size() <= 1) {
            return;
        }
        LocalDate first = null;
        for (Calendar cal : signDates) {
            if (cal == null) {
                throw new BaseException(
                        "برای فایل PDF دارای چند امضای دیجیتال، تاریخ امضا باید برای همه امضاها در فایل ثبت شده باشد",
                        ErrorCode.INVALID_REQUEST.getCode(),
                        fmt("assertSignatureDatesUniform nullCalendar signDatesSize=%s", signDates.size()));
            }
            LocalDate d = cal.toInstant().atZone(ZoneOffset.UTC).toLocalDate();
            if (first == null) {
                first = d;
            } else if (!first.equals(d)) {
                throw new BaseException(
                        "تاریخ امضای دیجیتال همه امضاها در فایل PDF باید یکسان باشد؛ امضاها در روزهای متفاوت ثبت شده‌اند",
                        ErrorCode.INVALID_REQUEST.getCode(),
                        fmt("assertSignatureDatesUniform first=%s other=%s", first, d));
            }
        }
    }


    private CompanySignature resolveDastinehCompanySignatureByNationalCode(
            BigDecimal financingRequestsId,
            BigDecimal buyerCompanyId,
            BigDecimal financingRequestsDocId,
            String signatureNationalCode) {
        if (signatureNationalCode == null || signatureNationalCode.isBlank()) {
            throw new BaseException("کد ملی امضاکننده ارسال نشده است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("resolveDastinehCompanySignatureByNationalCode financingRequestsId=%s", financingRequestsId));
        }
        String nat = signatureNationalCode.trim();
        List<CompanySignature> byNationalCode = companySignatureRepository.findByCompanyIdAndNationalCode(
                buyerCompanyId, nat);
        List<CompanySignature> active = byNationalCode.stream()
                .filter(cs -> cs.getStatus() != null && cs.getStatus().compareTo(BigDecimal.ONE) == 0)
                .collect(Collectors.toList());
        if (active.isEmpty()) {
            throw new BaseException(
                    "امضای فعالی برای این کد ملی در شرکت جاری یافت نشد",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("resolveDastinehCompanySignatureByNationalCode buyerCompanyId=%s nat=%s",
                            buyerCompanyId, nat));
        }

        List<ContractSignConditionGroupDTO> conditionGroups =
                financingRequestSignatureStatusService.listContractSignStatusGroupedByCondition(
                        financingRequestsId, buyerCompanyId);

        Set<BigDecimal> allowedConditionIds = conditionGroups.stream()
                .map(ContractSignConditionGroupDTO::getConditionId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new));
        if (allowedConditionIds.isEmpty()) {
            throw new BaseException("شرایط امضا برای قرارداد ثبت نشده است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("resolveDastinehCompanySignatureByNationalCode financingRequestsId=%s buyerCompanyId=%s",
                            financingRequestsId, buyerCompanyId));
        }

        List<CompanySignature> allowed = active.stream()
                .filter(cs -> cs.getConditionId() != null && allowedConditionIds.contains(cs.getConditionId()))
                .collect(Collectors.toList());
        if (allowed.isEmpty()) {
            throw new BaseException(
                    "هیچ امضای فعالی با این کد ملی برای شرایط امضای این قرارداد یافت نشد",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("resolveDastinehCompanySignatureByNationalCode nat=%s financingRequestsId=%s allowedConditions=%s",
                            nat, financingRequestsId, allowedConditionIds));
        }
        if (allowed.size() == 1) {
            return allowed.get(0);
        }

        Set<BigDecimal> signatureIdsAlreadyOnDoc = new HashSet<>();
        if (financingRequestsDocId != null) {
            for (FinancingRequestsDocSign row :
                    financingRequestsDocSignRepository.findByFinancingRequestsSignId(financingRequestsDocId)) {
                if (isEligibleContractSignRow(row) && row.getSignatureId() != null) {
                    signatureIdsAlreadyOnDoc.add(row.getSignatureId());
                }
            }
        }
        List<CompanySignature> tiedToDoc = allowed.stream()
                .filter(cs -> cs.getCompanySignatureId() != null
                        && signatureIdsAlreadyOnDoc.contains(cs.getCompanySignatureId()))
                .collect(Collectors.toList());
        if (!tiedToDoc.isEmpty()) {
            return tiedToDoc.stream()
                    .min(Comparator.comparing(CompanySignature::getCompanySignatureId,
                            Comparator.nullsLast(Comparator.naturalOrder())))
                    .orElseThrow();
        }

        return allowed.stream()
                .min(Comparator.comparing(CompanySignature::getCompanySignatureId,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .orElseThrow(() -> new BaseException(
                        "انتخاب امضا برای این کد ملی نامشخص است",
                        ErrorCode.INVALID_REQUEST.getCode(),
                        fmt("resolveDastinehCompanySignatureByNationalCode ambiguous nat=%s financingRequestsId=%s count=%s",
                                nat, financingRequestsId, allowed.size())));
    }


    private CompanySignature resolveDastinehDiscountCompanySignatureByNationalCode(
            BigDecimal financingRequestsId,
            BigDecimal buyerCompanyId,
            BigDecimal financingRequestsDocId,
            String signatureNationalCode) {
        if (signatureNationalCode == null || signatureNationalCode.isBlank()) {
            throw new BaseException("کد ملی امضاکننده ارسال نشده است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("resolveDastinehCompanySignatureByNationalCode financingRequestsId=%s", financingRequestsId));
        }
        String nat = signatureNationalCode.trim();
        List<CompanySignature> byNationalCode = companySignatureRepository.findByCompanyIdAndNationalCode(
                buyerCompanyId, nat);
        List<CompanySignature> active = byNationalCode.stream()
                .filter(cs -> cs.getStatus() != null && cs.getStatus().compareTo(BigDecimal.ONE) == 0)
                .collect(Collectors.toList());
        if (active.isEmpty()) {
            throw new BaseException(
                    "امضای فعالی برای این کد ملی در شرکت جاری یافت نشد",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("resolveDastinehCompanySignatureByNationalCode buyerCompanyId=%s nat=%s",
                            buyerCompanyId, nat));
        }

        List<ContractSignConditionGroupDTO> conditionGroups =
                financingRequestSignatureStatusService.listContractDiscountSignStatusGroupedByCondition(
                        financingRequestsId, buyerCompanyId);

        Set<BigDecimal> allowedConditionIds = conditionGroups.stream()
                .map(ContractSignConditionGroupDTO::getConditionId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(HashSet::new));
        if (allowedConditionIds.isEmpty()) {
            throw new BaseException("شرایط امضا برای قرارداد ثبت نشده است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("resolveDastinehCompanySignatureByNationalCode financingRequestsId=%s buyerCompanyId=%s",
                            financingRequestsId, buyerCompanyId));
        }

        List<CompanySignature> allowed = active.stream()
                .filter(cs -> cs.getConditionId() != null && allowedConditionIds.contains(cs.getConditionId()))
                .collect(Collectors.toList());
        if (allowed.isEmpty()) {
            throw new BaseException(
                    "هیچ امضای فعالی با این کد ملی برای شرایط امضای این قرارداد یافت نشد",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("resolveDastinehCompanySignatureByNationalCode nat=%s financingRequestsId=%s allowedConditions=%s",
                            nat, financingRequestsId, allowedConditionIds));
        }
        if (allowed.size() == 1) {
            return allowed.get(0);
        }

        Set<BigDecimal> signatureIdsAlreadyOnDoc = new HashSet<>();
        if (financingRequestsDocId != null) {
            for (FinancingRequestsDocSign row :
                    financingRequestsDocSignRepository.findByFinancingRequestsSignId(financingRequestsDocId)) {
                if (isEligibleContractSignRow(row) && row.getSignatureId() != null) {
                    signatureIdsAlreadyOnDoc.add(row.getSignatureId());
                }
            }
        }
        List<CompanySignature> tiedToDoc = allowed.stream()
                .filter(cs -> cs.getCompanySignatureId() != null
                        && signatureIdsAlreadyOnDoc.contains(cs.getCompanySignatureId()))
                .collect(Collectors.toList());
        if (!tiedToDoc.isEmpty()) {
            return tiedToDoc.stream()
                    .min(Comparator.comparing(CompanySignature::getCompanySignatureId,
                            Comparator.nullsLast(Comparator.naturalOrder())))
                    .orElseThrow();
        }

        return allowed.stream()
                .min(Comparator.comparing(CompanySignature::getCompanySignatureId,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .orElseThrow(() -> new BaseException(
                        "انتخاب امضا برای این کد ملی نامشخص است",
                        ErrorCode.INVALID_REQUEST.getCode(),
                        fmt("resolveDastinehCompanySignatureByNationalCode ambiguous nat=%s financingRequestsId=%s count=%s",
                                nat, financingRequestsId, allowed.size())));
    }


    private void assertCompanySignRecordedBeforeOtherSignersForDastineh(
            BigDecimal financingRequestsDocId,
            BigDecimal buyerCompanyId,
            String signerNationalCode) {
        if (financingRequestsDocId == null || buyerCompanyId == null
                || signerNationalCode == null || signerNationalCode.isBlank()) {
            return;
        }
        Company company = companyRepository.findById(buyerCompanyId).orElse(null);
        if (company == null || company.getNationalId() == null || company.getNationalId().isBlank()) {
            return;
        }
        String companyNat = company.getNationalId().trim();
        String currentNat = signerNationalCode.trim();
        if (companyNat.equals(currentNat)) {
            return;
        }
        for (FinancingRequestsDocSign row : financingRequestsDocSignRepository.findByFinancingRequestsSignId(
                financingRequestsDocId)) {
            if (!isEligibleContractSignRow(row)) {
                continue;
            }
            if (row.getSignerNationalCode() != null && companyNat.equals(row.getSignerNationalCode().trim())) {
                return;
            }
            if (row.getSignatureId() != null) {
                Optional<CompanySignature> csOpt = companySignatureRepository.findById(row.getSignatureId());
                if (csOpt.isPresent()) {
                    String csNat = csOpt.get().getNationalCode();
                    if (csNat != null && companyNat.equals(csNat.trim())) {
                        return;
                    }
                }
            }
        }
        throw new BaseException(
                "ابتدا باید امضای شرکت (نماینده با کد ملی مطابق شناسه ملی شرکت) ثبت شود؛ پس از آن امضای سایر اشخاص مجاز است.",
                ErrorCode.INVALID_REQUEST.getCode(),
                fmt("assertCompanySignRecordedBeforeOtherSignersForDastineh docId=%s buyerCompanyId=%s currentNat=%s companyNat=%s",
                        financingRequestsDocId, buyerCompanyId, currentNat, companyNat));
    }

    private void assertFinancingRequestAtBuyerSignPdfStep(BigDecimal financingRequestsId) {
        WorkflowState workflowState = workflowStateRepository.findByFinancingRequestsId(financingRequestsId)
                .orElseThrow(() -> new BaseException("گردش کار درخواست مالی یافت نشد", ErrorCode.INVALID_REQUEST.getCode(),
                        fmt("assertFinancingRequestAtBuyerSignPdfStep financingRequestsId=%s", financingRequestsId)));
        WorkflowStep workflowStep = workflowState.getCurrentStep();
        if (workflowStep == null && workflowState.getCurrentStepId() != null) {
            workflowStep = workflowStepRepository.findById(workflowState.getCurrentStepId()).orElse(null);
        }
        if (workflowStep == null || !("BUYER_SIGN_PDF".equals(workflowStep.getStepCode())
                || "DISCOUNT_SIGN_PDF".equals(workflowStep.getStepCode())
                || "TRANSFER_SIGN_PDF".equals(workflowStep.getStepCode()))) {
            throw new BaseException(
                    "ثبت امضای قرارداد فقط در مرحله امضای قرارداد خریدار مجاز است",
                    ErrorCode.NOT_VALID_WORKFLOW_STEP_FINANCIAL_REQUEST_REQUEST_ERROR.getCode(),
                    fmt("assertFinancingRequestAtBuyerSignPdfStep financingRequestsId=%s stepCode=%s",
                            financingRequestsId, workflowStep != null ? workflowStep.getStepCode() : null));
        }
    }

    private void assertDiscountFinancingRequestAtBuyerSignPdfStep(BigDecimal financingRequestsId) {
        WorkflowState workflowState = workflowStateRepository.findByFinancingRequestsId(financingRequestsId)
                .orElseThrow(() -> new BaseException("گردش کار درخواست مالی یافت نشد", ErrorCode.INVALID_REQUEST.getCode(),
                        fmt("assertFinancingRequestAtBuyerSignPdfStep financingRequestsId=%s", financingRequestsId)));
        WorkflowStep workflowStep = workflowState.getCurrentStep();
        if (workflowStep == null && workflowState.getCurrentStepId() != null) {
            workflowStep = workflowStepRepository.findById(workflowState.getCurrentStepId()).orElse(null);
        }
        if (workflowStep == null || !"DISCOUNT_SIGN_PDF".equals(workflowStep.getStepCode())) {
            throw new BaseException(
                    "ثبت امضای قرارداد فقط در مرحله امضای قرارداد خریدار مجاز است",
                    ErrorCode.NOT_VALID_WORKFLOW_STEP_FINANCIAL_REQUEST_REQUEST_ERROR.getCode(),
                    fmt("assertFinancingRequestAtBuyerSignPdfStep financingRequestsId=%s stepCode=%s",
                            financingRequestsId, workflowStep != null ? workflowStep.getStepCode() : null));
        }
    }


    private List<CompanySignature> listActiveSignersForCondition(BigDecimal buyerCompanyId, BigDecimal conditionId) {
        if (buyerCompanyId == null || conditionId == null) {
            return List.of();
        }
        return companySignatureRepository.findByCompanyIdAndConditionId(buyerCompanyId, conditionId).stream()
                .filter(cs -> cs.getStatus() != null && cs.getStatus().compareTo(BigDecimal.ONE) == 0)
                .collect(Collectors.toList());
    }


    private Set<BigDecimal> mergeSignedSignatureIdsAcrossFinancingRequest(BigDecimal financingRequestsId) {
        List<FinancingRequestsDoc> allDocs =
                financingRequestsDocRepository.findByFinancingRequestsIdOrderByCreateDateDesc(financingRequestsId);
        Set<BigDecimal> merged = new HashSet<>();
        for (FinancingRequestsDoc d : allDocs) {
            if (d.getFinancingRequestsDocId() == null) {
                continue;
            }
            for (FinancingRequestsDocSign row :
                    financingRequestsDocSignRepository.findByFinancingRequestsSignId(d.getFinancingRequestsDocId())) {
                if (row.getSignatureId() != null && isEligibleContractSignRow(row)) {
                    merged.add(row.getSignatureId());
                }
            }
        }
        return merged;
    }


    private Set<String> mergeSignedNationalCodesAcrossFinancingRequest(BigDecimal financingRequestsId) {
        List<FinancingRequestsDoc> allDocs =
                financingRequestsDocRepository.findByFinancingRequestsIdOrderByCreateDateDesc(financingRequestsId);
        Set<String> codes = new HashSet<>();
        List<BigDecimal> signatureIdsForNationalCodeLookup = new ArrayList<>();
        for (FinancingRequestsDoc d : allDocs) {
            if (d.getFinancingRequestsDocId() == null) {
                continue;
            }
            for (FinancingRequestsDocSign row :
                    financingRequestsDocSignRepository.findByFinancingRequestsSignId(d.getFinancingRequestsDocId())) {
                if (!isEligibleContractSignRow(row)) {
                    continue;
                }
                if (row.getSignerNationalCode() != null && !row.getSignerNationalCode().isBlank()) {
                    codes.add(row.getSignerNationalCode().trim());
                } else if (row.getSignatureId() != null) {
                    signatureIdsForNationalCodeLookup.add(row.getSignatureId());
                }
            }
        }
        if (!signatureIdsForNationalCodeLookup.isEmpty()) {
            companySignatureRepository.findAllById(signatureIdsForNationalCodeLookup).forEach(cs -> {
                if (cs.getNationalCode() != null && !cs.getNationalCode().isBlank()) {
                    codes.add(cs.getNationalCode().trim());
                }
            });
        }
        return codes;
    }


    private Set<String> collectEligibleSignerNationalCodesOnDoc(BigDecimal financingRequestsDocId) {
        if (financingRequestsDocId == null) {
            return Set.of();
        }
        Set<String> codes = new HashSet<>();
        List<BigDecimal> signatureIdsForNationalCodeLookup = new ArrayList<>();
        for (FinancingRequestsDocSign row :
                financingRequestsDocSignRepository.findByFinancingRequestsSignId(financingRequestsDocId)) {
            if (!isEligibleContractSignRow(row)) {
                continue;
            }
            if (row.getSignerNationalCode() != null && !row.getSignerNationalCode().isBlank()) {
                codes.add(row.getSignerNationalCode().trim());
            } else if (row.getSignatureId() != null) {
                signatureIdsForNationalCodeLookup.add(row.getSignatureId());
            }
        }
        if (!signatureIdsForNationalCodeLookup.isEmpty()) {
            companySignatureRepository.findAllById(signatureIdsForNationalCodeLookup).forEach(cs -> {
                if (cs.getNationalCode() != null && !cs.getNationalCode().isBlank()) {
                    codes.add(cs.getNationalCode().trim());
                }
            });
        }
        return codes;
    }


    private static boolean isSignerContractUploaded(
            CompanySignature cs,
            Set<String> signedNationalCodes,
            Set<BigDecimal> uploadedSignatureIds) {
        if (cs.getNationalCode() != null && !cs.getNationalCode().isBlank()) {
            return signedNationalCodes.contains(cs.getNationalCode().trim());
        }
        return cs.getCompanySignatureId() != null && uploadedSignatureIds.contains(cs.getCompanySignatureId());
    }

    private boolean isConditionGroupFullySigned(
            BigDecimal buyerCompanyId,
            BigDecimal conditionId,
            Set<BigDecimal> uploadedSignatureIds,
            Set<String> signedNationalCodes) {
        List<CompanySignature> required = listActiveSignersForCondition(buyerCompanyId, conditionId);
        if (required.isEmpty()) {
            return false;
        }
        for (CompanySignature cs : required) {
            if (!isSignerContractUploaded(cs, signedNationalCodes, uploadedSignatureIds)) {
                return false;
            }
        }
        return true;
    }

    /**
     * LEGAL nextStep: true when any one active CONDITION_ID group has all required signers
     * with eligible signed PDF rows (OR across condition groups).
     */
//    private boolean isLegalNextStepByConditionGroups(
//            BigDecimal financingRequestsId,
//            BigDecimal buyerCompanyId) {
//        List<ContractSignConditionGroupDTO> groups =
//                financingRequestSignatureStatusService.listContractSignStatusGroupedByCondition(
//                        financingRequestsId, buyerCompanyId);
//
//        Set<BigDecimal> uploadedIds = mergeSignedSignatureIdsAcrossFinancingRequest(financingRequestsId);
//        Set<String> signedNats = mergeSignedNationalCodesAcrossFinancingRequest(financingRequestsId);
//
//        for (ContractSignConditionGroupDTO g : groups) {
//            if (g.getConditionId() != null
//                    && isConditionGroupFullySigned(buyerCompanyId, g.getConditionId(), uploadedIds, signedNats)) {
//                return true;
//            }
//        }
//        return false;
//    }
    private boolean isLegalNextStepByConditionGroups(
            BigDecimal financingRequestsId,
            BigDecimal buyerCompanyId, BigDecimal creditType) {

//        List<ContractSignConditionGroupDTO> groups =
//                financingRequestSignatureStatusService.listContractSignStatusGroupedByCondition(
//                        financingRequestsId, buyerCompanyId);
        List<ContractSignConditionGroupDTO> groups;

        if (creditType.compareTo(BigDecimal.ONE) == 0 ||
                creditType.compareTo(BigDecimal.valueOf(4)) == 0
        ) {

            groups =
                    financingRequestSignatureStatusService.listContractSignStatusGroupedByCondition(
                            financingRequestsId, buyerCompanyId);
        } else {
            groups = financingRequestSignatureStatusService.listContractDiscountSignStatusGroupedByCondition(
                    financingRequestsId, buyerCompanyId);
        }

        Set<BigDecimal> uploadedIds = mergeSignedSignatureIdsAcrossFinancingRequest(financingRequestsId);
        Set<String> signedNats = mergeSignedNationalCodesAcrossFinancingRequest(financingRequestsId);

        for (ContractSignConditionGroupDTO g : groups) {
            if (g.getConditionId() != null
                    && isConditionGroupFullySigned(buyerCompanyId, g.getConditionId(), uploadedIds, signedNats)) {
                return true;
            }
        }
        return false;
    }


    private BigDecimal resolveFullySignedConditionId(
            List<ContractSignConditionGroupDTO> groups,
            BigDecimal buyerCompanyId,
            Set<BigDecimal> uploadedSignatureIds,
            Set<String> signedNationalCodes,
            BigDecimal preferredConditionId) {
        if (preferredConditionId != null
                && isConditionGroupFullySigned(
                buyerCompanyId, preferredConditionId, uploadedSignatureIds, signedNationalCodes)) {
            return preferredConditionId;
        }
        for (ContractSignConditionGroupDTO g : groups) {
            BigDecimal cid = g.getConditionId();
            if (cid == null) {
                continue;
            }
            if (isConditionGroupFullySigned(buyerCompanyId, cid, uploadedSignatureIds, signedNationalCodes)) {
                return cid;
            }
        }
        return null;
    }

    private boolean hasNonBlankSignFile(FinancingRequestsDocSign row) {
        return row.getSignFile() != null && !row.getSignFile().isBlank();
    }


    private boolean isEligibleContractSignRow(FinancingRequestsDocSign row) {
        if (!hasNonBlankSignFile(row)) {
            return false;
        }
        if (row.getIsEnable() != null && row.getIsEnable().compareTo(BigDecimal.ONE) != 0) {
            return false;
        }
        return true;
    }


    private int countDistinctOtherSignersWithEligibleFileOnDoc(BigDecimal docId, BigDecimal currentSignatureId) {
        if (docId == null || currentSignatureId == null) {
            return 0;
        }
        Set<BigDecimal> otherSignatureIds = new HashSet<>();
        for (FinancingRequestsDocSign r : financingRequestsDocSignRepository.findByFinancingRequestsSignId(docId)) {
            if (!isEligibleContractSignRow(r)) {
                continue;
            }
            if (r.getSignatureId() == null) {
                continue;
            }
            if (r.getSignatureId().compareTo(currentSignatureId) == 0) {
                continue;
            }
            otherSignatureIds.add(r.getSignatureId());
        }
        return otherSignatureIds.size();
    }


    private void assertAllActiveSignersProfileCompleteForCondition(List<CompanySignature> requiredSigners) {
        for (CompanySignature cs : requiredSigners) {
            if (cs.getIscomplete() != 1) {
                throw new BaseException(
                        "تکمیل امضای قرارداد ممکن نیست: اطلاعات هویتی صاحبان امضا (کد ملی "
                                + (cs.getNationalCode() != null ? cs.getNationalCode() : "")
                                + ") ناقص است؛ ابتدا تکمیل ثبت‌نام امضا را انجام دهید.",
                        ErrorCode.INVALID_REQUEST.getCode(),
                        fmt("assertAllActiveSignersProfileCompleteForCondition companySignatureId=%s nationalCode=%s iscomplete=%s",
                                cs.getCompanySignatureId(), cs.getNationalCode(), cs.getIscomplete()));
            }
        }
    }


    private String getStatusDescription(BigDecimal status) {
        if (status == null) {
            return null;
        }

        // Simple mapping - can be replaced with database lookup if status lookup table exists
        int statusValue = status.intValue();
        return switch (statusValue) {

            case 1 -> "ثبت درخواست";
            case 2 -> "در حال بررسی";
            case 3 -> "نهایی شده";
            case 4 -> "درخواست ابطال";
            case 5 -> "رد درخواست";
            case 6 -> "ابطال نهایی";
            case 7 -> "رد درخواست تایید شده";
            case 8 -> "سر رسید شده";
            case 9 -> "تسویه شده";
            default -> "وضعیت نامشخص";
        };
    }


    private String determineContentType(String fileName) {
        if (fileName == null || fileName.isEmpty()) {
            return "application/octet-stream";
        }

        String lowerFileName = fileName.toLowerCase();
        if (lowerFileName.endsWith(".pdf")) {
            return "application/pdf";
        } else if (lowerFileName.endsWith(".jpg") || lowerFileName.endsWith(".jpeg")) {
            return "image/jpeg";
        } else if (lowerFileName.endsWith(".png")) {
            return "image/png";
        } else if (lowerFileName.endsWith(".gif")) {
            return "image/gif";
        } else if (lowerFileName.endsWith(".doc") || lowerFileName.endsWith(".docx")) {
            return "application/msword";
        } else if (lowerFileName.endsWith(".xls") || lowerFileName.endsWith(".xlsx")) {
            return "application/vnd.ms-excel";
        } else {
            return "application/octet-stream";
        }
    }

    public static String getFormattedTimestamp() {

        ZonedDateTime utcTime = ZonedDateTime.now(ZoneId.of("UTC"));
        ZonedDateTime gmtPlus330Time = utcTime.withZoneSameInstant(ZoneId.of("-00:01"));
        String datePart = utcTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String timePart = gmtPlus330Time.format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        return datePart + "T" + timePart + ".100Z";
    }

    public static String getFormattedDate() {

        ZonedDateTime utcTime = ZonedDateTime.now(ZoneId.of("UTC"));

        String datePart = utcTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        return datePart;
    }


//    public PageResponse<CompanySearchResultDTO> searchCredit(CreditSearchRequestDTO creditSearchRequestDTO, Pageable pageable) {
//
//
//        Page<Company> page = creditRequestRepository.searchCredit(
//                creditSearchRequestDTO.getStatus(),
//                creditSearchRequestDTO.getNationalId(),
//                creditSearchRequestDTO.getCompanyName(),
//                creditSearchRequestDTO.getStartDate(),
//                creditSearchRequestDTO.getEndDate(),
//                pageable);
//
//        List<CompanySearchResultDTO> content = page.getContent().stream()
//                .map(c -> CompanySearchResultDTO.builder()
//                        .companyId(c.getCompanyId())
//                        .name(c.getName())
//                        .customeName(c.getCustomeName())
//                        .nationalId(c.getNationalId())
//                        .build())
//                .collect(Collectors.toList());
//
//        return PageResponse.<CompanySearchResultDTO>builder()
//                .content(content)
//                .pageNumber(page.getNumber())
//                .pageSize(page.getSize())
//                .totalElements(page.getTotalElements())
//                .totalPages(page.getTotalPages())
//                .first(page.isFirst())
//                .last(page.isLast())
//                .build();
//    }
}

