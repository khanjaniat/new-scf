package caspco.ir.scf.controller;


import caspco.ir.scf.dto.*;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;
import caspco.ir.scf.service.CompanyService;
import caspco.ir.scf.util.SecurityContextUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

import static caspco.ir.scf.exception.ErrorCode.COMPANY_FETCH_FAILED;
import static caspco.ir.scf.exception.ErrorCode.INVALID_TOKEN;

@RestController
@RequestMapping("/api/company/v1/credit")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin("*")
@Validated
public class CompanyController {

    private final SecurityContextUtil securityContextUtil;
    private final CompanyService companyService;


    @GetMapping("/companies/{companyId}/registrationCompletion")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "دریافت وضعیت مراحل تکمیل ثبت‌نام شرکت")
    public ResponseEntity<BaseResponse<RegistrationCompletionStatusDTO>> getRegistrationCompletion(
            @PathVariable BigDecimal companyId,
            HttpServletRequest request) {
        try {
            Long tokenUserId = securityContextUtil.getCurrentUserId(request);
            if (tokenUserId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            RegistrationCompletionStatusDTO status =
                    companyService.getRegistrationCompletionStatus(companyId);
            return ResponseEntity.ok(BaseResponse.success("وضعیت مراحل ثبت‌نام با موفقیت دریافت شد", status));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting registration completion companyId={}", companyId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت وضعیت مراحل ثبت‌نام"));
        }
    }

    @PostMapping("/companies/{companyId}/registrationCompletion")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "بازنشانی وضعیت تکمیل ثبت‌نام شرکت (فقط از ۱ به ۰)")
    public ResponseEntity<BaseResponse<RegistrationCompletionStatusDTO>> resetRegistrationCompletion(
            @PathVariable BigDecimal companyId,
            @Valid @RequestBody ResetRegistrationCompletionRequestDTO body,
            HttpServletRequest request) {
        try {
            Long tokenUserId = securityContextUtil.getCurrentUserId(request);
            if (tokenUserId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            RegistrationCompletionStatusDTO status =
                    companyService.resetRegistrationCompletion(companyId, body);
            return ResponseEntity.ok(BaseResponse.success("وضعیت مراحل ثبت‌نام با موفقیت بازنشانی شد", status));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error resetting registration completion companyId={}", companyId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در بازنشانی وضعیت مراحل ثبت‌نام"));
        }
    }

    @GetMapping("/companies")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت لیست شرکت‌های ثبت شده با صفحه‌بندی")
    public ResponseEntity<BaseResponse<PageResponse<CompanyListItemDTO>>> getAllCompanies(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            log.info("Getting all companies - userId: {}, page: {}, size: {}", userId, page, size);
            PageResponse<CompanyListItemDTO> result = companyService.getAllCompanies(page, size, sortBy, sortDir);
            return ResponseEntity.ok(BaseResponse.success("لیست شرکت‌ها با موفقیت دریافت شد", result));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting all companies", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get companies: " + e.getMessage()));
        }
    }


    @GetMapping("/companies/{companyId}/accounts")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت حساب‌های شرکت")
    public ResponseEntity<BaseResponse<List<CompanyAccountsDTO>>> getCompanyAccounts(
            @PathVariable BigDecimal companyId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            log.info("Getting company accounts for companyId: {} - userId: {}", companyId, userId);
            List<CompanyAccountsDTO> accounts = companyService.getCompanyAccounts(companyId);
            return ResponseEntity.ok(BaseResponse.success("حساب‌های شرکت با موفقیت دریافت شد", accounts));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting company accounts for companyId: {}", companyId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get company accounts: " + e.getMessage()));
        }
    }

    /**
     * Get company documents by company ID - BRANCH/ADMIN access
     */
    @GetMapping("/companies/{companyId}/documents")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت اسناد شرکت")
    public ResponseEntity<BaseResponse<List<CompanyDocumentDTO>>> getCompanyDocuments(
            @PathVariable BigDecimal companyId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            log.info("Getting company documents for companyId: {} - userId: {}", companyId, userId);
            List<CompanyDocumentDTO> documents = companyService.getCompanyDocuments(companyId);
            return ResponseEntity.ok(BaseResponse.success("اسناد شرکت با موفقیت دریافت شد", documents));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting company documents for companyId: {}", companyId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get company documents: " + e.getMessage()));
        }
    }

    /**
     * Get company signatures by company ID - BRANCH/ADMIN access
     */
    @GetMapping("/companies/{companyId}/signatures")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت امضاهای شرکت")
    public ResponseEntity<BaseResponse<List<CompanySignatureResponseDTO>>> getCompanySignatures(
            @PathVariable BigDecimal companyId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            log.info("Getting company signatures for companyId: {} - userId: {}", companyId, userId);
            List<CompanySignatureResponseDTO> signatures = companyService.getCompanySignatures(companyId);
            return ResponseEntity.ok(BaseResponse.success("امضاهای شرکت با موفقیت دریافت شد", signatures));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting company signatures for companyId: {}", companyId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to get company signatures: " + e.getMessage()));
        }
    }


    @GetMapping("/searchCompany")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "جستجوی شرکت بر اساس نام یا شناسه ملی یا نوع")
    public ResponseEntity<BaseResponse<PageResponse<CompanySearchResultDTO>>> searchCompany(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String nationalId,
            @RequestParam(required = false) BigDecimal companyType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpServletRequest request) {
        try {
            if (!securityContextUtil.hasValidStaffContext(request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }

            log.info("searchCompany - username: {}, role: {}, branchId: {}, page: {}, size: {}",
                    securityContextUtil.getCurrentUsername(request),
                    securityContextUtil.getCurrentUserRole(request),
                    securityContextUtil.getCurrentBranchId(request),
                    page, size);

            Sort sort = Sort.by(Sort.Direction.fromString("DESC".toUpperCase()), "companyId");
            Pageable pageable = PageRequest.of(page, size, sort);

            PageResponse<CompanySearchResultDTO> results = companyService.searchCompany(name, nationalId,companyType, pageable);

            return ResponseEntity.ok(BaseResponse.success("جستجو مشتریان سیستم با موفقیت انجام شد", results));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error searchCompany", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در جستجوی شرکت بر اساس نام یا شناسه ملی",COMPANY_FETCH_FAILED.getCode()));
        }
    }

}
