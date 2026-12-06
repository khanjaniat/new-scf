package caspco.ir.scf.controller;

import caspco.ir.scf.dto.*;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;
import caspco.ir.scf.service.InvoiceService;
import caspco.ir.scf.util.Role;
import caspco.ir.scf.util.SecurityContextUtil;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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

import static caspco.ir.scf.exception.ErrorCode.*;

@RestController
@RequestMapping("/api/branch/v1/invoice")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin("*")
public class InvoiceBranchController {

    private final InvoiceService invoiceService;
    private final SecurityContextUtil securityContextUtil;

    @GetMapping("/systemSummary")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت خلاصه وضعیت سیستم برای درخواست‌های مالی (ادمین: همه، شعبه: فقط شعبه خود)")
    public ResponseEntity<BaseResponse<InvoiceSystemSummaryDTO>> getSystemSummary(HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);
            Long branchId = securityContextUtil.getCurrentBranchId(request);

            if (!securityContextUtil.hasValidStaffContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            log.info("Getting invoice system summary - userId: {}, role: {}, branchId: {}", userId, userRole, branchId);
            InvoiceSystemSummaryDTO summary = invoiceService.getInvoiceSystemSummary(userRole, branchId);

            return ResponseEntity.ok(BaseResponse.success("خلاصه وضعیت با موفقیت دریافت شد", summary));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting invoice system summary", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get system summary: " + e.getMessage()));
        }
    }


    @GetMapping("/financialRequests")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت تمام درخواست‌های مالی (تمام شرکت‌ها) - دسترسی شعب")
    public ResponseEntity<BaseResponse<PageResponse<FinancingRequestDTO>>> getReviweFinancialRequests(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);
            Long branchId = securityContextUtil.getCurrentBranchId(request);

            if (!securityContextUtil.hasValidStaffContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            // Validate page and size
            if (page < 0) {
                page = 0;
            }
            if (size != 10) {
                size = 10;
            }


            // Create Pageable with sorting
            Sort sort = Sort.by(Sort.Direction.fromString(sortDir.toUpperCase()),
                    sortBy != null && !sortBy.isEmpty() ? sortBy : "createdDate");
            Pageable pageable = PageRequest.of(page, size, sort);

            log.info("Getting all financial requests (all companies) - userId: {}, role: {}, page: {}, size: {}",
                    userId, userRole, page, size);

            PageResponse<FinancingRequestDTO> financialRequests =
                    invoiceService.getReviweFinancialRequests(pageable, userRole, branchId, BigDecimal.ONE);

            return ResponseEntity.ok(BaseResponse.success("درخواست‌های مالی در حال بررسی با موفقیت دریافت شدند", financialRequests));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting all financial requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get financial requests: " + e.getMessage()));
        }
    }


    @GetMapping("/financialGamRequests")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت تمام درخواست‌های مالی اوراق گام (تمام شرکت‌ها) - دسترسی شعب")
    public ResponseEntity<BaseResponse<PageResponse<FinancingRequestDTO>>> getGamReviweFinancialRequests(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);
            Long branchId = securityContextUtil.getCurrentBranchId(request);

            if (!securityContextUtil.hasValidStaffContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            // Validate page and size
            if (page < 0) {
                page = 0;
            }
            if (size != 10) {
                size = 10;
            }


            // Create Pageable with sorting
            Sort sort = Sort.by(Sort.Direction.fromString(sortDir.toUpperCase()),
                    sortBy != null && !sortBy.isEmpty() ? sortBy : "createdDate");
            Pageable pageable = PageRequest.of(page, size, sort);

            log.info("Getting all financial requests (all companies) - userId: {}, role: {}, page: {}, size: {}",
                    userId, userRole, page, size);

            PageResponse<FinancingRequestDTO> financialRequests =
                    invoiceService.getReviweFinancialRequests(pageable, userRole, branchId, BigDecimal.valueOf(2));

            return ResponseEntity.ok(BaseResponse.success("درخواست‌های مالی در حال بررسی با موفقیت دریافت شدند", financialRequests));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting all financial requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get financial requests: " + e.getMessage()));
        }
    }


    @PostMapping("/confirmGamRequest")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "تایید درخواست‌ اوراق گام - دسترسی شعب")
    public ResponseEntity<BaseResponse<FinancingRequestDTO>> confirmGamRequest(
            @RequestBody ConfirmGamDTO confirmGamDTO,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);
            Long branchId = securityContextUtil.getCurrentBranchId(request);

            if (!securityContextUtil.hasValidStaffContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }


            FinancingRequestDTO financingRequest = invoiceService.confirmGamRequest(confirmGamDTO, userRole, branchId);

            return ResponseEntity.ok(BaseResponse.success("درخواست اوراق گام با موفقیت ثبت شد", financingRequest));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting all financial requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get financial requests: " + e.getMessage()));
        }
    }


    @GetMapping("/financialRequests/{financingRequestId}/history")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت تاریخچه تنزیل/انتقال/تخصیص برای درخواست مالی نهایی شده")
    public ResponseEntity<BaseResponse<FinancialRequestSettlementHistoryDTO>> getFinancialRequestHistory(
            @PathVariable BigDecimal financingRequestId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);
            Long branchId = securityContextUtil.getCurrentBranchId(request);

            if (!securityContextUtil.hasValidStaffContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            FinancialRequestSettlementHistoryDTO history =
                    invoiceService.getFinancialRequestSettlementHistory(financingRequestId, userRole, branchId);

            return ResponseEntity.ok(BaseResponse.success("تاریخچه درخواست مالی با موفقیت دریافت شد", history));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting financial request history for id: {}", financingRequestId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get financial request history: " + e.getMessage()));
        }
    }

    @GetMapping("/financialRequests/{financingRequestId}/allocationIban")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت لیست ذینفعان بدون بانک")
    public ResponseEntity<BaseResponse<List<FinancialRequestAllocationIbanDTO>>> getAllocationIban(
            @PathVariable BigDecimal financingRequestId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);
            Long branchId = securityContextUtil.getCurrentBranchId(request);

            if (!securityContextUtil.hasValidStaffContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            List<FinancialRequestAllocationIbanDTO> rows =
                    invoiceService.getAllocationIbanByFinancialRequestId(financingRequestId, userRole, branchId);
            return ResponseEntity.ok(BaseResponse.success("لیست تخصیص‌ها با موفقیت دریافت شد", rows));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting allocation IBAN list for financingRequestId: {}", financingRequestId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get allocation IBAN list: " + e.getMessage()));
        }
    }

    @GetMapping("/financialRequests/{financingRequestId}/allocationIban/all")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت لیست همه ذینفعان")
    public ResponseEntity<BaseResponse<List<FinancialRequestAllocationIbanDTO>>> getAllocationIbanAll(
            @PathVariable BigDecimal financingRequestId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);
            Long branchId = securityContextUtil.getCurrentBranchId(request);

            if (!securityContextUtil.hasValidStaffContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            List<FinancialRequestAllocationIbanDTO> rows =
                    invoiceService.getAllocationIbanByFinancialRequestIdAll(financingRequestId, userRole, branchId);
            return ResponseEntity.ok(BaseResponse.success("لیست تخصیص‌ها (همه شرکت‌ها) با موفقیت دریافت شد", rows));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting all allocation IBAN list for financingRequestId: {}", financingRequestId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get all allocation IBAN list: " + e.getMessage()));
        }
    }

    @GetMapping("/financialRequests/{financingRequestId}/transfers/all")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت لیست انتقال‌های درخواست مالی از جدول FINANCING_TRANSFERS")
    public ResponseEntity<BaseResponse<List<FinancingTransferDTO>>> getTransfers(
            @PathVariable BigDecimal financingRequestId,
            HttpServletRequest request) {
        try {
            String userRole = securityContextUtil.getCurrentUserRole(request);
            Long branchId = securityContextUtil.getCurrentBranchId(request);

            if (!securityContextUtil.hasValidStaffContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            List<FinancingTransferDTO> rows =
                    invoiceService.getTransfersByFinancingRequestId(financingRequestId, userRole, branchId);
            return ResponseEntity.ok(BaseResponse.success("لیست انتقال‌ها با موفقیت دریافت شد", rows));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting transfers for financingRequestId: {}", financingRequestId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت لیست انتقال‌ها: " + e.getMessage()));
        }
    }

    @GetMapping("/financialRequests/{financingRequestId}/discounts/all")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت لیست تنزیل‌های درخواست مالی از جدول FINANCING_DISCOUNTS")
    public ResponseEntity<BaseResponse<List<FinancingDiscountDTO>>> getDiscounts(
            @PathVariable BigDecimal financingRequestId,
            HttpServletRequest request) {
        try {
            String userRole = securityContextUtil.getCurrentUserRole(request);
            Long branchId = securityContextUtil.getCurrentBranchId(request);

            if (!securityContextUtil.hasValidStaffContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            List<FinancingDiscountDTO> rows =
                    invoiceService.getDiscountsByFinancingRequestId(financingRequestId, userRole, branchId);
            return ResponseEntity.ok(BaseResponse.success("لیست تنزیل‌ها با موفقیت دریافت شد", rows));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting discounts for financingRequestId: {}", financingRequestId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت لیست تنزیل‌ها: " + e.getMessage()));
        }
    }

    @GetMapping("/financialRequests/{financingRequestId}/accountWithdrawalPermit")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN','USER')")
    @Operation(summary = "دریافت مجوز برداشت از حساب برای درخواست مالی")
    public ResponseEntity<BaseResponse<AccountWithdrawalPermitDocDTO>> getAccountWithdrawalPermit(
            @PathVariable BigDecimal financingRequestId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);
            Long branchId = securityContextUtil.getCurrentBranchId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);

            if ("USER".equals(userRole)) {
                if (userId == null) {
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                            .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
                }
                if (companyId == null) {
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                            .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
                }
            } else if (!securityContextUtil.hasValidStaffContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            log.info("Getting account withdrawal permit - financingRequestId: {}, userId: {}, role: {}, companyId: {}",
                    financingRequestId, userId, userRole, companyId);

            AccountWithdrawalPermitDocDTO document = invoiceService.getAccountWithdrawalPermitDoc(
                    financingRequestId,
                    userRole,
                    branchId,
                    companyId != null ? BigDecimal.valueOf(companyId) : null);

            return ResponseEntity.ok(BaseResponse.success("مجوز برداشت از حساب با موفقیت دریافت شد", document));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting account withdrawal permit for financingRequestId: {}", financingRequestId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error(WITHDRAWAL_AUTHORIZATION_FETCH_FAILED.getMessage() + e.getMessage(),WITHDRAWAL_AUTHORIZATION_FETCH_FAILED.getCode()));
        }
    }

    @GetMapping("/successFinancialRequests")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت تمام درخواست‌های مالی موفق (تمام شرکت‌ها) - دسترسی شعب")
    public ResponseEntity<BaseResponse<PageResponse<FinancingRequestDTO>>> getSuccessFinancialRequests(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (!securityContextUtil.hasValidStaffContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            // Validate page and size
            if (page < 0) {
                page = 0;
            }
            if (size != 10) {
                size = 10;
            }


            // Create Pageable with sorting
            Sort sort = Sort.by(Sort.Direction.fromString(sortDir.toUpperCase()),
                    sortBy != null && !sortBy.isEmpty() ? sortBy : "createdDate");
            Pageable pageable = PageRequest.of(page, size, sort);

            log.info("Getting all financial requests (all companies) - userId: {}, role: {}, page: {}, size: {}",
                    userId, userRole, page, size);

            PageResponse<FinancingRequestDTO> financialRequests =
                    invoiceService.getSuccessFinancialRequests(pageable);

            return ResponseEntity.ok(BaseResponse.success("درخواست‌های مالی موفق با موفقیت دریافت شدند", financialRequests));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting all financial requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get financial requests: " + e.getMessage()));
        }
    }


    @GetMapping("/failFinancialRequests")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت تمام درخواست‌های مالی ناموفق (تمام شرکت‌ها) - دسترسی شعب")
    public ResponseEntity<BaseResponse<PageResponse<FinancingRequestDTO>>> getFailFinancialRequests(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (!securityContextUtil.hasValidStaffContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            // Validate page and size
            if (page < 0) {
                page = 0;
            }
            if (size != 10) {
                size = 10;
            }


            // Create Pageable with sorting
            Sort sort = Sort.by(Sort.Direction.fromString(sortDir.toUpperCase()),
                    sortBy != null && !sortBy.isEmpty() ? sortBy : "createdDate");
            Pageable pageable = PageRequest.of(page, size, sort);

            log.info("Getting all financial requests (all companies) - userId: {}, role: {}, page: {}, size: {}",
                    userId, userRole, page, size);

            PageResponse<FinancingRequestDTO> financialRequests =
                    invoiceService.getFailFinancialRequests(pageable);

            return ResponseEntity.ok(BaseResponse.success("درخواست‌های مالی رد شده با موفقیت دریافت شدند", financialRequests));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting all financial requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get financial requests: " + e.getMessage()));
        }
    }

    @GetMapping("/inReviweFinancialRequests")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت تمام درخواست‌های مالی در حال بررسی (تمام شرکت‌ها) - دسترسی شعب")
    public ResponseEntity<BaseResponse<PageResponse<FinancingRequestDTO>>> getInReviweFinancialRequests(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (!securityContextUtil.hasValidStaffContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            // Validate page and size
            if (page < 0) {
                page = 0;
            }
            if (size != 10) {
                size = 10;
            }


            // Create Pageable with sorting
            Sort sort = Sort.by(Sort.Direction.fromString(sortDir.toUpperCase()),
                    sortBy != null && !sortBy.isEmpty() ? sortBy : "createdDate");
            Pageable pageable = PageRequest.of(page, size, sort);

            log.info("Getting all financial requests (all companies) - userId: {}, role: {}, page: {}, size: {}",
                    userId, userRole, page, size);

            PageResponse<FinancingRequestDTO> financialRequests =
                    invoiceService.getReviweFinancialRequests(pageable);

            return ResponseEntity.ok(BaseResponse.success("درخواست‌های مالی رد شده با موفقیت دریافت شدند", financialRequests));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting all financial requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get financial requests: " + e.getMessage()));
        }
    }


    @GetMapping("/inDueDateFinancialRequests")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت تمام درخواست‌های مالی سر رسید شده (تمام شرکت‌ها) - دسترسی شعب")
    public ResponseEntity<BaseResponse<PageResponse<FinancingRequestDTO>>> getDueDateFinancialRequests(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);
            Long branchId = securityContextUtil.getCurrentBranchId(request);

            if (!securityContextUtil.hasValidStaffContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            // Validate page and size
            if (page < 0) {
                page = 0;
            }
            if (size != 10) {
                size = 10;
            }


            // Create Pageable with sorting
            Sort sort = Sort.by(Sort.Direction.fromString(sortDir.toUpperCase()),
                    sortBy != null && !sortBy.isEmpty() ? sortBy : "createdDate");
            Pageable pageable = PageRequest.of(page, size, sort);

            log.info("Getting due-date financial requests - userId: {}, role: {}, branchId: {}, page: {}, size: {}",
                    userId, userRole, branchId, page, size);

            PageResponse<FinancingRequestDTO> financialRequests =
                    invoiceService.getDueDateFinancialRequests(pageable, userRole, branchId);

            return ResponseEntity.ok(BaseResponse.success("درخواست‌های مالی سررسید شده با موفقیت دریافت شدند", financialRequests));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting all financial requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get financial requests: " + e.getMessage()));
        }
    }


    @GetMapping("/financingRequest/{financingRequestsId}")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت جزئیات فاکتورهای یک درخواست مالی - دسترسی شعب")
    public ResponseEntity<BaseResponse<List<InvoiceDTO>>> getInvoicesByFinancingRequest(
            @PathVariable BigDecimal financingRequestsId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);

            if (!securityContextUtil.hasValidStaffContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            log.info("Getting invoices for financing request ID: {} (all companies) - userId: {}",
                    financingRequestsId, userId);

            List<InvoiceDTO> invoices = invoiceService.getInvoicesByFinancingRequestId(financingRequestsId);

            return ResponseEntity.ok(BaseResponse.success("فاکتورها با موفقیت دریافت شدند", invoices));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting invoices for financing request ID: {}", financingRequestsId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get invoices: " + e.getMessage()));
        }
    }


    @GetMapping("/financingRequest/{financingRequestsId}/companies")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت اطلاعات کامل شرکت فروشنده و خریدار")
    public ResponseEntity<BaseResponse<SellerBuyerCompaniesResponseDTO>> getSellerBuyerCompanies(
            @PathVariable BigDecimal financingRequestsId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);

            if (!securityContextUtil.hasValidStaffContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            log.info("Getting seller and buyer companies for financing request ID: {} - userId: {}",
                    financingRequestsId, userId);

            SellerBuyerCompaniesResponseDTO companies = invoiceService.getSellerBuyerCompanies(financingRequestsId);

            return ResponseEntity.ok(BaseResponse.success("اطلاعات شرکت‌ها با موفقیت دریافت شد", companies));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting seller and buyer companies for financing request ID: {}", financingRequestsId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get company data: " + e.getMessage()));
        }
    }


    @GetMapping("/document/{invoicesId}")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت سند فاکتور (INVOICE_DOC) - دسترسی شعب")
    public ResponseEntity<BaseResponse<InvoiceDocumentDTO>> getInvoiceDocument(
            @PathVariable BigDecimal invoicesId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);

            if (!securityContextUtil.hasValidStaffContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            log.info("Getting invoice document for invoice ID: {} (all companies) - userId: {}",
                    invoicesId, userId);

            InvoiceDocumentDTO document = invoiceService.getInvoiceDocument(invoicesId);

            return ResponseEntity.ok(BaseResponse.success("سند فاکتور با موفقیت دریافت شد", document));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting invoice document for invoice ID: {}", invoicesId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get invoice document: " + e.getMessage()));
        }
    }


    @PostMapping("/searchBartRequest")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "لیست  درخواست‌های برات سپامی - دسترسی شعب")
    public ResponseEntity<BaseResponse<PageResponse<FinancingRequestDTO>>> searchBartRequest(
            @Valid @RequestBody(required = false) BaratSearchRequestDTO baratSearchRequestDTO,
            HttpServletRequest request) {
        try {
            // Handle null request body (use defaults)
            if (baratSearchRequestDTO == null) {
                baratSearchRequestDTO = BaratSearchRequestDTO.builder().build();
            }

            Long currentCompanyId = securityContextUtil.getCurrentCompanyId(request);
            String currentUserRole = securityContextUtil.getCurrentUserRole(request);
            Long currentUserBranchId = securityContextUtil.getCurrentBranchId(request);

            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                log.warn("Invalid or null role: {}", currentUserRole);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(), INVALID_ROLE_TOKEN.getCode()));
            }

            // For BRANCH role, companyId is required
            if (role == Role.BRANCH && !securityContextUtil.hasValidBranchContext(request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }


            PageResponse<FinancingRequestDTO> financingRequestDTOPageResponse = invoiceService.searchBartRequest(
                    BigDecimal.valueOf(currentCompanyId),
                    currentUserBranchId,
                    baratSearchRequestDTO,
                    role, BigDecimal.ONE);

            return ResponseEntity.ok(BaseResponse.success("لیست درخواست‌ مالی  با موفقیت دریافت شد",
                    financingRequestDTOPageResponse));

        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting all financial requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get financial requests: " + e.getMessage()));
        }
    }

    @PostMapping("/searchGamRequest")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "لیست  درخواست‌های اوراق گام - دسترسی شعب")
    public ResponseEntity<BaseResponse<PageResponse<FinancingRequestDTO>>> searchGamRequest(
            @Valid @RequestBody(required = false) BaratSearchRequestDTO baratSearchRequestDTO,
            HttpServletRequest request) {
        try {
            // Handle null request body (use defaults)
            if (baratSearchRequestDTO == null) {
                baratSearchRequestDTO = BaratSearchRequestDTO.builder().build();
            }

            Long currentCompanyId = securityContextUtil.getCurrentCompanyId(request);
            String currentUserRole = securityContextUtil.getCurrentUserRole(request);
            Long currentUserBranchId = securityContextUtil.getCurrentBranchId(request);

            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                log.warn("Invalid or null role: {}", currentUserRole);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(), INVALID_ROLE_TOKEN.getCode()));
            }

            // For BRANCH role, companyId is required
            if (role == Role.BRANCH && !securityContextUtil.hasValidBranchContext(request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }


            PageResponse<FinancingRequestDTO> financingRequestDTOPageResponse = invoiceService.searchBartRequest(
                    BigDecimal.valueOf(currentCompanyId),
                    currentUserBranchId,
                    baratSearchRequestDTO,
                    role, BigDecimal.valueOf(2));

            return ResponseEntity.ok(BaseResponse.success("لیست درخواست‌ مالی  با موفقیت دریافت شد",
                    financingRequestDTOPageResponse));

        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting all financial requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get financial requests: " + e.getMessage()));
        }
    }

}
