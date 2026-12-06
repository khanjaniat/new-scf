package caspco.ir.scf.controller;

import caspco.ir.scf.dto.*;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.service.FinancingRequestSignatureStatusService;
import caspco.ir.scf.service.InvoiceService;
import caspco.ir.scf.util.SecurityContextUtil;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import static caspco.ir.scf.exception.ErrorCode.INVALID_COMPANY_TOKEN;
import static caspco.ir.scf.exception.ErrorCode.INVALID_TOKEN;

@RestController
@RequestMapping("/api/user/v1/invoice")
@Slf4j
@CrossOrigin("*")
public class InvoiceUserController {
    private static final BigDecimal STATUS_REVIEW = BigDecimal.ONE;
    private static final BigDecimal STATUS_IN_PROGRESS = BigDecimal.valueOf(2);

    private final InvoiceService invoiceService;
    private final FinancingRequestSignatureStatusService financingRequestSignatureStatusService;
    private final SecurityContextUtil securityContextUtil;

    public InvoiceUserController(
            InvoiceService invoiceService,
            FinancingRequestSignatureStatusService financingRequestSignatureStatusService,
            SecurityContextUtil securityContextUtil) {
        this.invoiceService = invoiceService;
        this.financingRequestSignatureStatusService = financingRequestSignatureStatusService;
        this.securityContextUtil = securityContextUtil;
    }


    @GetMapping("/financingRequest/{financingRequestsId}")
    @PreAuthorize("hasAnyRole('USER','ADMIN','BRANCH','BRANCHM','BRANCHH')")
    @Operation(summary = "دریافت جزئیات فاکتورهای یک درخواست مالی")
    public ResponseEntity<BaseResponse<List<InvoiceDTO>>> getInvoicesByFinancingRequest(
            @PathVariable BigDecimal financingRequestsId,
            HttpServletRequest request) {
        try {
            String role = securityContextUtil.getCurrentUserRole(request);

            if (isPrivilegedContractDocRole(role)) {
                if (!securityContextUtil.hasValidStaffContext(request)) {
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                            .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
                }

                String username = securityContextUtil.getCurrentUsername(request);
                Long branchId = securityContextUtil.getCurrentBranchId(request);
                log.info("Getting invoices for financing request ID: {} (all companies) - username: {}, role: {}, branchId: {}",
                        financingRequestsId, username, role, branchId);

                List<InvoiceDTO> invoices = invoiceService.getInvoicesByFinancingRequestId(financingRequestsId);
                return ResponseEntity.ok(BaseResponse.success("فاکتورها با موفقیت دریافت شدند", invoices));
            }

            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            log.info("Getting invoices for financing request ID: {}, userId: {}, companyId: {}",
                    financingRequestsId, userId, companyId);

            List<InvoiceDTO> invoices = invoiceService.getInvoicesByFinancingRequestIdAndCompanyId(
                    financingRequestsId, BigDecimal.valueOf(companyId));

            return ResponseEntity.ok(BaseResponse.success("فاکتورها با موفقیت دریافت شدند", invoices));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting invoices for financing request ID: {}", financingRequestsId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت جزئیات فاکتورهای یک درخواست مالی"));
        }
    }


    @GetMapping("/financingRequestByPage/{financingRequestsId}")
    @PreAuthorize("hasAnyRole('USER','ADMIN','BRANCH','BRANCHM','BRANCHH')")
    @Operation(summary = "دریافت جزئیات فاکتورهای یک درخواست مالی")
    public ResponseEntity<BaseResponse<PageResponse<InvoiceDTO>>> getInvoicesByFinancingRequestByPage(
            @PathVariable BigDecimal financingRequestsId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpServletRequest request) {
        try {
            if (page < 0) {
                page = 0;
            }
            if (size < 1) {
                size = 10;
            }
            if (size > 100) {
                size = 100; // Max page size limit
            }

            Sort sort = Sort.by(Sort.Direction.fromString("DESC".toUpperCase()), "invoicesId");
            Pageable pageable = PageRequest.of(page, size, sort);

            String role = securityContextUtil.getCurrentUserRole(request);

            if (isPrivilegedContractDocRole(role)) {
                if (!securityContextUtil.hasValidStaffContext(request)) {
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                            .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
                }

                String username = securityContextUtil.getCurrentUsername(request);
                Long branchId = securityContextUtil.getCurrentBranchId(request);
                log.info("Getting paginated invoices for financing request ID: {} (all companies) - username: {}, role: {}, branchId: {}, page: {}, size: {}",
                        financingRequestsId, username, role, branchId, page, size);

                PageResponse<InvoiceDTO> invoices =
                        invoiceService.getInvoicesByFinancingRequestIdByPage(financingRequestsId, pageable);
                return ResponseEntity.ok(BaseResponse.success("فاکتورها با موفقیت دریافت شدند", invoices));
            }

            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            log.info("Getting invoices for financing request ID: {}, userId: {}, companyId: {}, page: {}, size: {}",
                    financingRequestsId, userId, companyId, page, size);

            PageResponse<InvoiceDTO> invoices = invoiceService.getInvoicesByFinancingRequestIdAndCompanyIdByPage(
                    financingRequestsId, BigDecimal.valueOf(companyId), pageable);

            return ResponseEntity.ok(BaseResponse.success("فاکتورها با موفقیت دریافت شدند", invoices));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting invoices for financing request ID: {}", financingRequestsId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت جزئیات فاکتورهای یک درخواست مالی"));
        }
    }


    @GetMapping("/document/{invoicesId}")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "دریافت سند فاکتور ")
    public ResponseEntity<BaseResponse<InvoiceDocumentDTO>> getInvoiceDocument(
            @PathVariable BigDecimal invoicesId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            log.info("Getting invoice document for invoice ID: {}, userId: {}, companyId: {}",
                    invoicesId, userId, companyId);

            InvoiceDocumentDTO document = invoiceService.getInvoiceDocumentByCompanyId(
                    invoicesId, BigDecimal.valueOf(companyId));

            return ResponseEntity.ok(BaseResponse.success("سند فاکتور با موفقیت دریافت شد", document));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting invoice document for invoice ID: {}", invoicesId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت سند فاکتور"));
        }
    }


    @GetMapping(value = {"/buyer/financialRequests", "/buyer/financialRequest"})
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "دریافت درخواست‌های مالی شرکت به عنوان خریدار (صفحه‌بندی شده)")
    public ResponseEntity<BaseResponse<PageResponse<FinancingRequestDTO>>> getBuyerFinancialRequests(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            // Validate page and size
            if (page < 0) {
                page = 0;
            }
            if (size < 1) {
                size = 10;
            }
            if (size > 100) {
                size = 100; // Max page size limit
            }

            // Create Pageable with sorting
            Sort sort = Sort.by(Sort.Direction.fromString(sortDir.toUpperCase()),
                    sortBy != null && !sortBy.isEmpty() ? sortBy : "createdDate");
            Pageable pageable = PageRequest.of(page, size, sort);

            log.info("Getting paginated financial requests for buyer company ID: {}, userId: {}, page: {}, size: {}",
                    companyId, userId, page, size);

            PageResponse<FinancingRequestDTO> financialRequests =
                    invoiceService.getFinancialRequestsByBuyerCompanyId(BigDecimal.valueOf(companyId), pageable, userRole, BigDecimal.ONE);

            financialRequests.getContent().forEach(this::applyAllowedActionsForReviewStatusesOnly);

            return ResponseEntity.ok(BaseResponse.success("درخواست‌های مالی خریدار با موفقیت دریافت شدند", financialRequests));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting buyer financial requests for company", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت درخواست‌های مالی شرکت به عنوان خریدار"));
        }
    }


    @GetMapping(value = {"/buyer/financialGamRequests"})
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "دریافت درخواست‌های مالی شرکت به عنوان خریدار (صفحه‌بندی شده)")
    public ResponseEntity<BaseResponse<PageResponse<FinancingRequestDTO>>> getBuyerfinancialGamRequests(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            // Validate page and size
            if (page < 0) {
                page = 0;
            }
            if (size < 1) {
                size = 10;
            }
            if (size > 100) {
                size = 100; // Max page size limit
            }

            // Create Pageable with sorting
            Sort sort = Sort.by(Sort.Direction.fromString(sortDir.toUpperCase()),
                    sortBy != null && !sortBy.isEmpty() ? sortBy : "createdDate");
            Pageable pageable = PageRequest.of(page, size, sort);

            log.info("Getting paginated financial requests for buyer company ID: {}, userId: {}, page: {}, size: {}",
                    companyId, userId, page, size);

            PageResponse<FinancingRequestDTO> financialRequests =
                    invoiceService.getFinancialRequestsByBuyerCompanyId(BigDecimal.valueOf(companyId), pageable, userRole, BigDecimal.valueOf(2));

            financialRequests.getContent().forEach(this::applyAllowedActionsForReviewStatusesOnly);

            return ResponseEntity.ok(BaseResponse.success("درخواست‌های مالی خریدار با موفقیت دریافت شدند", financialRequests));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting buyer financial requests for company", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت درخواست‌های مالی شرکت به عنوان خریدار"));
        }
    }


    @GetMapping("/seller/financialRequests")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "دریافت درخواست‌های برات  شرکت به عنوان فروشنده (صفحه‌بندی شده)")
    public ResponseEntity<BaseResponse<PageResponse<FinancingRequestDTO>>> getSellerFinancialRequests(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            // Validate page and size
            if (page < 0) {
                page = 0;
            }
            if (size < 1) {
                size = 10;
            }
            if (size > 100) {
                size = 100; // Max page size limit
            }

            // Create Pageable with sorting
            Sort sort = Sort.by(Sort.Direction.fromString(sortDir.toUpperCase()),
                    sortBy != null && !sortBy.isEmpty() ? sortBy : "createdDate");
            Pageable pageable = PageRequest.of(page, size, sort);

            log.info("Getting paginated financial requests for seller company ID: {}, userId: {}, page: {}, size: {}",
                    companyId, userId, page, size);

            PageResponse<FinancingRequestDTO> financialRequests =
                    invoiceService.getFinancialRequestsBySellerCompanyId(BigDecimal.valueOf(companyId), pageable, userRole, BigDecimal.ONE);

            financialRequests.getContent().forEach(this::applyAllowedActionsForReviewStatusesOnly);

            return ResponseEntity.ok(BaseResponse.success("درخواست‌های مالی فروشنده با موفقیت دریافت شدند", financialRequests));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting seller financial requests for company", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت درخواست‌های مالی شرکت به عنوان فروشنده"));
        }
    }


    @GetMapping("/seller/financialGamRequests")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "دریافت درخواست‌های گام شرکت به عنوان فروشنده (صفحه‌بندی شده)")
    public ResponseEntity<BaseResponse<PageResponse<FinancingRequestDTO>>> getSellerfinancialGamRequests(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            // Validate page and size
            if (page < 0) {
                page = 0;
            }
            if (size < 1) {
                size = 10;
            }
            if (size > 100) {
                size = 100; // Max page size limit
            }

            // Create Pageable with sorting
            Sort sort = Sort.by(Sort.Direction.fromString(sortDir.toUpperCase()),
                    sortBy != null && !sortBy.isEmpty() ? sortBy : "createdDate");
            Pageable pageable = PageRequest.of(page, size, sort);

            log.info("Getting paginated financial requests for seller company ID: {}, userId: {}, page: {}, size: {}",
                    companyId, userId, page, size);

            PageResponse<FinancingRequestDTO> financialRequests =
                    invoiceService.getFinancialRequestsBySellerCompanyId(BigDecimal.valueOf(companyId), pageable, userRole,
                            BigDecimal.valueOf(2));
            financialRequests.getContent().forEach(this::applyAllowedActionsForReviewStatusesOnly);

            return ResponseEntity.ok(BaseResponse.success("درخواست‌های مالی فروشنده با موفقیت دریافت شدند", financialRequests));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting seller financial requests for company", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت درخواست‌های مالی شرکت به عنوان فروشنده"));
        }
    }

    private static boolean isPrivilegedContractDocRole(String role) {
        if (role == null || role.isBlank()) {
            return false;
        }
        String r = role.trim().toUpperCase(Locale.ROOT).replace("ROLE_", "");
        if ("BRANCH".equals(r) || "BRANCHM".equals(r) || "BRANCHH".equals(r) || "ADMIN".equals(r)) {
            return true;
        }
        // JWT may carry numeric role id instead of name
        return "2".equals(r) || "1".equals(r);
    }

    private void applyAllowedActionsForReviewStatusesOnly(FinancingRequestDTO request) {
        BigDecimal status = request.getStatus();
        boolean isReviewStatus = status != null &&
                (STATUS_REVIEW.compareTo(status) == 0 || STATUS_IN_PROGRESS.compareTo(status) == 0);
        if (!isReviewStatus) {
            request.setAllowedActions(null);
        }
    }


    @GetMapping("/financingRequest/{financingRequestsId}/contractDoc")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN','USER')")
    @Operation(summary = "دریافت قرارداد درخواست مالی جهت امضا")
    public ResponseEntity<BaseResponse<InvoiceDocumentDTO>> getFinancingRequestContractDoc(
            @PathVariable BigDecimal financingRequestsId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);

            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            if (companyId == null && !isPrivilegedContractDocRole(userRole)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            BigDecimal companyForBuyerCheck;
            if (isPrivilegedContractDocRole(userRole)) {
                companyForBuyerCheck = null;
            } else {
                if (companyId == null) {
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
                }
                companyForBuyerCheck = BigDecimal.valueOf(companyId);
            }

            InvoiceDocumentDTO contractDoc = invoiceService.getFinancingRequestDocForBuyerSignStep(
                    financingRequestsId, companyForBuyerCheck);
            return ResponseEntity.ok(BaseResponse.success("قرارداد درخواست مالی با موفقیت دریافت شد", contractDoc));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting financing request contract doc for financingRequestsId: {}", financingRequestsId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get financing request contract document: " + e.getMessage()));
        }
    }

    @GetMapping("/financingRequest/{financingRequestsId}/contractSignStatus")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN','USER')")
    @Operation(summary = "فهرست گروه‌های امضا بر اساس شرایط امضا و وضعیت ثبت امضای قرارداد")
    public ResponseEntity<BaseResponse<List<ContractSignConditionGroupDTO>>> getFinancingRequestContractSignStatus(
            @PathVariable BigDecimal financingRequestsId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            final BigDecimal buyerCompanyId;
            if (isPrivilegedContractDocRole(userRole)) {
                buyerCompanyId = invoiceService.resolveBuyerCompanyIdForFinancingRequest(financingRequestsId);
            } else {
                if (companyId == null) {
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
                }
                buyerCompanyId = BigDecimal.valueOf(companyId);
            }

            List<ContractSignConditionGroupDTO> groups =
                    financingRequestSignatureStatusService.listContractSignStatusGroupedByCondition(
                            financingRequestsId,
                            buyerCompanyId);

            return ResponseEntity.ok(BaseResponse.success("فهرست گروه‌های امضا و وضعیت امضای قرارداد با موفقیت دریافت شد", groups));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting contract sign status for financingRequestsId: {}", financingRequestsId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت وضعیت امضای قرارداد: " + e.getMessage()));
        }
    }

    @GetMapping("/financingRequest/{financingRequestsId}/contractGroupSignStatus")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN','USER')")
    @Operation(summary = "فهرست افراد واجد شرایط امضای قرارداد")
    public ResponseEntity<BaseResponse<List<ContractSignConditionGroupDTO>>> getContractGroupSignStatus(
            @PathVariable BigDecimal financingRequestsId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            final BigDecimal buyerCompanyId;
            if (isPrivilegedContractDocRole(userRole)) {
                buyerCompanyId = invoiceService.resolveBuyerCompanyIdForFinancingRequest(financingRequestsId);
            } else {
                if (companyId == null) {
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
                }
                buyerCompanyId = BigDecimal.valueOf(companyId);
            }

            List<ContractSignConditionGroupDTO> groups =
                    financingRequestSignatureStatusService.listContractSignStatusGroup(
                            financingRequestsId,
                            buyerCompanyId);

            return ResponseEntity.ok(BaseResponse.success("فهرست صاحبین امضا و وضعیت امضای قرارداد با موفقیت دریافت شد", groups));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting contract sign status for financingRequestsId: {}", financingRequestsId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت وضعیت امضای قرارداد: " + e.getMessage()));
        }
    }

    @PostMapping("/financingRequest/contractSign")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "ثبت امضای قرارداد")
    public ResponseEntity<BaseResponse<FinancingRequestDocSignUploadResultDTO>> uploadFinancingRequestContractSign(
            @Valid @RequestBody FinancingRequestContractSignRequest body,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            final BigDecimal buyerCompanyId;
            if (isPrivilegedContractDocRole(userRole)) {
                buyerCompanyId = invoiceService.resolveBuyerCompanyIdForFinancingRequest(body.getFinancingRequestsId());
            } else {
                if (companyId == null) {
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
                }
                buyerCompanyId = BigDecimal.valueOf(companyId);
            }

            FinancingRequestDocSignUploadResultDTO result = invoiceService.uploadFinancingRequestContractUserSign(
                    body.getFinancingRequestsId(),
                    buyerCompanyId,
                    body.getSignatureId(),
                    body.getPdfSignBase64Doc(),
                    body.isSignComplete());

            return ResponseEntity.ok(BaseResponse.success("فایل امضا با موفقیت ثبت شد", result));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error uploading contract sign for financingRequestsId: {}", body.getFinancingRequestsId(), e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ثبت امضای قرارداد"));
        }
    }


    @PostMapping("/financingRequest/contractSignWithDastinehStepOne")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "مرحله اول امضای قرارداد با دستینه")
    public ResponseEntity<BaseResponse<?>>
    contractSignWithDastinehStepOne(
            @Valid @RequestBody ContractSignWithDastinehStepOneDto contractSignWithDastinehStepOneDto,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }


            BigDecimal buyerCompanyId = BigDecimal.valueOf(companyId);


            ContractSignWithDastinehStepOneResponseDto contractSignWithDastinehStepOneResponseDto =
                    invoiceService.financingRequestContractUserSignByDastinehStepOne(
                            contractSignWithDastinehStepOneDto,
                            buyerCompanyId);

            return ResponseEntity.ok(BaseResponse.success("بررسی اعتبار گواهی با موفقیت انجام شد ، لطفا قرارداد را امضا نمایید",
                    contractSignWithDastinehStepOneResponseDto));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error uploading contract sign for financingRequestsId: {}",
                    contractSignWithDastinehStepOneDto.getFinancingRequestsId(), e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ثبت امضای قرارداد در مرحله اول  با دستینه"));
        }
    }

    @PostMapping("/financingRequest/contractSignWithDastinehStepTwo")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "مرحله دوم امضای قرارداد با دستینه")
    public ResponseEntity<BaseResponse<?>>
    contractSignWithDastinehStepTow(
            @Valid @RequestBody ContractSignWithDastinehStepTowDto contractSignWithDastinehSteptowDto,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }


            BigDecimal buyerCompanyId = BigDecimal.valueOf(companyId);


            ContractSignWithDastinehStepOneResponseDto resposeDto =
                    invoiceService.contractSignByDastinehStepTow(
                            contractSignWithDastinehSteptowDto,
                            buyerCompanyId);

            return ResponseEntity.ok(BaseResponse.success("امضای قرارداد با موفقیت انجام شد",
                    resposeDto));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error uploading contract sign for financingRequestsId: {}",
                    contractSignWithDastinehSteptowDto.getFinancingRequestsId(), e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ثبت امضای قرارداد در مرحله اول  با دستینه"));
        }
    }

    @PostMapping("/financingRequest/contractSignWithDigiSign")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "امضای قرارداد با امضای پارسیان")
    public ResponseEntity<BaseResponse<?>>
    contractSignWithDigiSign(@Valid @RequestBody ContractSignWithDigiSign contractSignWithDigiSign,
                             HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }


            BigDecimal buyerCompanyId = BigDecimal.valueOf(companyId);


            ContractSignWithDastinehStepOneResponseDto resposeDto =
                    invoiceService.contractSignByDigiSign(
                            contractSignWithDigiSign,
                            buyerCompanyId);

            return ResponseEntity.ok(BaseResponse.success("امضای قرارداد با موفقیت انجام شد",
                    resposeDto));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error uploading contract sign for financingRequestsId: {}",
                    null, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ثبت امضای قرارداد در مرحله اول  با دستینه"));
        }
    }


    @PostMapping("/financingRequest/{financingRequestsId}/getFinalSigncontractDoc")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "دریافت قرارداد امضا شده نهایی")
    public ResponseEntity<BaseResponse<InvoiceDocumentDTO>> getFinancingRequestContractSign(
            @PathVariable BigDecimal financingRequestsId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            InvoiceDocumentDTO result = invoiceService.getFinancingRequestFinalSignedContractDoc(
                    financingRequestsId,
                    BigDecimal.valueOf(companyId));

            return ResponseEntity.ok(BaseResponse.success("فایل قرارداد نهایی با موفقیت دریافت شد", result));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting final signed contract doc for financingRequestsId: {}", financingRequestsId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت قرارداد نهایی امضاشده"));
        }
    }
}
