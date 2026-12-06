package caspco.ir.scf.service;

import caspco.ir.scf.dto.DiscountSettlementDTO;
import caspco.ir.scf.dto.PendingFinancingRequestDTO;
import caspco.ir.scf.dto.WorkflowStepWithTimelineDTO;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.model.*;
import caspco.ir.scf.repository.*;
import caspco.ir.scf.util.OracleDateConverter;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static caspco.ir.scf.exception.ErrorCode.*;
import static caspco.ir.scf.exception.ExceptionLog.fmt;


@Service
@RequiredArgsConstructor
@Slf4j
public class WorkflowService {

    private final WorkflowStepRepository workflowStepRepository;
    private final WorkflowStateRepository workflowStateRepository;
    private final WorkflowTransitionRepository workflowTransitionRepository;
    private final WorkflowConfigRepository workflowConfigRepository;
    private final WorkflowHistoryRepository workflowHistoryRepository;
    private final FinancingRequestsRepository financingRequestsRepository;
    private final OracleDateConverter oracleDateConverter;
    private final NotificationService notificationService;


    private static final Set<String> TERMINAL_STEP_CODES = Set.of(
            "COMPLETED",
            "DISCOUNT_COMPLETED",
            "GAM_COMPLETED",
            "TRANSFER_COMPLETED"
    );


    @Transactional
    public WorkflowState initializeWorkflowTransfer(BigDecimal financingRequestsId, BigDecimal buyerUserId) {
        // Get financing request to determine credit type
        FinancingRequests financingRequest = financingRequestsRepository.findById(financingRequestsId)
                .orElseThrow(() -> new BaseException("اطلاعات درخواست مالی یافت نشد", INVALID_REQUEST.getCode(),
                        fmt("initializeWorkflowDiscount financingRequestsId=%s buyerUserId=%s", financingRequestsId, buyerUserId)));

        // Get credit type from CreditAccounts
        final BigDecimal creditTypeId;
        if (financingRequest.getCreditAccounts() != null &&
                financingRequest.getCreditAccounts().getCreditType() != null) {
            creditTypeId = financingRequest.getCreditType();
        } else {
            creditTypeId = null;
        }

        // Get initial step: BUYER_REGISTER (filtered by credit type if available)
        WorkflowStep initialStep;
        if (creditTypeId != null) {
            initialStep = workflowStepRepository.findByStepCodeAndCreditType("TRANSFER_REGISTER", creditTypeId)
                    .orElseThrow(() -> new BaseException(
                            String.format("فرایند گردش برای درخواست یافت نشد : %s", creditTypeId),
                            INVALID_REQUEST.getCode(),
                            fmt("initializeWorkflowDiscount step=TRANSFER_REGISTER creditTypeId=%s financingRequestsId=%s",
                                    creditTypeId, financingRequestsId)));
        } else {
            // Fallback to generic step if credit type not found
            initialStep = workflowStepRepository.findByStepCode("TRANSFER_REGISTER")
                    .orElseThrow(() -> new BaseException("فرایند گردش وجود ندارد", INVALID_REQUEST.getCode(),
                            fmt("initializeWorkflowDiscount step=TRANSFER_REGISTER generic financingRequestsId=%s", financingRequestsId)));
        }

        // Create workflow state for BUYER_REGISTER step
        // Buyer registration is auto-confirmed by system, so we mark it as COMPLETED immediately
        WorkflowState workflowState = WorkflowState.builder()
                .financingRequestsId(financingRequestsId)
                .currentStepId(initialStep.getWorkflowStepId())
                .assignedToUserId(buyerUserId)
                .status("COMPLETED") // Buyer registration is auto-confirmed by system
                .createDate(LocalDateTime.now())
                .modifyDate(LocalDateTime.now())
                .completedDate(LocalDateTime.now()) // Auto-completed immediately
                .build();

        workflowState = workflowStateRepository.save(workflowState);

        // Update financing request status
        updateFinancingRequestStatus(financingRequestsId, initialStep);

        // Record history for buyer registration (auto-confirmed)
        recordHistory(financingRequestsId, null, initialStep.getWorkflowStepId(), buyerUserId,
                "AUTO_CONFIRM", "ثبت درخواست توسط دارنده برات و تایید سیستمی درخواست");

        // Automatically transition to SELLER_ACCEPT step (requires seller confirmation)
        try {
            // Get SELLER_ACCEPT step
            WorkflowStep sellerAcceptStep;
            if (creditTypeId != null) {
                sellerAcceptStep = workflowStepRepository.findByStepCodeAndCreditType("TRANSFER_SELLER_ACCEPT", creditTypeId)
                        .orElseThrow(() -> new BaseException(
                                String.format("فرایند گردش برای درخواست یافت نشد : %s", creditTypeId),
                                INVALID_REQUEST.getCode(),
                                fmt("initializeWorkflowDiscount step=TRANSFER_SELLER_ACCEPT creditTypeId=%s financingRequestsId=%s",
                                        creditTypeId, financingRequestsId)));
            } else {
                sellerAcceptStep = workflowStepRepository.findByStepCode("TRANSFER_SELLER_ACCEPT")
                        .orElseThrow(() -> new BaseException("فرایند گردش وجود ندارد", INVALID_REQUEST.getCode(),
                                fmt("initializeWorkflowDiscount step=TRANSFER_SELLER_ACCEPT generic financingRequestsId=%s",
                                        financingRequestsId)));
            }

            // Check if transition exists from BUYER_REGISTER to SELLER_ACCEPT
            Optional<WorkflowTransition> transitionOpt = workflowTransitionRepository
                    .findActiveTransition(initialStep.getWorkflowStepId(), sellerAcceptStep.getWorkflowStepId());

            if (transitionOpt.isPresent()) {
                // Transition to SELLER_ACCEPT step
                BigDecimal oldStepId = workflowState.getCurrentStepId();
                workflowState.setCurrentStepId(sellerAcceptStep.getWorkflowStepId());
                workflowState.setStatus("PENDING"); // Waiting for seller confirmation
                workflowState.setCompletedDate(null); // Reset completed date for new step
                workflowState.setModifyDate(LocalDateTime.now());

                // Assign to seller (based on actor type)
                assignToActor(workflowState, sellerAcceptStep);

                workflowStateRepository.save(workflowState);

                // Update financing request status based on seller accept step
                updateFinancingRequestStatus(financingRequestsId, sellerAcceptStep);

                // Record history for transition to seller accept
                recordHistory(financingRequestsId, oldStepId, sellerAcceptStep.getWorkflowStepId(), buyerUserId,
                        "AUTO_TRANSITION",
                        "ثبت درخواست توسط خریدار انجام شد و منتظر تایید فروشده میباشد");

                notifySellerOnStepEntry(financingRequestsId, sellerAcceptStep);

                log.info("Workflow initialized and auto-transitioned: FinancingRequestsId: {}, From: {}, To: {}",
                        financingRequestsId, initialStep.getStepCode(), sellerAcceptStep.getStepCode());
            } else {
                log.warn("No transition found from BUYER_REGISTER to SELLER_ACCEPT for FinancingRequestsId: {}",
                        financingRequestsId);
            }
        } catch (Exception e) {
            log.error("Error auto-transitioning to SELLER_ACCEPT for FinancingRequestsId: {}",
                    financingRequestsId, e);
            // Continue with BUYER_REGISTER step if transition fails
        }

        return workflowState;
    }


    @Transactional
    public WorkflowState initializeWorkflowDiscount(BigDecimal financingRequestsId, BigDecimal buyerUserId) {
        // Get financing request to determine credit type
        FinancingRequests financingRequest = financingRequestsRepository.findById(financingRequestsId)
                .orElseThrow(() -> new BaseException("اطلاعات درخواست مالی یافت نشد", INVALID_REQUEST.getCode(),
                        fmt("initializeWorkflowDiscount financingRequestsId=%s buyerUserId=%s", financingRequestsId, buyerUserId)));

        // Get credit type from CreditAccounts
        final BigDecimal creditTypeId;
        if (financingRequest.getCreditAccounts() != null &&
                financingRequest.getCreditAccounts().getCreditType() != null) {
            creditTypeId = financingRequest.getCreditType();
        } else {
            creditTypeId = null;
        }

        // Get initial step: BUYER_REGISTER (filtered by credit type if available)
        WorkflowStep initialStep;
        if (creditTypeId != null) {
            initialStep = workflowStepRepository.findByStepCodeAndCreditType("DISCOUNT_REGISTER", creditTypeId)
                    .orElseThrow(() -> new BaseException(
                            String.format("فرایند گردش برای درخواست یافت نشد : %s", creditTypeId),
                            INVALID_REQUEST.getCode(),
                            fmt("initializeWorkflowDiscount step=DISCOUNT_REGISTER creditTypeId=%s financingRequestsId=%s",
                                    creditTypeId, financingRequestsId)));
        } else {
            // Fallback to generic step if credit type not found
            initialStep = workflowStepRepository.findByStepCode("DISCOUNT_REGISTER")
                    .orElseThrow(() -> new BaseException("فرایند گردش وجود ندارد", INVALID_REQUEST.getCode(),
                            fmt("initializeWorkflowDiscount step=DISCOUNT_REGISTER generic financingRequestsId=%s", financingRequestsId)));
        }

        // Create workflow state for BUYER_REGISTER step
        // Buyer registration is auto-confirmed by system, so we mark it as COMPLETED immediately
        WorkflowState workflowState = WorkflowState.builder()
                .financingRequestsId(financingRequestsId)
                .currentStepId(initialStep.getWorkflowStepId())
                .assignedToUserId(buyerUserId)
                .status("COMPLETED") // Buyer registration is auto-confirmed by system
                .createDate(LocalDateTime.now())
                .modifyDate(LocalDateTime.now())
                .completedDate(LocalDateTime.now()) // Auto-completed immediately
                .build();

        workflowState = workflowStateRepository.save(workflowState);

        // Update financing request status
        updateFinancingRequestStatus(financingRequestsId, initialStep);

        // Record history for buyer registration (auto-confirmed)
        recordHistory(financingRequestsId, null, initialStep.getWorkflowStepId(), buyerUserId,
                "AUTO_CONFIRM", "ثبت درخواست توسط دارنده برات و تایید سیستمی درخواست");

        // Automatically transition via configured workflow transitions (e.g. DISCOUNT_REGISTER → BANK_CHECK_21)
        try {
            List<WorkflowTransition> transitions = workflowTransitionRepository
                    .findActiveTransitionsFromStep(initialStep.getWorkflowStepId());

            if (!transitions.isEmpty()) {
                WorkflowConfig config = resolveWorkflowConfig(financingRequestsId);
                WorkflowTransition transition = selectApplicableTransition(transitions, "NEXT", config);
                WorkflowStep nextStep = workflowStepRepository.findById(transition.getToStepId())
                        .orElseThrow(() -> new BaseException("فرایند گردش بعدی وجود ندارد", INVALID_REQUEST.getCode(),
                                fmt("initializeWorkflowDiscount toStepId=%s financingRequestsId=%s",
                                        transition.getToStepId(), financingRequestsId)));

                BigDecimal oldStepId = workflowState.getCurrentStepId();
                workflowState.setCurrentStepId(nextStep.getWorkflowStepId());
                workflowState.setStatus("PENDING");
                workflowState.setCompletedDate(null);
                workflowState.setModifyDate(LocalDateTime.now());

                assignToActor(workflowState, nextStep);

                workflowStateRepository.save(workflowState);

                updateFinancingRequestStatus(financingRequestsId, nextStep);

                recordHistory(financingRequestsId, oldStepId, nextStep.getWorkflowStepId(), buyerUserId,
                        "AUTO_TRANSITION",
                        "ثبت درخواست توسط دارنده برات و انتقال به مرحله بعد");

                notifySellerOnStepEntry(financingRequestsId, nextStep);

                log.info("Workflow initialized and auto-transitioned: FinancingRequestsId: {}, From: {}, To: {}",
                        financingRequestsId, initialStep.getStepCode(), nextStep.getStepCode());
            } else {
                log.warn("No transitions found from DISCOUNT_REGISTER for FinancingRequestsId: {}",
                        financingRequestsId);
            }
        } catch (Exception e) {
            log.error("Error auto-transitioning from DISCOUNT_REGISTER for FinancingRequestsId: {}",
                    financingRequestsId, e);
        }

        return workflowState;
    }

    @Transactional
    public WorkflowState initializeWorkflow(BigDecimal financingRequestsId, BigDecimal buyerUserId) {
        // Get financing request to determine credit type
        FinancingRequests financingRequest = financingRequestsRepository.findById(financingRequestsId)
                .orElseThrow(() -> new BaseException("اطلاعات درخواست مالی یافت شد", INVALID_REQUEST.getCode(),
                        fmt("initializeWorkflow financingRequestsId=%s buyerUserId=%s", financingRequestsId, buyerUserId)));

        // Get credit type from CreditAccounts
        final BigDecimal creditTypeId;
        if (financingRequest.getCreditAccounts() != null &&
                financingRequest.getCreditAccounts().getCreditType() != null) {
            creditTypeId = financingRequest.getCreditType();
        } else {
            creditTypeId = null;
        }

        // Get initial step: BUYER_REGISTER (filtered by credit type if available)
        WorkflowStep initialStep;
        if (creditTypeId != null) {
            /**
             * barat workflow
             */
            if (creditTypeId.compareTo(BigDecimal.ONE) == 0) {
                initialStep = workflowStepRepository.findByStepCodeAndCreditType("BUYER_REGISTER", creditTypeId)
                        .orElseThrow(() -> new BaseException(
                                String.format("فرایند گردش برای درخواست یافت نشد : %s", creditTypeId),
                                INVALID_REQUEST.getCode(),
                                fmt("initializeWorkflow step=BUYER_REGISTER creditTypeId=%s financingRequestsId=%s",
                                        creditTypeId, financingRequestsId)));

                /**
                 * GAM workFlow
                 */
            } else if (creditTypeId.compareTo(BigDecimal.valueOf(2)) == 0) {
                initialStep = workflowStepRepository.findByStepCodeAndCreditType("GAM_BUYER_REGISTER", creditTypeId)
                        .orElseThrow(() -> new BaseException(
                                String.format("فرایند گردش برای درخواست یافت نشد : %s", creditTypeId),
                                INVALID_REQUEST.getCode(),
                                fmt("initializeWorkflow step=GAM_BUYER_REGISTER creditTypeId=%s financingRequestsId=%s",
                                        creditTypeId, financingRequestsId)));

            } else {
                throw new BaseException("فرایند گردش وجود ندارد", INVALID_REQUEST.getCode(),
                        fmt("initializeWorkflow step for not found creditTypeId  financingRequestsId=%s", financingRequestsId));
            }
        } else {
            // Fallback to generic step if credit type not found
            throw new BaseException("فرایند گردش وجود ندارد", INVALID_REQUEST.getCode(),
                    fmt("initializeWorkflow step for null creditTypeId  financingRequestsId=%s", financingRequestsId));
        }

        // Create workflow state for BUYER_REGISTER step
        // Buyer registration is auto-confirmed by system, so we mark it as COMPLETED immediately
        WorkflowState workflowState = WorkflowState.builder()
                .financingRequestsId(financingRequestsId)
                .currentStepId(initialStep.getWorkflowStepId())
                .assignedToUserId(buyerUserId)
                .status("COMPLETED") // Buyer registration is auto-confirmed by system
                .createDate(LocalDateTime.now())
                .modifyDate(LocalDateTime.now())
                .completedDate(LocalDateTime.now()) // Auto-completed immediately
                .build();

        workflowState = workflowStateRepository.save(workflowState);

        // Update financing request status
        updateFinancingRequestStatus(financingRequestsId, initialStep);

        // Record history for buyer registration (auto-confirmed)
        recordHistory(financingRequestsId, null, initialStep.getWorkflowStepId(), buyerUserId,
                "AUTO_CONFIRM", "ثبت درخواست توسط خریدار و تایید سیستمی");

        // Automatically transition to SELLER_ACCEPT step (requires seller confirmation)
        try {
            // Get SELLER_ACCEPT step
            WorkflowStep sellerAcceptStep;
            if (creditTypeId != null) {
                List<String> list = Arrays.asList("SELLER_ACCEPT", "GAM_SELLER_ACCEPT");
                sellerAcceptStep = workflowStepRepository.findByStepCodeAndCreditType(list, creditTypeId)
                        .orElseThrow(() -> new BaseException(
                                String.format("فرایند گردش برای درخواست یافت نشد : %s", creditTypeId),
                                INVALID_REQUEST.getCode(),
                                fmt("initializeWorkflow step=SELLER_ACCEPT creditTypeId=%s financingRequestsId=%s",
                                        creditTypeId, financingRequestsId)));
            } else {
                sellerAcceptStep = workflowStepRepository.findByStepCode("SELLER_ACCEPT")
                        .orElseThrow(() -> new BaseException("فرایند گردش وجود ندارد", INVALID_REQUEST.getCode(),
                                fmt("initializeWorkflow step=SELLER_ACCEPT generic financingRequestsId=%s",
                                        financingRequestsId)));
            }

            // Check if transition exists from BUYER_REGISTER to SELLER_ACCEPT
            Optional<WorkflowTransition> transitionOpt = workflowTransitionRepository
                    .findActiveTransition(initialStep.getWorkflowStepId(), sellerAcceptStep.getWorkflowStepId());

            if (transitionOpt.isPresent()) {
                // Transition to SELLER_ACCEPT step
                BigDecimal oldStepId = workflowState.getCurrentStepId();
                workflowState.setCurrentStepId(sellerAcceptStep.getWorkflowStepId());
                workflowState.setStatus("PENDING"); // Waiting for seller confirmation
                workflowState.setCompletedDate(null); // Reset completed date for new step
                workflowState.setModifyDate(LocalDateTime.now());

                // Assign to seller (based on actor type)
                assignToActor(workflowState, sellerAcceptStep);

                workflowStateRepository.save(workflowState);

                // Update financing request status based on seller accept step
                updateFinancingRequestStatus(financingRequestsId, sellerAcceptStep);

                // Record history for transition to seller accept
                recordHistory(financingRequestsId, oldStepId, sellerAcceptStep.getWorkflowStepId(), buyerUserId,
                        "AUTO_TRANSITION",
                        "ثبت درخواست توسط خریدار انجام شد و منتظر تایید فروشده میباشد");

                notifySellerOnStepEntry(financingRequestsId, sellerAcceptStep);

                log.info("Workflow initialized and auto-transitioned: FinancingRequestsId: {}, From: {}, To: {}",
                        financingRequestsId, initialStep.getStepCode(), sellerAcceptStep.getStepCode());
            } else {
                log.warn("No transition found from BUYER_REGISTER to SELLER_ACCEPT for FinancingRequestsId: {}",
                        financingRequestsId);
            }
        } catch (Exception e) {
            log.error("Error auto-transitioning to SELLER_ACCEPT for FinancingRequestsId: {}",
                    financingRequestsId, e);
            // Continue with BUYER_REGISTER step if transition fails
        }

        return workflowState;
    }

    @Transactional
    public WorkflowState transitionToNextStep(BigDecimal financingRequestsId, BigDecimal userId, String actionType, String comments) {
        // Get current state
        WorkflowState currentState = workflowStateRepository.findByFinancingRequestsId(financingRequestsId)
                .orElseThrow(() -> new BaseException("وضعیت گردش برای درخواست مالی یافت نشد", INVALID_REQUEST.getCode(),
                        fmt("transitionToNextStep financingRequestsId=%s userId=%s actionType=%s",
                                financingRequestsId, userId, actionType)));

        // Get current step
        WorkflowStep currentStep = workflowStepRepository.findById(currentState.getCurrentStepId())
                .orElseThrow(() -> new BaseException("وضعبت فعلی گردش وجود ندارد", INVALID_REQUEST.getCode(),
                        fmt("transitionToNextStep currentStepId=%s financingRequestsId=%s",
                                currentState.getCurrentStepId(), financingRequestsId)));

        // Get allowed transitions from current step
        List<WorkflowTransition> transitions = workflowTransitionRepository.findActiveTransitionsFromStep(currentStep.getWorkflowStepId());

        if (transitions.isEmpty()) {
            throw new BaseException("امکان تغییر وضعیت گردش از فعلی به بعدی وجود ندارد: " + resolveStepDisplayName(currentStep), INVALID_REQUEST.getCode(),
                    fmt("transitionToNextStep financingRequestsId=%s stepCode=%s userId=%s actionType=%s",
                            financingRequestsId, currentStep.getStepCode(), userId, actionType));
        }

        // Select transition by action type and branch workflow config conditions
        WorkflowConfig config = resolveWorkflowConfig(financingRequestsId);
        WorkflowTransition transition = selectApplicableTransition(transitions, actionType, config);
        WorkflowStep nextStep = workflowStepRepository.findById(transition.getToStepId())
                .orElseThrow(() -> new BaseException("فرایند گردش بعدی وجود ندارد", INVALID_REQUEST.getCode(),
                        fmt("transitionToNextStep toStepId=%s financingRequestsId=%s",
                                transition.getToStepId(), financingRequestsId)));

        // Update state
        BigDecimal oldStepId = currentState.getCurrentStepId();
        currentState.setCurrentStepId(nextStep.getWorkflowStepId());
        currentState.setComments(comments);
        currentState.setModifyDate(LocalDateTime.now());
        applyStateStatusForStep(currentState, nextStep);

        // Assign based on actor type
        assignToActor(currentState, nextStep);

        workflowStateRepository.save(currentState);

        // Update financing request status based on next step
        updateFinancingRequestStatus(financingRequestsId, nextStep);

        // Record history
        recordHistory(financingRequestsId, oldStepId, nextStep.getWorkflowStepId(), userId, actionType, comments);

        notifySellerOnStepEntry(financingRequestsId, nextStep);

        log.info("Workflow transitioned: FinancingRequestsId: {}, From: {}, To: {}, Action: {}",
                financingRequestsId, currentStep.getStepCode(), nextStep.getStepCode(), actionType);

        return currentState;
    }

    private void notifySellerOnStepEntry(BigDecimal financingRequestsId, WorkflowStep nextStep) {
        try {
            notificationService.notifySellerOnWorkflowStep(financingRequestsId, nextStep);
        } catch (Exception e) {
            log.error("Failed to queue seller notification for FinancingRequestsId: {}, step: {}",
                    financingRequestsId, nextStep != null ? nextStep.getStepCode() : null, e);
        }
    }


    @Transactional
    public WorkflowState transitionToDiscountStep(BigDecimal financingRequestsId, BigDecimal toStepId, BigDecimal userId,
                                                  String actionType, String comments, BigDecimal newAmount) {
        // Get current state
        WorkflowState currentState = workflowStateRepository.findByFinancingRequestsId(financingRequestsId)
                .orElseThrow(() -> new BaseException("فرایند گردش برای درخواست مالی وجود ندارد", INVALID_REQUEST.getCode(),
                        fmt("transitionToStep financingRequestsId=%s toStepId=%s userId=%s",
                                financingRequestsId, toStepId, userId)));

        // Validate transition
        WorkflowTransition transition = workflowTransitionRepository
                .findActiveTransition(currentState.getCurrentStepId(), toStepId)
                .orElseThrow(() -> new BaseException("تغییر وضعیت کردش فرایند امکان پذیر نیست", INVALID_REQUEST.getCode(),
                        fmt("transitionToStep fromStepId=%s toStepId=%s financingRequestsId=%s",
                                currentState.getCurrentStepId(), toStepId, financingRequestsId)));

        // Get next step
        WorkflowStep nextStep = workflowStepRepository.findById(toStepId)
                .orElseThrow(() -> new BaseException("وضعبت فرایند وجود ندارد", INVALID_REQUEST.getCode(),
                        fmt("transitionToStep toStepId=%s financingRequestsId=%s", toStepId, financingRequestsId)));

        // Get financing request for amount/date updates
        FinancingRequests financingRequest = financingRequestsRepository.findById(financingRequestsId)
                .orElseThrow(() -> new BaseException("درخواست مالی یافت نشد", INVALID_REQUEST.getCode(),
                        fmt("transitionToStep loadFinancingRequest financingRequestsId=%s", financingRequestsId)));


        financingRequest.setApprovedAmount(newAmount);


        // Update financing request status based on next step
        updateFinancingRequestStatus(financingRequestsId, nextStep);

        financingRequestsRepository.save(financingRequest);

        // Update state
        BigDecimal oldStepId = currentState.getCurrentStepId();
        currentState.setCurrentStepId(toStepId);
        currentState.setComments(comments);
        currentState.setModifyDate(LocalDateTime.now());
        applyStateStatusForStep(currentState, nextStep);

        // Assign based on actor type
        assignToActor(currentState, nextStep);

        workflowStateRepository.save(currentState);

        // Record history with amount/date changes
        recordHistoryWithChanges(financingRequestsId, oldStepId, toStepId, userId, actionType, comments);

        log.info("Workflow transitioned to specific step: FinancingRequestsId: {}, To: {}, Action: {}",
                financingRequestsId, nextStep.getStepCode(), actionType);

        return currentState;
    }


    @Transactional
    public WorkflowState transitionToStep(BigDecimal financingRequestsId, BigDecimal toStepId, BigDecimal userId,
                                          String actionType, String comments, String garanteeAmount, String garanteeNo) {
        // Get current state
        WorkflowState currentState = workflowStateRepository.findByFinancingRequestsId(financingRequestsId)
                .orElseThrow(() -> new BaseException("فرایند گردش برای درخواست مالی وجود ندارد", INVALID_REQUEST.getCode(),
                        fmt("transitionToStep financingRequestsId=%s toStepId=%s userId=%s",
                                financingRequestsId, toStepId, userId)));

        // Validate transition
        WorkflowTransition transition = workflowTransitionRepository
                .findActiveTransition(currentState.getCurrentStepId(), toStepId)
                .orElseThrow(() -> new BaseException("تغییر وضعیت کردش فرایند امکان پذیر نیست", INVALID_REQUEST.getCode(),
                        fmt("transitionToStep fromStepId=%s toStepId=%s financingRequestsId=%s",
                                currentState.getCurrentStepId(), toStepId, financingRequestsId)));

        // Get next step
        WorkflowStep nextStep = workflowStepRepository.findById(toStepId)
                .orElseThrow(() -> new BaseException("وضعبت فرایند وجود ندارد", INVALID_REQUEST.getCode(),
                        fmt("transitionToStep toStepId=%s financingRequestsId=%s", toStepId, financingRequestsId)));

        // Get financing request for amount/date updates
        FinancingRequests financingRequest = financingRequestsRepository.findById(financingRequestsId)
                .orElseThrow(() -> new BaseException("درخواست مالی یافت نشد", INVALID_REQUEST.getCode(),
                        fmt("transitionToStep loadFinancingRequest financingRequestsId=%s", financingRequestsId)));


        financingRequest.setCoreDocNo(garanteeNo);
        financingRequest.setCoreGranteeFee(garanteeAmount);

        // Update financing request status based on next step
        updateFinancingRequestStatus(financingRequestsId, nextStep);

        financingRequestsRepository.save(financingRequest);

        // Update state
        BigDecimal oldStepId = currentState.getCurrentStepId();
        currentState.setCurrentStepId(toStepId);
        currentState.setComments(comments);
        currentState.setModifyDate(LocalDateTime.now());
        applyStateStatusForStep(currentState, nextStep);

        // Assign based on actor type
        assignToActor(currentState, nextStep);

        workflowStateRepository.save(currentState);

        // Record history with amount/date changes
        recordHistoryWithChanges(financingRequestsId, oldStepId, toStepId, userId, actionType, comments);

        log.info("Workflow transitioned to specific step: FinancingRequestsId: {}, To: {}, Action: {}",
                financingRequestsId, nextStep.getStepCode(), actionType);

        return currentState;
    }


    @Transactional
    public WorkflowState completeCurrentStep(BigDecimal financingRequestsId, BigDecimal userId, String comments) {
        WorkflowState currentState = workflowStateRepository.findByFinancingRequestsId(financingRequestsId)
                .orElseThrow(() -> new BaseException("وضعیت فرایند وجود ندارد", INVALID_REQUEST.getCode(),
                        fmt("completeCurrentStep financingRequestsId=%s userId=%s", financingRequestsId, userId)));

        currentState.setStatus("COMPLETED");
        currentState.setComments(comments);
        currentState.setCompletedDate(LocalDateTime.now());
        currentState.setModifyDate(LocalDateTime.now());

        workflowStateRepository.save(currentState);

        log.info("Step completed: FinancingRequestsId: {}, Step: {}", financingRequestsId, currentState.getCurrentStepId());
        return currentState;
    }


    public List<WorkflowStep> getBankApprovalSteps(BigDecimal branchId, BigDecimal creditTypeId) {
        if (creditTypeId == null) {
            throw new BaseException("نوع اعتبار مشخص نشده است", INVALID_REQUEST.getCode(),
                    fmt("getBankApprovalSteps branchId=%s creditTypeId=null", branchId));
        }
        WorkflowConfig config = lookupActiveWorkflowConfig(branchId, creditTypeId,
                fmt("getBankApprovalSteps branchId=%s creditTypeId=%s", branchId, creditTypeId));

        List<WorkflowStep> steps = new ArrayList<>();

        if (config.getStep1StepId() != null) {
            workflowStepRepository.findById(config.getStep1StepId()).ifPresent(steps::add);
        }
        if (config.getStep2StepId() != null) {
            workflowStepRepository.findById(config.getStep2StepId()).ifPresent(steps::add);
        }
        if (config.getStep3StepId() != null) {
            workflowStepRepository.findById(config.getStep3StepId()).ifPresent(steps::add);
        }

        return steps;
    }


    private boolean isTerminalStep(String stepCode) {
        return stepCode != null && TERMINAL_STEP_CODES.contains(stepCode.toUpperCase(Locale.ROOT));
    }

    private void applyStateStatusForStep(WorkflowState state, WorkflowStep nextStep) {
        if (isTerminalStep(nextStep.getStepCode())) {
            state.setStatus("COMPLETED");
            state.setCompletedDate(LocalDateTime.now());
        } else {
            state.setStatus("PENDING");
            state.setCompletedDate(null);
        }
    }


    private void assignToActor(WorkflowState state, WorkflowStep step) {
        String actorType = step.getActorType();

        switch (actorType) {
            case "BUYER":
                break;
            case "SELLER":
                break;
            case "BANK":
                break;
            case "THIRD_PARTY_1":
            case "THIRD_PARTY_2":
                break;
            case "SYSTEM":
                break;
            default:
                log.warn("Unknown actor type: {}", actorType);
        }
    }


    private void recordHistory(BigDecimal financingRequestsId, BigDecimal fromStepId, BigDecimal toStepId,
                               BigDecimal userId, String actionType, String comments) {
        // Ensure toStepId is not null (required by database constraint)
        if (toStepId == null && fromStepId != null) {
            // For CANCEL/REJECT actions that stay on same step, use fromStepId
            toStepId = fromStepId;
        } else if (toStepId == null) {
            // If both are null, get current step from state
            Optional<WorkflowState> stateOpt = workflowStateRepository.findByFinancingRequestsId(financingRequestsId);
            if (stateOpt.isPresent()) {
                toStepId = stateOpt.get().getCurrentStepId();
            } else {
                log.warn("Cannot record history - no workflow state found for FinancingRequestsId: {}", financingRequestsId);
                return;
            }
        }

        WorkflowHistory history = WorkflowHistory.builder()
                .financingRequestsId(financingRequestsId)
                .fromStepId(fromStepId)
                .toStepId(toStepId)
                .actionByUserId(userId)
                .actionType(actionType)
                .comments(comments)
                .actionDate(LocalDateTime.now())
                .build();

        workflowHistoryRepository.save(history);

        log.info("Workflow history recorded: FinancingRequestsId={}, Action={}, FromStep={}, ToStep={}, UserId={}",
                financingRequestsId, actionType, fromStepId, toStepId, userId);
    }


    private void recordHistoryWithChanges(BigDecimal financingRequestsId, BigDecimal fromStepId, BigDecimal toStepId,
                                          BigDecimal userId, String actionType, String comments) {
        // Ensure toStepId is not null
        if (toStepId == null && fromStepId != null) {
            toStepId = fromStepId;
        } else if (toStepId == null) {
            Optional<WorkflowState> stateOpt = workflowStateRepository.findByFinancingRequestsId(financingRequestsId);
            if (stateOpt.isPresent()) {
                toStepId = stateOpt.get().getCurrentStepId();
            } else {
                log.warn("Cannot record history with changes - no workflow state found for FinancingRequestsId: {}", financingRequestsId);
                return;
            }
        }

        WorkflowHistory history = WorkflowHistory.builder()
                .financingRequestsId(financingRequestsId)
                .fromStepId(fromStepId)
                .toStepId(toStepId)
                .actionByUserId(userId)
                .actionType(actionType)
                .comments(comments)

                .actionDate(LocalDateTime.now())
                .build();

        workflowHistoryRepository.save(history);

        log.info("Workflow history with changes recorded: FinancingRequestsId={}, Action={}, FromStep={}, ToStep={}, UserId={}",
                financingRequestsId, actionType, fromStepId, toStepId, userId);
    }


    public Optional<WorkflowState> getCurrentState(BigDecimal financingRequestsId) {
        return workflowStateRepository.findByFinancingRequestsId(financingRequestsId);
    }


    public List<WorkflowHistory> getWorkflowHistory(BigDecimal financingRequestsId) {
        return workflowHistoryRepository.findByFinancingRequestsIdOrderByActionDateDesc(financingRequestsId);
    }


    public List<WorkflowStepWithTimelineDTO> getRequestWorkflowStepsWithTimeline(BigDecimal financingRequestsId) {
        FinancingRequests fr = financingRequestsRepository.findByIdWithCreditAccounts(financingRequestsId)
                .orElse(financingRequestsRepository.findById(financingRequestsId)
                        .orElseThrow(() -> new BaseException("درخواست مالی یافت نشد", INVALID_REQUEST.getCode(),
                                fmt("getRequestWorkflowStepsWithTimeline financingRequestsId=%s", financingRequestsId))));

        BigDecimal creditTypeId = null;
        BigDecimal branchId = null;
        if (fr.getCreditAccounts() != null) {
            creditTypeId = fr.getCreditAccounts().getCreditType();
            branchId = fr.getCreditAccounts().getBranchId();
        }

        List<WorkflowStep> allSteps = buildFullStepSequence(creditTypeId, branchId);
        List<WorkflowHistory> historyAsc = workflowHistoryRepository.findByFinancingRequestsIdOrderByActionDateAsc(financingRequestsId);
        List<WorkflowStep> historySteps = collectStepsFromHistory(historyAsc);
        allSteps = mergeStepsWithHistoryOrder(allSteps, historySteps);

        Optional<WorkflowState> stateOpt = workflowStateRepository.findByFinancingRequestsId(financingRequestsId);
        BigDecimal currentStepId = stateOpt.map(WorkflowState::getCurrentStepId).orElse(null);

        var stepTimes = buildStepTimesFromHistory(historyAsc);

        LocalDateTime now = LocalDateTime.now();
        List<WorkflowStepWithTimelineDTO> result = new ArrayList<>();

        for (int i = 0; i < allSteps.size(); i++) {
            WorkflowStep step = allSteps.get(i);
            BigDecimal stepId = step.getWorkflowStepId();
            var times = stepTimes.get(stepId);

            LocalDateTime enteredAt = times != null ? times.enteredAt : null;
            LocalDateTime exitedAt = times != null ? times.exitedAt : null;

            String status;
            boolean successPass;
            Long durationMinutes = null;

            if (exitedAt != null) {
                status = "PASSED";
                successPass = true;
                if (enteredAt != null) {
                    durationMinutes = Duration.between(enteredAt, exitedAt).toMinutes();
                }
            } else if (stepId.equals(currentStepId)) {
                status = "CURRENT";
                successPass = false;
                if (enteredAt != null) {
                    durationMinutes = Duration.between(enteredAt, now).toMinutes();
                }
            } else {
                status = "REMAIN";
                successPass = false;
            }

            result.add(WorkflowStepWithTimelineDTO.builder()
                    .workflowStepId(step.getWorkflowStepId())
                    .stepCode(step.getStepCode())
                    .stepName(step.getStepName())
                    .stepNameForUser(step.getStepNameForUser())
                    .confirmComments(step.getConfirmComments())
                    .isConfirmComments(step.getIsConfirmComments() == 1 ? true : false)
                    .stepOrder(step.getStepOrder())
                    .actorType(step.getActorType())
                    .status(status)
                    .successPass(successPass)
                    .enteredAt(enteredAt)
                    .exitedAt(exitedAt)
                    .durationMinutes(durationMinutes)
                    .stepIndex(i + 1)
                    .build());
        }

        return result;
    }

    private List<WorkflowStep> collectStepsFromHistory(List<WorkflowHistory> historyAsc) {
        List<WorkflowStep> steps = new ArrayList<>();
        Set<BigDecimal> seen = new LinkedHashSet<>();
        for (WorkflowHistory h : historyAsc) {
            if (h.getToStepId() != null && seen.add(h.getToStepId())) {
                workflowStepRepository.findById(h.getToStepId()).ifPresent(steps::add);
            }
            if (h.getFromStepId() != null && seen.add(h.getFromStepId())) {
                workflowStepRepository.findById(h.getFromStepId()).ifPresent(steps::add);
            }
        }
        return steps;
    }

    private List<WorkflowStep> mergeStepsWithHistoryOrder(List<WorkflowStep> fullSequence, List<WorkflowStep> historySteps) {
        Set<BigDecimal> inSequence = new LinkedHashSet<>();
        for (WorkflowStep s : fullSequence) {
            if (s != null && s.getWorkflowStepId() != null) inSequence.add(s.getWorkflowStepId());
        }
        if (historySteps.isEmpty()) return fullSequence;
        List<WorkflowStep> merged = new ArrayList<>(fullSequence);
        for (WorkflowStep s : historySteps) {
            if (s != null && s.getWorkflowStepId() != null && !inSequence.contains(s.getWorkflowStepId())) {
                merged.add(s);
                inSequence.add(s.getWorkflowStepId());
            }
        }
        return merged;
    }

    private List<WorkflowStep> buildFullStepSequence(BigDecimal creditTypeId, BigDecimal branchId) {
        List<WorkflowStep> steps = new ArrayList<>();

        WorkflowStep buyerRegister = creditTypeId != null
                ? workflowStepRepository.findByStepCodeAndCreditType("BUYER_REGISTER", creditTypeId).orElse(null)
                : workflowStepRepository.findByStepCode("BUYER_REGISTER").orElse(null);
        if (buyerRegister != null) steps.add(buyerRegister);

        WorkflowStep sellerAccept = creditTypeId != null
                ? workflowStepRepository.findByStepCodeAndCreditType("SELLER_ACCEPT", creditTypeId).orElse(null)
                : workflowStepRepository.findByStepCode("SELLER_ACCEPT").orElse(null);
        if (sellerAccept != null) steps.add(sellerAccept);

        if (branchId != null) {
            try {
                List<WorkflowStep> bankSteps = getBankApprovalSteps(branchId, creditTypeId);
                steps.addAll(bankSteps);
            } catch (Exception e) {
                log.warn("Could not load bank steps for branch {}: {}", branchId, e.getMessage());
            }
        }

        return steps;
    }

    private static class StepTimes {
        LocalDateTime enteredAt;
        LocalDateTime exitedAt;
    }

    private Map<BigDecimal, StepTimes> buildStepTimesFromHistory(List<WorkflowHistory> historyAsc) {
        var map = new LinkedHashMap<BigDecimal, StepTimes>();
        for (WorkflowHistory h : historyAsc) {
            if (h.getToStepId() != null) {
                map.computeIfAbsent(h.getToStepId(), k -> new StepTimes()).enteredAt = h.getActionDate();
            }
            if (h.getFromStepId() != null) {
                map.computeIfAbsent(h.getFromStepId(), k -> new StepTimes()).exitedAt = h.getActionDate();
            }
        }
        return map;
    }


    @Transactional
    public WorkflowState processAction(BigDecimal financingRequestsId, String actionType, String userRole,
                                       BigDecimal userId, String comments, String garanteeAmount, String garanteeNo
            , BigDecimal newAmount) {
        // Get current state
        WorkflowState currentState = workflowStateRepository.findByFinancingRequestsId(financingRequestsId)
                .orElseThrow(() -> new BaseException("وضعبت گردش فرایند برای این درخواست مالی یافت نشد", INVALID_REQUEST.getCode(),
                        fmt("processAction financingRequestsId=%s actionType=%s userRole=%s userId=%s",
                                financingRequestsId, actionType, userRole, userId)));

        // Get current step
        WorkflowStep currentStep = workflowStepRepository.findById(currentState.getCurrentStepId())
                .orElseThrow(() -> new BaseException("وضعیت فعلی فرایند یافت نشد", INVALID_REQUEST.getCode(),
                        fmt("processAction currentStepId=%s financingRequestsId=%s",
                                currentState.getCurrentStepId(), financingRequestsId)));

        // Normalize action: PASS→NEXT, FAIL→REJECT for permission check
        String permissionAction = "PASS".equalsIgnoreCase(actionType) ? "NEXT" : ("FAIL".equalsIgnoreCase(actionType) ? "REJECT" : actionType);
        if (!hasPermission(currentStep, userRole, permissionAction)) {
            // Log permission denial for audit
            String permissionDeniedMessage = formatPermissionDeniedMessage(userRole, currentStep);
            recordHistory(financingRequestsId, currentState.getCurrentStepId(), currentState.getCurrentStepId(),
                    userId, "PERMISSION_DENIED", permissionDeniedMessage);

            throw new BaseException(
                    permissionDeniedMessage,
                    INVALID_REQUEST.getCode(),
                    fmt("processAction PERMISSION_DENIED financingRequestsId=%s userRole=%s actionType=%s stepCode=%s userId=%s",
                            financingRequestsId, userRole, actionType,
                            currentStep.getStepCode(), userId));


    }

    // Process action
    String actionUpper = actionType.toUpperCase();
        switch(actionUpper)

    {
        case "NEXT":
        case "PASS":
        case "PAY":
        case "SIGN":
            return transitionToNextStep(financingRequestsId, userId, actionType, comments);

        case "EDIT":

            // Get next step from transitions
            List<WorkflowTransition> transitions = workflowTransitionRepository
                    .findActiveTransitionsFromStep(currentStep.getWorkflowStepId());
            if (transitions.isEmpty()) {
                throw new BaseException("وضعبت بعدی فرایند وجود ندراد", INVALID_REQUEST.getCode(),
                        fmt("processAction EDIT noTransitions financingRequestsId=%s workflowStepId=%s userId=%s",
                                financingRequestsId, currentStep.getWorkflowStepId(), userId));
            }
            WorkflowConfig editConfig = resolveWorkflowConfig(financingRequestsId);
            WorkflowTransition editTransition = selectApplicableTransition(transitions, "EDIT", editConfig);
            return transitionToStep(financingRequestsId, editTransition.getToStepId(), userId, actionType, comments, garanteeAmount, garanteeNo);


        case "EDITDISCOUNT":

            // Get next step from transitions
            List<WorkflowTransition> transitionsdiscount = workflowTransitionRepository
                    .findActiveTransitionsFromStep(currentStep.getWorkflowStepId());
            if (transitionsdiscount.isEmpty()) {
                throw new BaseException("وضعبت بعدی فرایند وجود ندراد", INVALID_REQUEST.getCode(),
                        fmt("processAction EDITDISCOUNT noTransitions financingRequestsId=%s workflowStepId=%s userId=%s",
                                financingRequestsId, currentStep.getWorkflowStepId(), userId));
            }
            WorkflowConfig editDiscountConfig = resolveWorkflowConfig(financingRequestsId);
            WorkflowTransition editTransitionDiscount = selectApplicableTransition(transitionsdiscount, "EDITDISCOUNT", editDiscountConfig);
            return transitionToDiscountStep(financingRequestsId, editTransitionDiscount.getToStepId(), userId, actionType, comments,
                    newAmount);

        case "CANCEL":
        case "REJECT":
        case "FAIL":
            // Check if there's a transition for REJECT/FAIL (e.g., go back to previous step)
            List<WorkflowTransition> rejectTransitions = workflowTransitionRepository.findActiveTransitionsFromStep(currentStep.getWorkflowStepId());
            boolean hasRejectTransition = rejectTransitions.stream()
                    .anyMatch(t -> transitionMatchesActionType(t, actionType));
            if (hasRejectTransition) {
                WorkflowConfig rejectConfig = resolveWorkflowConfig(financingRequestsId);
                WorkflowTransition rejectTransition = selectApplicableTransition(rejectTransitions, actionType, rejectConfig);
                return transitionToStep(financingRequestsId, rejectTransition.getToStepId(), userId, actionType, comments, null, null);
            }
            // No reject transition - cancel workflow
            currentState.setStatus("CANCELLED");
            currentState.setComments(comments);
            currentState.setModifyDate(LocalDateTime.now());
            currentState.setCompletedDate(LocalDateTime.now());
            workflowStateRepository.save(currentState);

            // Update financing request status
            FinancingRequests financingRequest = financingRequestsRepository.findById(financingRequestsId)
                    .orElseThrow(() -> new BaseException("درخواست مالی یافت نشد", INVALID_REQUEST.getCode(),
                            fmt("processAction CANCEL/REJECT financingRequestsId=%s actionType=%s userId=%s",
                                    financingRequestsId, actionType, userId)));
            if ("CANCEL".equalsIgnoreCase(actionType)) {
                financingRequest.setStatus(BigDecimal.valueOf(4)); // 4 = Cancelled
            } else if ("REJECT".equalsIgnoreCase(actionType)) {
                financingRequest.setStatus(BigDecimal.valueOf(5)); // 5 = Rejected
            }
            financingRequestsRepository.save(financingRequest);

            // For CANCEL/REJECT, keep current step as TO_STEP_ID (since TO_STEP_ID is NOT NULL)
            recordHistory(financingRequestsId, currentState.getCurrentStepId(), currentState.getCurrentStepId(),
                    userId, actionType, comments);
            return currentState;

        case "BACK":
            // Get previous step from history
            List<WorkflowHistory> history = getWorkflowHistory(financingRequestsId);
            if (history.isEmpty() || history.size() < 2) {
                throw new BaseException("امکان برگشت به مرحله فبلی گردش بدلیل عدم وجود مرجله قبلی وجود ندارد", INVALID_REQUEST.getCode(),
                        fmt("processAction BACK insufficientHistory financingRequestsId=%s userId=%s historySize=%s",
                                financingRequestsId, userId, history.size()));
            }
            // Get second-to-last step (before current)
            WorkflowHistory previousHistory = history.get(1);
            if (previousHistory.getFromStepId() != null) {
                return transitionToStep(financingRequestsId, previousHistory.getFromStepId(), userId, actionType, comments, null, null);
            }
            throw new BaseException("مرحله قبلی یافت نشد", INVALID_REQUEST.getCode(),
                    fmt("processAction BACK fromStepId=null financingRequestsId=%s userId=%s", financingRequestsId, userId));

        default:
            throw new BaseException("عملیات ناشناخته: " + actionType, UNKNOWN_REQUEST.getCode(),
                    fmt("processAction unknownAction financingRequestsId=%s actionType=%s userId=%s",
                            financingRequestsId, actionType, userId));
    }
}

@Transactional
public FinancingRequests processDiscountSettlement(
        DiscountSettlementDTO actionDTO, BigDecimal userId, Long branchId) {
    FinancingRequests financingRequest = financingRequestsRepository.findById(actionDTO.getFinancingRequestsId())
            .orElseThrow(() -> new BaseException("درخواست مالی یافت نشد", INVALID_REQUEST.getCode(),
                    fmt("processDiscountSettlement financingRequestsId=%s userId=%s",
                            actionDTO.getFinancingRequestsId(), userId)));

    if (financingRequest.getCreditType() == null
            || financingRequest.getCreditType().compareTo(BigDecimal.valueOf(5)) != 0) {
        throw new BaseException("این عملیات فقط برای درخواست تنزیل مجاز است", INVALID_REQUEST.getCode(),
                fmt("processDiscountSettlement creditType=%s financingRequestsId=%s",
                        financingRequest.getCreditType(), actionDTO.getFinancingRequestsId()));
    }

    if (financingRequest.getStatus() == null
            || financingRequest.getStatus().compareTo(BigDecimal.valueOf(3)) != 0) {
        throw new BaseException("درخواست در وضعیت مجاز برای تسویه تنزیل نیست", INVALID_REQUEST.getCode(),
                fmt("processDiscountSettlement status=%s financingRequestsId=%s",
                        financingRequest.getStatus(), actionDTO.getFinancingRequestsId()));
    }

    if (branchId != null && financingRequest.getBranchId() != null
            && financingRequest.getBranchId().compareTo(BigDecimal.valueOf(branchId)) != 0) {
        throw new BaseException("دسترسی به این درخواست برای شعبه جاری مجاز نیست", FORBIDDEN.getCode(),
                fmt("processDiscountSettlement tokenBranchId=%s requestBranchId=%s financingRequestsId=%s",
                        branchId, financingRequest.getBranchId(), actionDTO.getFinancingRequestsId()));
    }

    BigDecimal netPayAmount;
    try {
        netPayAmount = new BigDecimal(actionDTO.getNetPayAmount().trim());
    } catch (NumberFormatException e) {
        throw new BaseException("مبلغ تایید شده صحیح نیست", INVALID_REQUEST.getCode(),
                fmt("processDiscountSettlement netPayAmount=%s financingRequestsId=%s",
                        actionDTO.getNetPayAmount(), actionDTO.getFinancingRequestsId()));
    }

    financingRequest.setApprovedAmount(netPayAmount);
    financingRequest.setStatus(BigDecimal.valueOf(8));
    financingRequest = financingRequestsRepository.save(financingRequest);

    workflowStateRepository.findByFinancingRequestsId(actionDTO.getFinancingRequestsId())
            .ifPresent(state -> {
                BigDecimal currentStepId = state.getCurrentStepId();
                recordHistory(actionDTO.getFinancingRequestsId(), currentStepId, currentStepId, userId,
                        "DISCOUNT_SETTLEMENT",
                        "تسویه تنزیل - مبلغ خالص پرداختی: " + netPayAmount);
            });

    log.info("Discount settlement completed: financingRequestsId={}, status=8, netPayAmount={}",
            actionDTO.getFinancingRequestsId(), netPayAmount);

    return financingRequest;
}

/**
 * Update financing request status based on workflow step
 * Maps workflow step codes to financing request status values:
 * - BUYER_REGISTER: 1 (Registered)
 * - SELLER_ACCEPT: 2 (In Progress)
 * - BANK_* steps: 2 (In Progress)
 * - FINAL_APPROVAL, COMPLETED: 3 (Approved/Completed)
 * - Other steps: 2 (In Progress)
 */
private void updateFinancingRequestStatus(BigDecimal financingRequestsId, WorkflowStep step) {
    FinancingRequests financingRequest = financingRequestsRepository.findById(financingRequestsId)
            .orElseThrow(() -> new BaseException("درخواست مالی یافت نشد", INVALID_REQUEST.getCode(),
                    fmt("updateFinancingRequestStatus financingRequestsId=%s stepCode=%s",
                            financingRequestsId, step != null ? step.getStepCode() : null)));

    String stepCode = step.getStepCode();
    BigDecimal status;

    if (stepCode == null) {
        status = BigDecimal.valueOf(2); // Default: In Progress
    } else if (stepCode.equalsIgnoreCase("BUYER_REGISTER")) {
        status = BigDecimal.valueOf(1); // Registered
    } else if (stepCode.equalsIgnoreCase("SELLER_ACCEPT") ||
            stepCode.startsWith("BANK_") ||
            stepCode.startsWith("THIRD_PARTY_")) {
        status = BigDecimal.valueOf(2); // In Progress
    } else if (stepCode.equalsIgnoreCase("FINAL_APPROVAL") ||
            stepCode.equalsIgnoreCase("COMPLETED") ||
            stepCode.equalsIgnoreCase("DISCOUNT_COMPLETED") ||
            stepCode.equalsIgnoreCase("GAM_COMPLETED") ||
            stepCode.equalsIgnoreCase("TRANSFER_COMPLETED") ||
            stepCode.equalsIgnoreCase("PAYMENT_COMPLETED")) {
        status = BigDecimal.valueOf(3); // Approved/Completed
    } else {
        status = BigDecimal.valueOf(2); // Default: In Progress
    }

     financingRequest.setStatus(status);
    financingRequestsRepository.save(financingRequest);

    log.debug("Updated financing request status: FinancingRequestsId={}, Step={}, Status={}",
            financingRequestsId, stepCode, status);
}


public List<PendingFinancingRequestDTO> getPendingRequestsForBuyer(BigDecimal companyId, String userRole) {
    log.debug("Getting pending requests for buyer company: {}", companyId);
    List<WorkflowState> states = workflowStateRepository.findPendingForBuyerCompany(companyId);
    log.debug("Found {} workflow states for buyer company {}", states.size(), companyId);

    return states.stream()
            .map(state -> {
                log.debug("Processing workflow state: FinancingRequestsId={}, CurrentStepId={}, Status={}",
                        state.getFinancingRequestsId(), state.getCurrentStepId(), state.getStatus());
                return buildPendingRequestDTO(state, userRole);
            })
            .toList();
}


public List<PendingFinancingRequestDTO> getPendingRequestsForSeller(BigDecimal companyId, String userRole) {
    log.debug("Getting pending requests for seller company: {}", companyId);
    List<WorkflowState> states = workflowStateRepository.findPendingForSellerCompany(companyId);
    log.debug("Found {} workflow states for seller company {}", states.size(), companyId);

    return states.stream()
            .map(state -> {
                log.debug("Processing workflow state: FinancingRequestsId={}, CurrentStepId={}, Status={}",
                        state.getFinancingRequestsId(), state.getCurrentStepId(), state.getStatus());
                return buildPendingRequestDTO(state, userRole);
            })
            .toList();
}


public List<caspco.ir.scf.dto.PendingFinancingRequestDTO> getPendingRequestsForBank(BigDecimal providerBranchId, String userRole) {
    log.debug("Getting pending requests for bank branch: {}", providerBranchId);
    List<WorkflowState> states = workflowStateRepository.findPendingForBankBranch(providerBranchId);
    log.debug("Found {} workflow states for bank branch {}", states.size(), providerBranchId);

    return states.stream()
            .map(state -> buildPendingRequestDTO(state, userRole != null ? userRole : "BRANCH"))
            .toList();
}


public caspco.ir.scf.dto.AllowedActionsResponseDTO getAllowedActions(BigDecimal financingRequestsId, String userRole) {
    WorkflowState state = workflowStateRepository.findByFinancingRequestsId(financingRequestsId)
            .orElseThrow(() -> new BaseException("وضعبت گردش برای این درخواست وحود ندارد", INVALID_REQUEST.getCode(),
                    fmt("getAllowedActions financingRequestsId=%s userRole=%s", financingRequestsId, userRole)));

    WorkflowStep step = workflowStepRepository.findById(state.getCurrentStepId())
            .orElseThrow(() -> new BaseException("وضعبت فرایند وجود ندارد", INVALID_REQUEST.getCode(),
                    fmt("getAllowedActions currentStepId=%s financingRequestsId=%s",
                            state.getCurrentStepId(), financingRequestsId)));

    List<String> allowedActions = getAllowedActionsForStep(step, userRole);

    return caspco.ir.scf.dto.AllowedActionsResponseDTO.builder()
            .financingRequestsId(financingRequestsId)
            .currentStepId(step.getWorkflowStepId())
            .currentStepCode(step.getStepCode())
            .currentStepName(step.getStepName())
            .userRole(userRole)
            .allowedActions(allowedActions)
            .canPerformAction(!allowedActions.isEmpty())
            .build();
}


public List<String> getAllowedActionsForRole(WorkflowStep step, String userRole) {
    return getAllowedActionsForStep(step, userRole);
}

/**
 * Build PendingFinancingRequestDTO from WorkflowState
 */
private caspco.ir.scf.dto.PendingFinancingRequestDTO buildPendingRequestDTO(WorkflowState state, String userRole) {
    FinancingRequests financingRequest = financingRequestsRepository.findById(state.getFinancingRequestsId())
            .orElseThrow(() -> new BaseException("درخواست مالی یافت نشد", INVALID_REQUEST.getCode(),
                    fmt("buildPendingRequestDTO financingRequestsId=%s userRole=%s",
                            state.getFinancingRequestsId(), userRole)));

    WorkflowStep step = workflowStepRepository.findById(state.getCurrentStepId())
            .orElseThrow(() -> new BaseException("وضعبت فرایند یافت نشد", INVALID_REQUEST.getCode(),
                    fmt("buildPendingRequestDTO currentStepId=%s financingRequestsId=%s",
                            state.getCurrentStepId(), state.getFinancingRequestsId())));

    List<String> allowedActions = getAllowedActionsForStep(step, userRole);

    // Get buyer company information from CreditAccounts
    // Buyer company ID comes from CreditAccounts.COMPANY_ID (via creditAccountsId relationship)
    BigDecimal buyerCompanyId = null;
    String buyerCompanyName = null;
    if (financingRequest.getCreditAccounts() != null) {
        CreditAccounts creditAccount = financingRequest.getCreditAccounts();
        buyerCompanyId = creditAccount.getCompanyId();
        if (creditAccount.getCompany() != null) {
            buyerCompanyName = creditAccount.getCompany().getName();
        }
    }

    // Get seller company information from FinancingRequests
    // Seller company ID comes directly from FinancingRequests.SELLER_COMPANY_ID
    String sellerCompanyName = null;
    if (financingRequest.getBeneficiaryCompany() != null) {
        sellerCompanyName = financingRequest.getBeneficiaryCompany().getName();
    }

    // Get approved/confirmed amount and due date
    BigDecimal approvedAmount = financingRequest.getApprovedAmount();
    Date approvedDueDate = financingRequest.getRequestedDueDate();

    return caspco.ir.scf.dto.PendingFinancingRequestDTO.builder()
            .financingRequestsId(financingRequest.getFinancingRequestsId())
            .creditAccountsId(financingRequest.getCreditAccountsId())
            .buyerCompanyId(buyerCompanyId)
            .buyerCompanyName(buyerCompanyName)
            .sellerCompanyId(financingRequest.getBeneficiaryCompanyId())
            .sellerCompanyName(sellerCompanyName)
            .requestedAmount(financingRequest.getRequestedAmount())
            .requestedDueDate(financingRequest.getRequestedDueDate())
            .approvedAmount(approvedAmount)
            .approvedDueDate(approvedDueDate)
            .status(financingRequest.getStatus())
            .createdDate(financingRequest.getCreatedDate())
            .callReferenceId("")
            .subActionType(financingRequest.getCreditTypeEntity().getName())
            .sepamBaratNumber(financingRequest.getSepamBaratNumber())
            .currentStepId(step.getWorkflowStepId())
            .currentStepCode(step.getStepCode())
            .currentStepName(step.getStepName())
            .currentStepNameForUser(step.getStepNameForUser())
            .workflowStatus(state.getStatus())
            .workflowModifyDate(state.getModifyDate())
            .allowedActions(allowedActions)
            .actionComment(step.getConfirmComments())
            .actionCommentRequired(step.getIsConfirmComments() == 1)
            .build();
}

private BigDecimal resolveCreditTypeId(FinancingRequests financingRequest) {
    if (financingRequest.getCreditType() != null) {
        return financingRequest.getCreditType();
    }
    if (financingRequest.getCreditAccounts() != null
            && financingRequest.getCreditAccounts().getCreditType() != null) {
        return financingRequest.getCreditAccounts().getCreditType();
    }
    return null;
}

private WorkflowConfig lookupActiveWorkflowConfig(BigDecimal branchId, BigDecimal creditTypeId, String context) {
    return workflowConfigRepository.findByProviderBranchIdAndCreditTypeIdAndIsActive(branchId, creditTypeId, BigDecimal.ONE)
                    .orElseThrow(() -> new BaseException("فرایند گردش شعبه وجود ندارد", INVALID_REQUEST.getCode(), context));
}

private WorkflowConfig resolveWorkflowConfig(BigDecimal financingRequestsId) {
    FinancingRequests financingRequest = financingRequestsRepository.findById(financingRequestsId)
            .orElseThrow(() -> new BaseException("اطلاعات درخواست مالی یافت نشد", INVALID_REQUEST.getCode(),
                    fmt("resolveWorkflowConfig financingRequestsId=%s", financingRequestsId)));

    BigDecimal branchId = financingRequest.getBranchId();
    if (branchId == null) {
        throw new BaseException("شعبه درخواست مالی مشخص نشده است", INVALID_REQUEST.getCode(),
                fmt("resolveWorkflowConfig branchId=null financingRequestsId=%s", financingRequestsId));
    }

    BigDecimal creditTypeId = resolveCreditTypeId(financingRequest);
    if (creditTypeId == null) {
        throw new BaseException("نوع اعتبار درخواست مالی مشخص نشده است", INVALID_REQUEST.getCode(),
                fmt("resolveWorkflowConfig creditTypeId=null financingRequestsId=%s", financingRequestsId));
    }

    return lookupActiveWorkflowConfig(branchId, creditTypeId,
            fmt("resolveWorkflowConfig branchId=%s creditTypeId=%s financingRequestsId=%s",
                    branchId, creditTypeId, financingRequestsId));
}

private boolean evaluateCondition(String expression, BigDecimal bankApprovalSteps) {
    if (expression == null || expression.trim().isEmpty()) {
        return true;
    }

    String trimmed = expression.trim();
    String upper = trimmed.toUpperCase(Locale.ROOT);

    if (upper.startsWith("BANK_APPROVAL_STEPS")) {
        if (upper.contains(">=")) {
            String valuePart = trimmed.substring(trimmed.indexOf(">=") + 2).trim();
            BigDecimal threshold = new BigDecimal(valuePart);
            return bankApprovalSteps != null && bankApprovalSteps.compareTo(threshold) >= 0;
        }
        if (trimmed.contains("=")) {
            String valuePart = trimmed.substring(trimmed.indexOf('=') + 1).trim();
            BigDecimal expected = new BigDecimal(valuePart);
            return bankApprovalSteps != null && bankApprovalSteps.compareTo(expected) == 0;
        }
    }

    log.warn("Unsupported workflow condition expression: {}", expression);
    return false;
}

private boolean isAlwaysTransition(WorkflowTransition transition) {
    String conditionType = transition.getConditionType();
    if (conditionType == null || conditionType.trim().isEmpty()) {
        return transition.getConditionExpression() == null || transition.getConditionExpression().trim().isEmpty();
    }
    return "ALWAYS".equalsIgnoreCase(conditionType.trim());
}

private boolean isUnsetActionType(String actionType) {
    return actionType == null || actionType.trim().isEmpty();
}

private boolean transitionMatchesActionType(WorkflowTransition transition, String actionType) {
    String actionUpper = actionType != null ? actionType.toUpperCase(Locale.ROOT) : "NEXT";
    String transitionAction = transition.getActionType();

    if ("NEXT".equals(actionUpper) || "PASS".equals(actionUpper)
            || "PAY".equals(actionUpper) || "SIGN".equals(actionUpper)) {
        return isUnsetActionType(transitionAction)
                || "NEXT".equalsIgnoreCase(transitionAction)
                || "PASS".equalsIgnoreCase(transitionAction)
                || "SIGN".equalsIgnoreCase(transitionAction)
                || "PAY".equalsIgnoreCase(transitionAction);
    }
    if ("REJECT".equals(actionUpper) || "FAIL".equals(actionUpper)) {
        return "REJECT".equalsIgnoreCase(transitionAction) || "FAIL".equalsIgnoreCase(transitionAction);
    }
    if ("EDIT".equals(actionUpper)) {
        return isUnsetActionType(transitionAction) || "EDIT".equalsIgnoreCase(transitionAction);
    }
    if ("EDITDISCOUNT".equals(actionUpper)) {
        return isUnsetActionType(transitionAction) || "EDITDISCOUNT".equalsIgnoreCase(transitionAction);
    }
    return false;
}

/**
 * Select transition by action type and workflow config conditions.
 * CONDITIONAL transitions are evaluated against {@code config.bankApprovalSteps};
 * the first matching conditional wins, otherwise the first ALWAYS transition is used.
 */
private WorkflowTransition selectApplicableTransition(
        List<WorkflowTransition> transitions, String actionType, WorkflowConfig config) {
    if (transitions == null || transitions.isEmpty()) {
        throw new BaseException("امکان تغییر وضعیت گردش از فعلی به بعدی وجود ندارد", INVALID_REQUEST.getCode(),
                fmt("selectApplicableTransition empty transitions actionType=%s", actionType));
    }

    BigDecimal bankApprovalSteps = config != null ? config.getBankApprovalSteps() : null;
    List<WorkflowTransition> actionCandidates = new ArrayList<>();
    for (WorkflowTransition transition : transitions) {
        if (transitionMatchesActionType(transition, actionType)) {
            actionCandidates.add(transition);
        }
    }

    if (actionCandidates.isEmpty()) {
        throw new BaseException("امکان تغییر وضعیت گردش برای عملیات درخواستی وجود ندارد", INVALID_REQUEST.getCode(),
                fmt("selectApplicableTransition no action match actionType=%s transitionCount=%s",
                        actionType, transitions.size()));
    }

    WorkflowTransition alwaysFallback = null;
    for (WorkflowTransition transition : actionCandidates) {
        if (isAlwaysTransition(transition)) {
            if (alwaysFallback == null) {
                alwaysFallback = transition;
            }
            continue;
        }

        String conditionType = transition.getConditionType();
        if (conditionType != null && "MANUAL".equalsIgnoreCase(conditionType.trim())) {
            continue;
        }

        if (evaluateCondition(transition.getConditionExpression(), bankApprovalSteps)) {
            return transition;
        }
    }

    if (alwaysFallback != null) {
        return alwaysFallback;
    }

    throw new BaseException("امکان تغییر وضعیت گردش با تنظیمات فعلی شعبه وجود ندارد", INVALID_REQUEST.getCode(),
            fmt("selectApplicableTransition no matching transition actionType=%s bankApprovalSteps=%s",
                    actionType, bankApprovalSteps));
}

/**
 * Select transition by action type (pass/not-pass).
 * NEXT, PASS = pass → transitions with actionType null, NEXT, or PASS (first wins for backward compat).
 * REJECT, FAIL = not-pass → transitions with actionType REJECT or FAIL.
 */
private WorkflowTransition selectTransitionByAction(List<WorkflowTransition> transitions, String actionType) {
    if (transitions == null || transitions.isEmpty()) return null;
    String actionUpper = actionType != null ? actionType.toUpperCase() : "NEXT";

    if ("NEXT".equals(actionUpper) || "PASS".equals(actionUpper) ||
            "PAY".equals(actionUpper) || "SIGN".equals(actionUpper)) {
        for (WorkflowTransition t : transitions) {
            if (isUnsetActionType(t.getActionType()) || "NEXT".equalsIgnoreCase(t.getActionType())
                    || "PASS".equalsIgnoreCase(t.getActionType())
                    || "SIGN".equalsIgnoreCase(t.getActionType())
                    || "PAY".equalsIgnoreCase(t.getActionType())) {
                return t;
            }
        }
    } else if ("REJECT".equals(actionUpper) || "FAIL".equals(actionUpper)) {
        for (WorkflowTransition t : transitions) {
            if ("REJECT".equalsIgnoreCase(t.getActionType()) || "FAIL".equalsIgnoreCase(t.getActionType())) {
                return t;
            }
        }
    } else if ("EDIT".equals(actionUpper)) {
        for (WorkflowTransition t : transitions) {
            if (isUnsetActionType(t.getActionType()) || "EDIT".equalsIgnoreCase(t.getActionType())) {
                return t;
            }
        }
    } else if ("EDITDISCOUNT".equals(actionUpper)) {
        for (WorkflowTransition t : transitions) {
            if (isUnsetActionType(t.getActionType()) || "EDITDISCOUNT".equalsIgnoreCase(t.getActionType())) {
                return t;
            }
        }
    }

    return "NEXT".equals(actionUpper) || "PASS".equals(actionUpper) ? transitions.get(0) : null;
}

/**
 * Get list of allowed actions for a step and user role
 */
private List<String> getAllowedActionsForStep(WorkflowStep step, String userRole) {
    List<String> allowedActions = new ArrayList<>();

    // Check if role is allowed
    boolean roleAllowed = true;
    if (step.getAllowedRoles() != null && !step.getAllowedRoles().trim().isEmpty()) {
        String[] allowedRoles = step.getAllowedRoles().split(",");
        roleAllowed = false;
        for (String role : allowedRoles) {
            if (role.trim().equalsIgnoreCase(userRole)) {
                roleAllowed = true;
                break;
            }
        }
        if (!roleAllowed && userRole != null && ("BRANCH".equalsIgnoreCase(userRole.trim()) ||
                "BRANCHM".equalsIgnoreCase(userRole.trim()) || "BRANCHH".equalsIgnoreCase(userRole.trim()))) {
            for (String role : allowedRoles) {
                if ("BANK".equalsIgnoreCase(role.trim())) {
                    roleAllowed = true;
                    break;
                }
            }
        }
    }

    if (!roleAllowed) {
        return allowedActions; // Empty list if role not allowed
    }

    // Get allowed actions
    if (step.getAllowedActions() != null && !step.getAllowedActions().trim().isEmpty()) {
        String[] actions = step.getAllowedActions().split(",");
        for (String action : actions) {
            allowedActions.add(action.trim().toUpperCase());
        }
    } else {
        // If no restrictions, allow all standard actions
        allowedActions.add("NEXT");
        allowedActions.add("PASS");
        allowedActions.add("CANCEL");
        allowedActions.add("REJECT");
        allowedActions.add("EDIT");
        allowedActions.add("BACK");
    }

    return allowedActions;
}


private static String resolveStepDisplayName(WorkflowStep step) {
    if (step.getStepNameForUser() != null && !step.getStepNameForUser().isBlank()) {
        return step.getStepNameForUser().trim();
    }
    if (step.getStepName() != null && !step.getStepName().isBlank()) {
        return step.getStepName().trim();
    }
    return step.getStepCode();
}

private static String formatPermissionDeniedMessage(String userRole, WorkflowStep step) {
    return String.format(
            "دسترسی غیر مجاز  کاربر با نقش %s  تلاش میکند برای  وضعیت  %s را انجام دهد ",
            userRole, resolveStepDisplayName(step));
}

private boolean hasPermission(WorkflowStep step, String userRole, String actionType) {
    // Check if role is allowed
    if (step.getAllowedRoles() != null && !step.getAllowedRoles().trim().isEmpty()) {
        String[] allowedRoles = step.getAllowedRoles().split(",");
        boolean roleAllowed = false;
        for (String role : allowedRoles) {
            if (role.trim().equalsIgnoreCase(userRole)) {
                roleAllowed = true;
                break;
            }
        }
        // Branch (bank) users match steps configured for BANK only
        if (!roleAllowed && userRole != null && ("BRANCH".equalsIgnoreCase(userRole.trim())
                || "BRANCHM".equalsIgnoreCase(userRole.trim()) || "BRANCHH".equalsIgnoreCase(userRole.trim()))) {
            for (String role : allowedRoles) {
                if ("BANK".equalsIgnoreCase(role.trim())) {
                    roleAllowed = true;
                    break;
                }
            }
        }
        if (!roleAllowed) {
            return false;
        }
    }

    // Check if action is allowed
    if (step.getAllowedActions() != null && !step.getAllowedActions().trim().isEmpty()) {
        String[] allowedActions = step.getAllowedActions().split(",");
        for (String action : allowedActions) {
            if (action.trim().equalsIgnoreCase(actionType)) {
                return true;
            }
        }
        return false;
    }

    // If no restrictions, allow
    return true;
}
}

