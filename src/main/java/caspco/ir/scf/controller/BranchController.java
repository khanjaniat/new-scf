package caspco.ir.scf.controller;

import caspco.ir.scf.dto.*;
import caspco.ir.scf.dto.GetAllWithdrawalConditionCustomersResponse.CreditConditionCustomerDTO;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.model.CompanySignature;
import caspco.ir.scf.service.BranchService;
import caspco.ir.scf.service.InvoiceService;
import caspco.ir.scf.util.Role;
import caspco.ir.scf.util.SecurityContextUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

import static caspco.ir.scf.exception.ErrorCode.*;

@RestController
@RequestMapping("/api/branch/v1/credit")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin("*")
@Validated
public class BranchController {

    private final SecurityContextUtil securityContextUtil;
    private final BranchService branchService;
    private final InvoiceService invoiceService;


    @PostMapping("/getCreditRequest")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "درخواست های حد اعتباری برای بررسی")
    public ResponseEntity<BaseResponse<PageResponse<CreditRequestResponseDTO>>> getCreditRequest(
            @Valid @RequestBody(required = false) CreditRequestPageRequest pageRequest,
            HttpServletRequest request) {
        try {
            // Handle null request body (use defaults)
            if (pageRequest == null) {
                pageRequest = CreditRequestPageRequest.builder().build();
            }

            String currentUserRole = securityContextUtil.getCurrentUserRole(request);

            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                log.warn("Invalid or null role: {}", currentUserRole);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(), INVALID_ROLE_TOKEN.getCode()));
            }

            if (isBranchContextInvalid(role, request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            // Non-admin users are filtered by the branchCode claim of their Keycloak token
            String branchCode = null;
            BigDecimal branchId = null;
            if (role != Role.ADMIN) {
                branchCode = securityContextUtil.getCurrentBranchCode(request);
                Long branchIdLong = securityContextUtil.getCurrentBranchId(request);
                branchId = branchIdLong != null ? BigDecimal.valueOf(branchIdLong) : null;
                if (branchCode == null && branchId == null) {
                    log.warn("Non-admin role {} has no branchCode in token", role);
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
                }
            }

            BigDecimal statusBigDecimal = pageRequest.getStatus() != null
                    ? BigDecimal.valueOf(pageRequest.getStatus())
                    : null;

            PageResponse<CreditRequestResponseDTO> pageResponse = branchService.getCreditRequests(
                    branchCode,
                    branchId,
                    statusBigDecimal,
                    pageRequest.getPage(),
                    pageRequest.getSize(),
                    pageRequest.getSortBy(),
                    pageRequest.getSortDir(),
                    role);

            return ResponseEntity.ok(BaseResponse.success("دریافت لیست درخواست‌های اعتباری با موفقیت انجام شد", pageResponse));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting credit requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to retrieve credit requests: " + e.getMessage()));
        }
    }

    @GetMapping("/customer/{companyId}/creditRequests")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت لیست درخواست‌های حد اعتباری یک مشتری")
    public ResponseEntity<BaseResponse<List<CustomerCreditRequestDTO>>> getCustomerCreditRequests(
            @PathVariable BigDecimal companyId,
            HttpServletRequest request) {
        try {
            String currentUserRole = securityContextUtil.getCurrentUserRole(request);
            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(), INVALID_ROLE_TOKEN.getCode()));
            }
            if (isBranchContextInvalid(role, request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            Long branchIdLong = securityContextUtil.getCurrentBranchId(request);
            BigDecimal branchId = branchIdLong != null ? BigDecimal.valueOf(branchIdLong) : null;

            List<CustomerCreditRequestDTO> result = branchService.getCustomerCreditRequests(companyId, branchId, role);
            return ResponseEntity.ok(BaseResponse.success("لیست درخواست‌های حد اعتباری مشتری با موفقیت دریافت شد", result));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting customer credit requests for companyId={}", companyId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت درخواست‌های حد اعتباری مشتری: " + e.getMessage()));
        }
    }

    @PostMapping("/customer/{companyId}/financingRequests")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت لیست درخواست‌های مالی یک مشتری با صفحه‌بندی")
    public ResponseEntity<BaseResponse<PageResponse<CustomerFinancingRequestDTO>>> getCustomerFinancingRequests(
            @PathVariable BigDecimal companyId,
            @Valid @RequestBody(required = false) CustomerFinancingRequestPageRequest pageRequest,
            HttpServletRequest request) {
        try {
            if (pageRequest == null) {
                pageRequest = CustomerFinancingRequestPageRequest.builder().build();
            }

            String currentUserRole = securityContextUtil.getCurrentUserRole(request);
            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(), INVALID_ROLE_TOKEN.getCode()));
            }
            if (isBranchContextInvalid(role, request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            Long branchIdLong = securityContextUtil.getCurrentBranchId(request);
            BigDecimal branchId = branchIdLong != null ? BigDecimal.valueOf(branchIdLong) : null;

            PageResponse<CustomerFinancingRequestDTO> result = branchService.getCustomerFinancingRequests(
                    companyId,
                    branchId,
                    pageRequest.getStatus(),
                    pageRequest.getCreditType(),
                    pageRequest.getPage(),
                    pageRequest.getSize(),
                    pageRequest.getSortBy(),
                    pageRequest.getSortDir(),
                    role);

            return ResponseEntity.ok(BaseResponse.success("لیست درخواست‌های مالی مشتری با موفقیت دریافت شد", result));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting customer financing requests for companyId={}", companyId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت درخواست‌های مالی مشتری: " + e.getMessage()));
        }
    }

    @GetMapping("/customer/{companyId}/creditAccounts")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت لیست حد اعتباری‌های یک مشتری")
    public ResponseEntity<BaseResponse<List<CustomerCreditAccountDTO>>> getCustomerCreditAccounts(
            @PathVariable BigDecimal companyId,
            HttpServletRequest request) {
        try {
            String currentUserRole = securityContextUtil.getCurrentUserRole(request);
            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(), INVALID_ROLE_TOKEN.getCode()));
            }
            if (isBranchContextInvalid(role, request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            Long branchIdLong = securityContextUtil.getCurrentBranchId(request);
            BigDecimal branchId = branchIdLong != null ? BigDecimal.valueOf(branchIdLong) : null;

            List<CustomerCreditAccountDTO> result = branchService.getCustomerCreditAccounts(companyId, branchId, role);
            return ResponseEntity.ok(BaseResponse.success("لیست حد اعتباری‌های مشتری با موفقیت دریافت شد", result));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting customer credit accounts for companyId={}", companyId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت حد اعتباری‌های مشتری: " + e.getMessage()));
        }
    }


    @PostMapping(value = "/reviewCreditRequest", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "ثبت نتیحه بررسی درخواست های حد اعتباری")
    public ResponseEntity<BaseResponse<?>> reviewCreditRequest(
            @RequestPart(value = "data", required = true) @Valid ReviewCreditRequestDTO data,
            @RequestPart(value = "creditApprovalDoc", required = false) MultipartFile creditApprovalDoc,
            HttpServletRequest request) {
        try {


            Long currentCompanyId = securityContextUtil.getCurrentCompanyId(request);
            String currentUserRole = securityContextUtil.getCurrentUserRole(request);

            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                log.warn("Invalid or null role: {}", currentUserRole);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(), INVALID_ROLE_TOKEN.getCode()));
            }

            if (isBranchContextInvalid(role, request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }


            ReviewCreditResponseDTO reviewCreditResponseDTO =
                    branchService.reviewCreditRequest(data, creditApprovalDoc);


            return ResponseEntity.ok(BaseResponse.success("نتیجه بررسی حد اعتباری با موفقیت ثبت شد",
                    reviewCreditResponseDTO));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting credit requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to retrieve credit requests: " + e.getMessage()));
        }
    }


    @PostMapping("/getFinancialRequest")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "درخواست های مالی با وضعیت 1 و 2 (ثبت شده، در حال بررسی)")
    public ResponseEntity<BaseResponse<PageResponse<FinancingRequestDTO>>> getFinancialRequest(

            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            HttpServletRequest request) {
        try {
            if (page < 0) page = 0;
            if (size <= 0) size = 10;

            Long currentCompanyId = securityContextUtil.getCurrentCompanyId(request);
            String currentUserRole = securityContextUtil.getCurrentUserRole(request);

            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                log.warn("Invalid or null role: {}", currentUserRole);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(),
                                INVALID_ROLE_TOKEN.getCode()));
            }

            if (isBranchContextInvalid(role, request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            BigDecimal companyIdBigDecimal = currentCompanyId != null
                    ? BigDecimal.valueOf(currentCompanyId)
                    : null;

            // Normalize: FinancingRequests uses createdDate, not createDate
            String sortField = (sortBy != null && !sortBy.isEmpty()) ? sortBy : "createdDate";
            if ("createDate".equals(sortField)) {
                sortField = "createdDate";
            }
            Sort sort = Sort.by(Sort.Direction.fromString(sortDir.toUpperCase()), sortField);
            Pageable pageable = PageRequest.of(page, size, sort);

            PageResponse<FinancingRequestDTO> pageResponse = invoiceService.getFinancialRequests(
                    pageable, role, companyIdBigDecimal);

            return ResponseEntity.ok(BaseResponse.success("دریافت لیست درخواست‌های مالی با موفقیت انجام شد", pageResponse));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting financial requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to retrieve financial requests: " + e.getMessage()));
        }
    }


    @PostMapping("/getDiscountSuccessFinancialRequest")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "درخواست‌های مالی تنزیل شده برات نهایی‌ شده (creditType=5, status=3)")
    public ResponseEntity<BaseResponse<PageResponse<FinancingRequestDTO>>> getDiscountSuccessFinancialRequest(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            HttpServletRequest request) {
        try {
            if (page < 0) page = 0;
            if (size <= 0) size = 10;

            String currentUserRole = securityContextUtil.getCurrentUserRole(request);
            Long branchId = securityContextUtil.getCurrentBranchId(request);

            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                log.warn("Invalid or null role: {}", currentUserRole);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(),
                                INVALID_ROLE_TOKEN.getCode()));
            }

            if (isBranchContextInvalid(role, request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            String sortField = (sortBy != null && !sortBy.isEmpty()) ? sortBy : "createdDate";
            if ("createDate".equals(sortField)) {
                sortField = "createdDate";
            }
            Sort sort = Sort.by(Sort.Direction.fromString(sortDir.toUpperCase()), sortField);
            Pageable pageable = PageRequest.of(page, size, sort);

            PageResponse<FinancingRequestDTO> pageResponse =
                    invoiceService.getDiscountSuccessFinancialRequests(pageable, currentUserRole, branchId);

            return ResponseEntity.ok(BaseResponse.success(
                    "دریافت لیست درخواست‌های مالی تخفیف برات نهایی‌شده با موفقیت انجام شد", pageResponse));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting discount success financial requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to retrieve discount success financial requests: " + e.getMessage()));
        }
    }

    @PostMapping("/getElectronicBaratRepaymentFinancialRequest")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "برات الکترونیک بازپرداختی")
    public ResponseEntity<BaseResponse<PageResponse<FinancingRequestDTO>>> getElectronicBaratRepaymentFinancialRequest(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDir,
            HttpServletRequest request) {
        try {
            if (page < 0) page = 0;
            if (size <= 0) size = 10;

            String currentUserRole = securityContextUtil.getCurrentUserRole(request);
            Long branchId = securityContextUtil.getCurrentBranchId(request);

            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                log.warn("Invalid or null role: {}", currentUserRole);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(),
                                INVALID_ROLE_TOKEN.getCode()));
            }

            if (isBranchContextInvalid(role, request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            String sortField = (sortBy != null && !sortBy.isEmpty()) ? sortBy : "createdDate";
            if ("createDate".equals(sortField)) {
                sortField = "createdDate";
            }
            Sort sort = Sort.by(Sort.Direction.fromString(sortDir.toUpperCase()), sortField);
            Pageable pageable = PageRequest.of(page, size, sort);

            PageResponse<FinancingRequestDTO> pageResponse =
                    invoiceService.getElectronicBaratRepaymentFinancialRequests(pageable, currentUserRole, branchId);

            return ResponseEntity.ok(BaseResponse.success(
                    "دریافت لیست برات الکترونیک بازپرداختی با موفقیت انجام شد", pageResponse));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting electronic barat repayment financial requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to retrieve electronic barat repayment financial requests: " + e.getMessage()));
        }
    }



    @GetMapping("/getBouncedChequesByPersonInfofinancing/{inquiryCompanyId}/{financingRequestsId}")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "استعلام اطلاعات مشتري و ليست چكهاي برگشتي")
    public ResponseEntity<BaseResponse<BouncedChequesByPersonInfoResponseDTO>> getBouncedChequesByPersonInfofinancing(
            @PathVariable BigDecimal inquiryCompanyId,
            @PathVariable BigDecimal financingRequestsId,
            HttpServletRequest request) {
        try {


            Long currentCompanyId = securityContextUtil.getCurrentCompanyId(request);
            String currentUserRole = securityContextUtil.getCurrentUserRole(request);

            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                log.warn("Invalid or null role: {}", currentUserRole);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(), INVALID_ROLE_TOKEN.getCode()));
            }

            if (isBranchContextInvalid(role, request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }


            BigDecimal companyIdBigDecimal = currentCompanyId != null
                    ? BigDecimal.valueOf(currentCompanyId)
                    : null;


            BouncedChequesByPersonInfoResponseDTO bouncedChequesByPersonInfo =
                    branchService.getBouncedChequesByPersonInfoFinancing(
                    inquiryCompanyId,
                    financingRequestsId,
                    companyIdBigDecimal,
                    role);

            return ResponseEntity.ok(BaseResponse.success("استعلام  با موفقیت انجام شد", bouncedChequesByPersonInfo));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting getEstelamAsli requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to retrieve getEstelamAsli requests: " + e.getMessage()));
        }
    }


    @GetMapping("/getEstelamAslifinancing/{inquiryCompanyId}/{financingRequestsId}")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "استعلام اصلی(تسهيلات، اعتبار اسنادي، ضمانتنامه) ")
    public ResponseEntity<BaseResponse<EstelamAsliResponseDTO>> getEstelamAslifinancing(
            @PathVariable BigDecimal inquiryCompanyId,
            @PathVariable BigDecimal financingRequestsId,
            HttpServletRequest request) {
        try {


            Long currentCompanyId = securityContextUtil.getCurrentCompanyId(request);
            String currentUserRole = securityContextUtil.getCurrentUserRole(request);

            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                log.warn("Invalid or null role: {}", currentUserRole);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(), INVALID_ROLE_TOKEN.getCode()));
            }

            if (isBranchContextInvalid(role, request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }


            BigDecimal companyIdBigDecimal = currentCompanyId != null
                    ? BigDecimal.valueOf(currentCompanyId)
                    : null;


            EstelamAsliResponseDTO estelamAsli = branchService.getEstelamAslifinancing(
                    inquiryCompanyId,
                    financingRequestsId,
                    companyIdBigDecimal,
                    role);

            return ResponseEntity.ok(BaseResponse.success("استعلام  با موفقیت انجام شد", estelamAsli));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting getEstelamAsli requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to retrieve getEstelamAsli requests: " + e.getMessage()));
        }
    }

    @GetMapping("/getEstelamAsli/{inquiryCompanyId}")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "استعلام اصلی(تسهيلات، اعتبار اسنادي، ضمانتنامه) ")
    public ResponseEntity<BaseResponse<EstelamAsliResponseDTO>> getEstelamAsli(
            @PathVariable BigDecimal inquiryCompanyId,
            HttpServletRequest request) {
        try {


            Long currentCompanyId = securityContextUtil.getCurrentCompanyId(request);
            String currentUserRole = securityContextUtil.getCurrentUserRole(request);

            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                log.warn("Invalid or null role: {}", currentUserRole);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(), INVALID_ROLE_TOKEN.getCode()));
            }

            if (isBranchContextInvalid(role, request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }


            BigDecimal companyIdBigDecimal = currentCompanyId != null
                    ? BigDecimal.valueOf(currentCompanyId)
                    : null;


            EstelamAsliResponseDTO estelamAsli = branchService.getEstelamAsli(
                    inquiryCompanyId,
                    companyIdBigDecimal,
                    role);

            return ResponseEntity.ok(BaseResponse.success("استعلام  با موفقیت انجام شد", estelamAsli));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting getEstelamAsli requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to retrieve getEstelamAsli requests: " + e.getMessage()));
        }
    }


    @GetMapping("/getEstelamAsli/{inquiryCompanyId}/{creditRequestId}")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "استعلام اصلی(تسهيلات، اعتبار اسنادي، ضمانتنامه) ")
    public ResponseEntity<BaseResponse<EstelamAsliResponseDTO>> getEstelamAsliCredit(
            @PathVariable BigDecimal inquiryCompanyId,
            @PathVariable BigDecimal creditRequestId,
            HttpServletRequest request) {
        try {


            Long currentCompanyId = securityContextUtil.getCurrentCompanyId(request);
            String currentUserRole = securityContextUtil.getCurrentUserRole(request);

            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                log.warn("Invalid or null role: {}", currentUserRole);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(), INVALID_ROLE_TOKEN.getCode()));
            }

            if (isBranchContextInvalid(role, request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }


            BigDecimal companyIdBigDecimal = currentCompanyId != null
                    ? BigDecimal.valueOf(currentCompanyId)
                    : null;


            EstelamAsliResponseDTO estelamAsli = branchService.getEstelamAsliCredit(
                    inquiryCompanyId,
                    creditRequestId,
                    companyIdBigDecimal,
                    role);

            return ResponseEntity.ok(BaseResponse.success("استعلام  با موفقیت انجام شد", estelamAsli));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting getEstelamAsli requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to retrieve getEstelamAsli requests: " + e.getMessage()));
        }
    }


    @GetMapping("/getBouncedChequesByPersonInfo/{inquiryCompanyId}/{creditRequestId}")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "استعلام اطلاعات مشتري و ليست چكهاي برگشتي")
    public ResponseEntity<BaseResponse<BouncedChequesByPersonInfoResponseDTO>> getBouncedChequesByPersonInfoCredit(
            @PathVariable BigDecimal inquiryCompanyId,
            @PathVariable BigDecimal creditRequestId,
            HttpServletRequest request) {
        try {


            Long currentCompanyId = securityContextUtil.getCurrentCompanyId(request);
            String currentUserRole = securityContextUtil.getCurrentUserRole(request);

            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                log.warn("Invalid or null role: {}", currentUserRole);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(), INVALID_ROLE_TOKEN.getCode()));
            }

            if (isBranchContextInvalid(role, request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }


            BigDecimal companyIdBigDecimal = currentCompanyId != null
                    ? BigDecimal.valueOf(currentCompanyId)
                    : null;


            BouncedChequesByPersonInfoResponseDTO bouncedChequesByPersonInfo = branchService.getBouncedChequesByPersonInfoCredit(
                    inquiryCompanyId,
                    creditRequestId,
                    companyIdBigDecimal,
                    role);

            return ResponseEntity.ok(BaseResponse.success("استعلام  با موفقیت انجام شد", bouncedChequesByPersonInfo));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting getEstelamAsli requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to retrieve getEstelamAsli requests: " + e.getMessage()));
        }
    }

    @GetMapping("/getBouncedChequesByPersonInfo/{inquiryCompanyId}")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "استعلام اطلاعات مشتري و ليست چكهاي برگشتي")
    public ResponseEntity<BaseResponse<BouncedChequesByPersonInfoResponseDTO>> getBouncedChequesByPersonInfo(
            @PathVariable BigDecimal inquiryCompanyId,
            HttpServletRequest request) {
        try {


            Long currentCompanyId = securityContextUtil.getCurrentCompanyId(request);
            String currentUserRole = securityContextUtil.getCurrentUserRole(request);

            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                log.warn("Invalid or null role: {}", currentUserRole);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(), INVALID_ROLE_TOKEN.getCode()));
            }

            if (isBranchContextInvalid(role, request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }


            BigDecimal companyIdBigDecimal = currentCompanyId != null
                    ? BigDecimal.valueOf(currentCompanyId)
                    : null;


            BouncedChequesByPersonInfoResponseDTO bouncedChequesByPersonInfo = branchService.getBouncedChequesByPersonInfo(
                    inquiryCompanyId,
                    companyIdBigDecimal,
                    role);

            return ResponseEntity.ok(BaseResponse.success("استعلام  با موفقیت انجام شد", bouncedChequesByPersonInfo));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting getEstelamAsli requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to retrieve getEstelamAsli requests: " + e.getMessage()));
        }
    }

    @GetMapping("/updateCompanySignature/{companyId}")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "بروزرسانی صاجبین امضا")
    public ResponseEntity<BaseResponse<?>> updateCompanySignature(
            @PathVariable BigDecimal companyId,
            HttpServletRequest request) {
        try {


            Long currentCompanyId = securityContextUtil.getCurrentCompanyId(request);
            String currentUserRole = securityContextUtil.getCurrentUserRole(request);

            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                log.warn("Invalid or null role: {}", currentUserRole);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(), INVALID_ROLE_TOKEN.getCode()));
            }

            if (isBranchContextInvalid(role, request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }


            BigDecimal companyIdBigDecimal = currentCompanyId != null
                    ? BigDecimal.valueOf(currentCompanyId)
                    : null;


            List<CreditConditionCustomerDTO> companySignatures = branchService.updateCompanySignature(
                    companyId,
                    role);


            return ResponseEntity.ok(BaseResponse.success("بروزرسانی صاحبین امضا با موفقیت انجام شد", companySignatures));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting updateCompanySignature requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to retrieve updateCompanySignature requests: " + e.getMessage()));
        }
    }


    @GetMapping("/TaxInquiry/{financingRequestsId}/{inVoiceId}")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "استعلام وضعیت صورتحساب مالیاتی")
    public ResponseEntity<BaseResponse<?>> getTaxInquiry(
            @PathVariable BigDecimal financingRequestsId,
            @PathVariable BigDecimal inVoiceId,
            HttpServletRequest request) {
        try {


            Long currentCompanyId = securityContextUtil.getCurrentCompanyId(request);
            String currentUserRole = securityContextUtil.getCurrentUserRole(request);

            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                log.warn("Invalid or null role: {}", currentUserRole);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(), INVALID_ROLE_TOKEN.getCode()));
            }

            if (isBranchContextInvalid(role, request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }


            BigDecimal companyIdBigDecimal = currentCompanyId != null
                    ? BigDecimal.valueOf(currentCompanyId)
                    : null;


            SettlementInquiryByTaxIdResponse taxInquiry = branchService.getTaxInquiry(
                    financingRequestsId,
                    inVoiceId,
                    companyIdBigDecimal,
                    role);

            return ResponseEntity.ok(BaseResponse.success("استعلام شناسه یکتای مالیاتی با موفقیت انجام شد", taxInquiry));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting getEstelamAsli requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to retrieve getEstelamAsli requests: " + e.getMessage()));
        }
    }


    @PostMapping("/searchCreditRequest")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "جستجوی درخواست های حد اعتباری")
    public ResponseEntity<BaseResponse<PageResponse<CreditRequestResponseDTO>>> searchCreditRequest(
            @Valid @RequestBody(required = false) CreditSearchRequestDTO creditSearchRequestDTO,
            HttpServletRequest request) {
        try {
            // Handle null request body (use defaults)
            if (creditSearchRequestDTO == null) {
                creditSearchRequestDTO = CreditSearchRequestDTO.builder().build();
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

            if (isBranchContextInvalid(role, request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }


            PageResponse<CreditRequestResponseDTO> pageResponse = branchService.searchCreditRequest(
                    BigDecimal.valueOf(currentCompanyId),
                    currentUserBranchId,
                    creditSearchRequestDTO,
                    role);

            return ResponseEntity.ok(BaseResponse.success("دریافت لیست درخواست‌های اعتباری با موفقیت انجام شد", pageResponse));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting credit requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to retrieve credit requests: " + e.getMessage()));
        }
    }


//    @PostMapping("/searchBartRequest")
//    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
//    @Operation(summary = "جستجوی درخواست های برات سپامی")
//    public ResponseEntity<BaseResponse<PageResponse<?>>> searchBartRequest(
//            @Valid @RequestBody(required = false) BaratSearchRequestDTO baratSearchRequestDTO,
//            HttpServletRequest request) {
//        try {
//            // Handle null request body (use defaults)
//            if (baratSearchRequestDTO == null) {
//                baratSearchRequestDTO = BaratSearchRequestDTO.builder().build();
//            }
//
//            Long currentCompanyId = securityContextUtil.getCurrentCompanyId(request);
//            String currentUserRole = securityContextUtil.getCurrentUserRole(request);
//            Long currentUserBranchId = securityContextUtil.getCurrentBranchId(request);
//
//            Role role = Role.fromValueSafe(currentUserRole);
//            if (role == null) {
//                log.warn("Invalid or null role: {}", currentUserRole);
//                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
//                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(), INVALID_ROLE_TOKEN.getCode()));
//            }
//
//            // For BRANCH role, companyId is required
//            if (role == Role.BRANCH && currentCompanyId == null) {
//                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
//                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
//            }
//
//
////            PageResponse<SearchBaratResponseDTO> pageResponse = branchService.searchBartRequest(
////                    BigDecimal.valueOf(currentCompanyId),
////                    currentUserBranchId,
////                    baratSearchRequestDTO,
////                    role);
//
//            return ResponseEntity.ok(BaseResponse.success("دریافت لیست درخواست‌های اعتباری با موفقیت انجام شد", null));
//        } catch (BaseException e) {
//            throw e;
//        } catch (Exception e) {
//            log.error("Error getting credit requests", e);
//            return ResponseEntity.badRequest()
//                    .body(BaseResponse.error("Failed to retrieve credit requests: " + e.getMessage()));
//        }
//    }

    @PostMapping("/setSettelRequest")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "ثبت درخواست تسویه برات")
    public ResponseEntity<BaseResponse<BigDecimal>> setSettelRequest(
            @Valid @RequestBody SetSettelRequestDTO setSettelRequestDTO,
            HttpServletRequest request) {
        try {
            String currentUserRole = securityContextUtil.getCurrentUserRole(request);

            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                log.warn("Invalid or null role: {}", currentUserRole);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(), INVALID_ROLE_TOKEN.getCode()));
            }

            if (isBranchContextInvalid(role, request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            BigDecimal settlementId = branchService.setSettelRequest(setSettelRequestDTO)
                    .getFinancingSettelmentsId();

            return ResponseEntity.ok(BaseResponse.success("درخواست تسویه با موفقیت ثبت شد", settlementId));
        } catch (DataIntegrityViolationException e) {
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error(DUPLICATE_RECORD.getMessage(),DUPLICATE_RECORD.getCode()));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error setting settle request", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to set settle request: " + e.getMessage()));
        }
    }

    @PostMapping("/insertSettelment")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "ثبت تسویه در SETTELMENTS و به‌روزرسانی وضعیت درخواست مالی")
    public ResponseEntity<BaseResponse<BigDecimal>> insertSettelment(
            @Valid @RequestBody InsertSettelmentRequestDTO insertSettelmentRequestDTO,
            HttpServletRequest request) {
        try {
            String currentUserRole = securityContextUtil.getCurrentUserRole(request);

            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                log.warn("Invalid or null role: {}", currentUserRole);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(), INVALID_ROLE_TOKEN.getCode()));
            }

            if (isBranchContextInvalid(role, request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            BigDecimal settelmentsId = branchService.insertSettelment(insertSettelmentRequestDTO)
                    .getSettelmentsId();

            return ResponseEntity.ok(BaseResponse.success("تسویه با موفقیت ثبت شد", settelmentsId));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error inserting settelment", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to insert settelment: " + e.getMessage()));
        }
    }

    @PostMapping("/insertRepayment")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "ثبت بازپرداخت برات الکترونیک در REPAYMENTS")
    public ResponseEntity<BaseResponse<BigDecimal>> insertRepayment(
            @Valid @RequestBody InsertRepaymentRequestDTO insertRepaymentRequestDTO,
            HttpServletRequest request) {
        try {
            String currentUserRole = securityContextUtil.getCurrentUserRole(request);

            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                log.warn("Invalid or null role: {}", currentUserRole);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(), INVALID_ROLE_TOKEN.getCode()));
            }

            if (isBranchContextInvalid(role, request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            BigDecimal repaymentsId = branchService.insertRepayment(insertRepaymentRequestDTO)
                    .getRepaymentsId();

            return ResponseEntity.ok(BaseResponse.success("بازپرداخت با موفقیت ثبت شد", repaymentsId));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error inserting repayment", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to insert repayment: " + e.getMessage()));
        }
    }

    private boolean isBranchContextInvalid(Role role, HttpServletRequest request) {
        return role == Role.BRANCH && !securityContextUtil.hasValidBranchContext(request);
    }

}

