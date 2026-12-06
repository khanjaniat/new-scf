package caspco.ir.scf.controller;

import caspco.ir.scf.dto.*;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.model.WorkflowStep;
import caspco.ir.scf.model.WorkflowHistory;
import caspco.ir.scf.model.WorkflowState;
import caspco.ir.scf.model.FinancingRequests;
import caspco.ir.scf.service.WorkflowService;
import caspco.ir.scf.util.SecurityContextUtil;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static caspco.ir.scf.exception.ErrorCode.*;

/**
 * Controller for workflow operations
 * All authenticated users can access workflow endpoints
 */
@RestController
@RequestMapping("/api/workflow/v1")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin("*")
public class WorkflowController {

    private final WorkflowService workflowService;
    private final SecurityContextUtil securityContextUtil;

    /**
     * Process workflow action for users (NEXT, CANCEL, REJECT, BACK)
     * Available to authenticated users - permissions are checked in service layer
     * Does not support EDIT action (only branches can edit)
     */
    @PostMapping("/action/user")
    @PreAuthorize("hasAnyRole('USER','BRANCH','BRANCHM','BRANCHH')")
    @Operation(summary = "انجام عملیات روی درخواست مالی توسط کاربر (تایید، رد، لغو)")
    public ResponseEntity<BaseResponse<?>> processWorkflowActionForUser(
            @Valid @RequestBody WorkflowActionUserDTO actionDTO,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
         //TODO lotus
//                userId=0L;
            }

            // Default role if not found
            if (userRole == null) {
                userRole = "USER";
            }

            // Validate that user is not trying to use EDIT action
            if ("EDIT".equalsIgnoreCase(actionDTO.getActionType())) {
                return ResponseEntity.badRequest()
                        .body(BaseResponse.error("عملیات EDIT فقط برای شعب قابل استفاده است",
                                400));
            }

            WorkflowState workflowState = workflowService.processAction(
                    actionDTO.getFinancingRequestsId(),
                    actionDTO.getActionType(),
                    userRole,
                    BigDecimal.valueOf(userId),
                    actionDTO.getComments(),
                    null, // newAmount - not available for users
                    null  // newDueDate - not available for users
                    , null
            );

            return ResponseEntity.ok(BaseResponse.success("عملیات با موفقیت انجام شد", workflowState));

        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error processing workflow action for user", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ثبت عملیات روی درخواست مالی توسط کاربر", FNC_REQUEST_OPS_BY_USER_FAILED.getCode()));
        }
    }

    /**
     * Process workflow action for branches (NEXT, CANCEL, REJECT, EDIT, BACK)
     * Available to authenticated branches - permissions are checked in service layer
     * Supports EDIT action with newAmount and newDueDate
     */
    @PostMapping("/action/branch")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH')")
    @Operation(summary = "انجام عملیات روی درخواست مالی توسط شعبه (تایید، رد، ویرایش، لغو)")
    public ResponseEntity<BaseResponse<?>> processWorkflowActionForBranch(
            @Valid @RequestBody WorkflowActionBranchDTO actionDTO,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (userId == null) {
                Long branchId = securityContextUtil.getCurrentBranchId(request);
                if (branchId != null) {
                    userId = branchId;
                } else {
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                            .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
                }
            }

            // Default role if not found
            if (userRole == null) {
                return ResponseEntity.badRequest()
                        .body(BaseResponse.error("نقش کاربر معتبر نیستو نمی تواند خالی باشذ"));
            }

            WorkflowState workflowState = workflowService.processAction(
                    actionDTO.getFinancingRequestsId(),
                    actionDTO.getActionType(),
                    userRole,
                    BigDecimal.valueOf(userId),
                    actionDTO.getComments(),
                    actionDTO.getGaranteeAmount(),   // Available for branches
                    actionDTO.getGaranteeNo()   // Available for branches
                    , null
            );

            return ResponseEntity.ok(BaseResponse.success("عملیات با موفقیت انجام شد", workflowState));

        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error processing workflow action for branch", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ثبت عملیات روی درخواست مالی توسط شعبه",FNC_REQUEST_OPS_BY_BRANCH_FAILED.getCode()));
        }
    }


    @PostMapping("/action/discount")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH')")
    @Operation(summary = "انجام عملیات روی درخواست مالی توسط شعبه (تایید، رد، ویرایش، لغو)")
    public ResponseEntity<BaseResponse<?>> processWorkflowActionFordiscount(
            @Valid @RequestBody WorkflowActionDiscountDTO actionDTO,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            //TODO userid if null
            if (userId == null) {
                Long branchId = securityContextUtil.getCurrentBranchId(request);
                if (branchId != null) {
                    userId = branchId;
                } else {
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                            .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
                }
            }

            // Default role if not found
            if (userRole == null) {
                return ResponseEntity.badRequest()
                        .body(BaseResponse.error("نقش کاربر معتبر نیستو نمی تواند خالی باشذ"));
            }

            WorkflowState workflowState = workflowService.processAction(
                    actionDTO.getFinancingRequestsId(),
                    actionDTO.getActionType(),
                    userRole,
                    BigDecimal.valueOf(userId),
                    actionDTO.getComments(),
                    null,   // Available for branches
                    null,   // Available for branches
                    actionDTO.getNewAmount()

            );

            return ResponseEntity.ok(BaseResponse.success("عملیات با موفقیت انجام شد", workflowState));

        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error processing workflow action for branch", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ثبت عملیات روی درخواست مالی توسط شعبه",FNC_REQUEST_OPS_BY_BRANCH_FAILED.getCode()));
        }
    }

    @PostMapping("/action/discountSettlement")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH')")
    @Operation(summary = "انجام عملیات  درخواست تسویه تنزیل")
    public ResponseEntity<BaseResponse<?>> processDiscountSettlement(
            @Valid @RequestBody DiscountSettlementDTO actionDTO,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            Long branchId = securityContextUtil.getCurrentBranchId(request);

            if (userId == null) {
                if (branchId != null) {
                    userId = branchId;
                } else {
                    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                            .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
                }
            }

            // Default role if not found
            if (userRole == null) {
                return ResponseEntity.badRequest()
                        .body(BaseResponse.error("نقش کاربر معتبر نیستو نمی تواند خالی باشذ"));
            }

            FinancingRequests financingRequest = workflowService.processDiscountSettlement(
                    actionDTO,
                    BigDecimal.valueOf(userId),
                    branchId);

            return ResponseEntity.ok(BaseResponse.success("عملیات با موفقیت انجام شد", financingRequest));

        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error processing workflow action for branch", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ثبت عملیات روی درخواست مالی توسط شعبه",FNC_REQUEST_OPS_BY_BRANCH_FAILED.getCode()));
        }
    }

    @GetMapping("/request/{financingRequestsId}/steps")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "دریافت مراحل گردش کار درخواست با وضعیت و مدت زمان")
    public ResponseEntity<BaseResponse<?>> getRequestWorkflowSteps(
            @PathVariable BigDecimal financingRequestsId) {
        try {
            List<WorkflowStepWithTimelineDTO> steps = workflowService.getRequestWorkflowStepsWithTimeline(financingRequestsId);
            return ResponseEntity.ok(BaseResponse.success("مراحل گردش کار درخواست", steps));

        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting request workflow steps", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت مراحل گردش کار"));
        }
    }


    @GetMapping("/steps/bank")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت مراحل تایید بانکی برای شعبه")
    public ResponseEntity<BaseResponse<?>> getBankApprovalSteps(
            @RequestParam BigDecimal branchId,
            @RequestParam(required = false) BigDecimal creditTypeId) {
        try {
            List<WorkflowStep> steps = workflowService.getBankApprovalSteps(branchId, creditTypeId);
            List<WorkflowStepResponseDTO> dtos = steps.stream()
                    .map(s -> WorkflowStepResponseDTO.builder()
                            .workflowStepId(s.getWorkflowStepId())
                            .stepCode(s.getStepCode())
                            .stepName(s.getStepName())
                            .stepNameForUser(s.getStepNameForUser())
                            .confirmComments(s.getConfirmComments())
                            .stepOrder(s.getStepOrder())
                            .actorType(s.getActorType())
                            .creditTypeId(s.getCreditTypeId())
                            .allowedRoles(s.getAllowedRoles())
                            .isConfirmComments(s.getIsConfirmComments() == 1 ? true : false)
                            .allowedActions(s.getAllowedActions())
                            .build())
                    .toList();
            return ResponseEntity.ok(BaseResponse.success("لیست مراحل گردش کار", dtos));

        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting bank approval steps", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت مراحل تایید", APPROVAL_STEPS_FAILED.getCode()));
        }
    }


    @GetMapping("/state/{financingRequestsId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "دریافت وضعیت فعلی درخواست مالی")
    public ResponseEntity<BaseResponse<?>> getWorkflowState(
            @PathVariable BigDecimal financingRequestsId) {
        try {
            Optional<WorkflowState> stateOpt = workflowService.getCurrentState(financingRequestsId);
            if (stateOpt.isPresent()) {
                return ResponseEntity.ok(BaseResponse.success("وضعیت درخواست", stateOpt.get()));
            } else {
                return ResponseEntity.ok(BaseResponse.error("وضعیت درخواست یافت نشد", USER_NOT_FOUND.getCode()));
            }

        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting workflow state", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت وضعیت فعلی درخواست مالی"));
        }
    }


    @GetMapping("/history/{financingRequestsId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "دریافت تاریخچه تغییرات درخواست مالی")
    public ResponseEntity<BaseResponse<?>> getWorkflowHistory(
            @PathVariable BigDecimal financingRequestsId) {
        try {
            List<WorkflowHistory> history = workflowService.getWorkflowHistory(financingRequestsId);
            return ResponseEntity.ok(BaseResponse.success("تاریخچه تغییرات", history));

        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting workflow history", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت تاریخچه تغییرات درخواست مالی"));
        }
    }
}

