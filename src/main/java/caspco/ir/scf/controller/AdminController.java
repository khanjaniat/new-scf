package caspco.ir.scf.controller;

import caspco.ir.scf.dto.*;
import caspco.ir.scf.model.CreditType;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.service.AdminBranchService;
import caspco.ir.scf.service.AdminBranchUserService;
import caspco.ir.scf.service.AdminProviderBranchAccountService;
import caspco.ir.scf.service.AdminScfParamService;
import caspco.ir.scf.service.AdminWorkflowStepService;
import caspco.ir.scf.service.WorkflowConfigService;
import caspco.ir.scf.util.SecurityContextUtil;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

import static caspco.ir.scf.exception.ErrorCode.*;

@RestController
@RequestMapping("/api/admin/v1/branch")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin("*")
@Validated
public class AdminController {

    private final AdminBranchService adminBranchService;
    private final AdminBranchUserService adminBranchUserService;
    private final AdminProviderBranchAccountService adminProviderBranchAccountService;
    private final WorkflowConfigService workflowConfigService;
    private final AdminWorkflowStepService adminWorkflowStepService;
    private final AdminScfParamService adminScfParamService;
    private final SecurityContextUtil securityContextUtil;


    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "دریافت لیست تمام شعب")
    public ResponseEntity<BaseResponse<List<ProviderBranchResponseDTO>>> getAllBranches(
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (!securityContextUtil.hasValidAdminContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            log.info("Getting all branches - userId: {}, role: {}", userId, userRole);

            List<ProviderBranchResponseDTO> branches = adminBranchService.getAllBranches();

            return ResponseEntity.ok(BaseResponse.success("لیست شعب با موفقیت دریافت شد", branches));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting all branches", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت لیست تمام شعب"));
        }
    }

    @GetMapping("/creditTypes")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "دریافت انواع اعتبار فعال (وضعیت ۱)")
    public ResponseEntity<BaseResponse<List<CreditType>>> getActiveCreditTypes(HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (!securityContextUtil.hasValidAdminContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }
            log.info("Getting active credit types - userId: {}", userId);
            List<CreditType> creditTypes = adminBranchService.getCreditTypesWithStatusActive();
            return ResponseEntity.ok(BaseResponse.success("لیست انواع اعتبار با موفقیت دریافت شد", creditTypes));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting active credit types", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت انواع اعتبار"));
        }
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "افزودن یا بروزرسانی شعبه (اگر کد شعبه موجود باشد به‌روزرسانی می‌شود)")
    public ResponseEntity<BaseResponse<ProviderBranchResponseDTO>> addBranch(
            @Valid @RequestBody ProviderBranchRequestDTO requestDTO,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (!securityContextUtil.hasValidAdminContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error("Company ID not found in token", INVALID_TOKEN.getCode()));
            }

            log.info("Adding or updating branch - userId: {}, role: {}, companyId: {}, branchCode: {}", 
                    userId, userRole, companyId, requestDTO.getBranchCode());

            ProviderBranchResponseDTO result = adminBranchService.addBranch(requestDTO, BigDecimal.valueOf(companyId));
            
            return ResponseEntity.ok(BaseResponse.success("شعبه با موفقیت ذخیره شد", result));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error adding/updating branch", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در افزودن یا بروزرسانی شعبه"));
        }
    }

    @PostMapping("/createUser")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "ایجاد کاربر شعبه (بانک) برای شرکت تامین‌کننده")
    public ResponseEntity<BaseResponse<BranchUserCreatedResponseDTO>> createBranchUser(
            @Valid @RequestBody CreateBranchUserRequest requestDTO,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (!securityContextUtil.hasValidAdminContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }
            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error("Company ID not found in token", INVALID_TOKEN.getCode()));
            }

            log.info("Creating branch user - adminUserId: {}, companyId: {}, username: {}",
                    userId, companyId, requestDTO.getUsername());

            BranchUserCreatedResponseDTO created = adminBranchUserService.createBranchUser(
                    requestDTO, BigDecimal.valueOf(companyId));
            return ResponseEntity.ok(BaseResponse.success("کاربر شعبه با موفقیت ایجاد شد", created));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error creating branch user", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ایجاد کاربر شعبه",BRANCH_USER_CREATION_FAILED.getCode()));
        }
    }

    @PostMapping("/disableBranchUser/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "غیرفعال کردن کاربر شعبه (بانک) با شناسه کاربر")
    public ResponseEntity<BaseResponse<Void>> disableBranchUser(
            @PathVariable BigDecimal userId,
            HttpServletRequest request) {
        try {
            Long adminUserId = securityContextUtil.getCurrentUserId(request);
            if (!securityContextUtil.hasValidAdminContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }
            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error("Company ID not found in token", INVALID_TOKEN.getCode()));
            }

            log.info("Disabling branch user - adminUserId: {}, targetUserId: {}, companyId: {}",
                    adminUserId, userId, companyId);

            adminBranchUserService.disableBranchUser(userId, BigDecimal.valueOf(companyId));
            return ResponseEntity.ok(BaseResponse.success("کاربر شعبه با موفقیت غیرفعال شد", null));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error disabling branch user userId: {}", userId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در غیرفعال کردن کاربر شعبه",BRANCH_USER_DEACTIVATION_FAILED.getCode()));
        }
    }

    @PostMapping("/account")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "افزودن یا بروزرسانی حساب شعبه تامین‌کننده")
    public ResponseEntity<BaseResponse<ProviderBranchAccountResponseDTO>> addProviderBranchAccount(
            @Valid @RequestBody ProviderBranchAccountRequestDTO requestDTO,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (!securityContextUtil.hasValidAdminContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            log.info("Adding provider branch account - userId: {}, providerBranchId: {}, creditType: {}",
                    userId, requestDTO.getProviderBranchId(), requestDTO.getCreditType());

            ProviderBranchAccountResponseDTO result = adminProviderBranchAccountService.addProviderBranchAccount(requestDTO);
            return ResponseEntity.ok(BaseResponse.success("حساب شعبه با موفقیت ذخیره شد", result));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error adding provider branch account", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ذخیره حساب شعبه"));
        }
    }


    @GetMapping("/disable/{branchId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "غیرفعال کردن شعبه")
    public ResponseEntity<BaseResponse<ProviderBranchResponseDTO>> disableBranch(
            @PathVariable BigDecimal branchId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (!securityContextUtil.hasValidAdminContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            log.info("Disabling branch - userId: {}, role: {}, branchbranchId: {}",
                    userId, userRole, branchId);

            ProviderBranchResponseDTO disabledBranch = adminBranchService.disableBranch(branchId);

            return ResponseEntity.ok(BaseResponse.success("شعبه با موفقیت غیرفعال شد", disabledBranch));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error disabling branch", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در غیر فعال کردن شعبه"));
        }
    }


    @GetMapping("/workflowConfig")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "دریافت پیکربندی گردش کار شعبه")
    public ResponseEntity<BaseResponse<List<WorkflowConfigResponseDTO>>> getWorkflowConfigsByBranch(
            @RequestParam BigDecimal providerBranchId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (!securityContextUtil.hasValidAdminContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }
            log.info("Getting WorkflowConfigs for branch - userId: {}, providerBranchId: {}", userId, providerBranchId);
            List<WorkflowConfigResponseDTO> results = workflowConfigService.getWorkflowConfigsByBranch(providerBranchId);
            return ResponseEntity.ok(BaseResponse.success("پیکربندی گردش کار با موفقیت دریافت شد", results));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting WorkflowConfigs by branch", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت پیکربندی گردش کار"));
        }
    }


    @PostMapping("/workflowConfig")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "ایجاد و ویرایش پیکربندی گردش کار شعبه")
    public ResponseEntity<BaseResponse<WorkflowConfigResponseDTO>> createWorkflowConfig(
            @Valid @RequestBody BranchAddWorkflowConfigRequestDTO requestDTO,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (!securityContextUtil.hasValidAdminContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }
            log.info("Creating WorkflowConfig - userId: {}, providerBranchId: {}", userId, requestDTO.getProviderBranchId());
            WorkflowConfigResponseDTO result = workflowConfigService.createWorkflowConfig(requestDTO);
            return ResponseEntity.ok(BaseResponse.success("پیکربندی گردش کار با موفقیت ایجاد شد", result));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error creating WorkflowConfig", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ایجاد پیکربندی گردش کار"));
        }
    }


    @GetMapping("/getProviderUser")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "دریافت لیست کاربران تامین کنندگان")
    public ResponseEntity<BaseResponse<List<?>>> getProviderUser(
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (!securityContextUtil.hasValidAdminContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }
            log.info("Getting getProviderUser for branch - userId: {}", userId);
            List<Object> providerUser = adminBranchService.getProviderUser();
            return ResponseEntity.ok(BaseResponse.success("لیست کاربران تامین کنندگان با موفقت دریافت شد", providerUser));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting WorkflowConfigs by branch", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت پیکربندی گردش کار"));
        }
    }

    @GetMapping("/workflowStep")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "دریافت مراحل گردش کار بر اساس نوع اعتبار")
    public ResponseEntity<BaseResponse<List<WorkflowStepResponseDTO>>> getWorkflowStepsByCreditType(
            @RequestParam BigDecimal creditTypeId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (!securityContextUtil.hasValidAdminContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }
            log.info("Getting workflow steps - userId: {}, creditTypeId: {}", userId, creditTypeId);
            List<WorkflowStepResponseDTO> steps =
                    adminWorkflowStepService.getWorkflowStepsByCreditTypeId(creditTypeId);
            return ResponseEntity.ok(BaseResponse.success("مراحل گردش کار با موفقیت دریافت شد", steps));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting workflow steps by creditTypeId: {}", creditTypeId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت مراحل گردش کار"));
        }
    }

    @PostMapping("/workflowStep")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "ویرایش مراحل گردش کار (نام مرحله، نام برای کاربر، توضیحات تایید)")
    public ResponseEntity<BaseResponse<List<WorkflowStepResponseDTO>>> updateWorkflowSteps(
            @Valid @RequestBody List<@Valid WorkflowStepUpdateRequestDTO> requestDTO,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (!securityContextUtil.hasValidAdminContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }
            if (requestDTO == null || requestDTO.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(BaseResponse.error("لیست مراحل گردش کار خالی است", VALIDATION_FAILED.getCode()));
            }
            log.info("Updating workflow steps - userId: {}, count: {}", userId, requestDTO.size());
            List<WorkflowStepResponseDTO> updated = adminWorkflowStepService.updateWorkflowSteps(requestDTO);

            return ResponseEntity.ok(BaseResponse.success("مراحل گردش کار با موفقیت بروزرسانی شد", updated));

        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error updating workflow steps", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در بروزرسانی مراحل گردش کار"));
        }
    }

    @GetMapping("/scfParam")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "دریافت پارامترهای SCF (به‌جز پارامترهای مرتبط با مراحل گردش کار)")
    public ResponseEntity<BaseResponse<List<ScfParamResponseDTO>>> getScfParams(HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (!securityContextUtil.hasValidAdminContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }
            log.info("Getting SCF params excluding workflow steps - userId: {}", userId);
            List<ScfParamResponseDTO> params = adminScfParamService.getParamsExcludingWorkflowSteps();
            return ResponseEntity.ok(BaseResponse.success("لیست پارامترهای SCF با موفقیت دریافت شد", params));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting SCF params", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت پارامترهای SCF"));
        }
    }

    @PostMapping("/scfParam")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "ویرایش پارامتر SCF (مقدار، وضعیت فعال بودن، توضیحات)")
    public ResponseEntity<BaseResponse<ScfParamResponseDTO>> updateScfParam(
            @Valid @RequestBody ScfParamUpdateRequestDTO requestDTO,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (!securityContextUtil.hasValidAdminContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }
            log.info("Updating SCF param - userId: {}, scfParamId: {}", userId, requestDTO.getId());
            ScfParamResponseDTO updated = adminScfParamService.updateParam(requestDTO);
            return ResponseEntity.ok(BaseResponse.success("پارامتر  با موفقیت بروزرسانی شد", updated));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error updating SCF param scfParamId: {}", requestDTO.getId(), e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در بروزرسانی پارامتر "));
        }
    }

    @GetMapping("/scfParam/workflowStep")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "دریافت پارامترهای پیامکی مراحل گردش کار بر اساس نوع اعتبار")
    public ResponseEntity<BaseResponse<List<WorkflowStepScfParamResponseDTO>>> getWorkflowStepScfParams(
            @RequestParam BigDecimal creditTypeId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (!securityContextUtil.hasValidAdminContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }
            log.info("Getting workflow-step SCF params - userId: {}, creditTypeId: {}", userId, creditTypeId);
            List<WorkflowStepScfParamResponseDTO> params =
                    adminScfParamService.getWorkflowStepParamsByCreditType(creditTypeId);
            return ResponseEntity.ok(BaseResponse.success(
                    "لیست پارامترهای مرتبط با مراحل گردش کار با موفقیت دریافت شد", params));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting workflow-step SCF params creditTypeId: {}", creditTypeId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت پارامترهای مرتبط با مراحل گردش کار"));
        }
    }

    @PostMapping("/scfParam/workflowStep")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "افزودن یا ویرایش پارامتر پیامکی مرحله گردش کار")
    public ResponseEntity<BaseResponse<WorkflowStepScfParamResponseDTO>> upsertWorkflowStepScfParam(
            @Valid @RequestBody WorkflowStepScfParamUpsertRequestDTO requestDTO,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (!securityContextUtil.hasValidAdminContext(request)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }
            log.info("Upserting workflow-step SCF param - userId: {}, workflowStepId: {}",
                    userId, requestDTO.getWorkflowStepId());
            WorkflowStepScfParamResponseDTO result = adminScfParamService.upsertWorkflowStepParam(requestDTO);
            return ResponseEntity.ok(BaseResponse.success("پارامتر  با موفقیت ذخیره شد", result));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error upserting workflow-step SCF param workflowStepId: {}",
                    requestDTO.getWorkflowStepId(), e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ذخیره پارامتر "));
        }
    }

//    @PostMapping("/changePassword")
//    @PreAuthorize("hasAnyRole('ADMIN','BRANCH','BRANCHM','BRANCHH')")
//    @Operation(summary = "تغییر رمز عبور کاربر توسط ادمین")
//    public ResponseEntity<BaseResponse<Void>> changeUserPassword(
//            @Valid @RequestBody AdminChangeUserPasswordRequest requestDTO,
//            HttpServletRequest request) {
//        try {
//            Long userId = securityContextUtil.getCurrentUserId(request);
//            String userRole = securityContextUtil.getCurrentUserRole(request);
//            if (!securityContextUtil.hasValidAdminContext(request)) {
//                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
//                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
//            }
//            Long companyId = securityContextUtil.getCurrentCompanyId(request);
//            if (companyId == null) {
//                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
//                        .body(BaseResponse.error("Company ID not found in token", INVALID_TOKEN.getCode()));
//            }
//
//            adminBranchUserService.changeUserPassword(
//                    requestDTO.getUserId(),
//                    requestDTO.getNewPassword(),
//                    BigDecimal.valueOf(companyId), userRole);
//
//            return ResponseEntity.ok(BaseResponse.success("رمز عبور کاربر با موفقیت تغییر کرد", null));
//        } catch (BaseException e) {
//            throw e;
//        } catch (Exception e) {
//            log.error("Error changing user password", e);
//            return ResponseEntity.badRequest()
//                    .body(BaseResponse.error("خطا در تغییر رمز عبور کاربر"));
//        }
//    }

}
