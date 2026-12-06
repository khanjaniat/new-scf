package caspco.ir.scf.service;

import caspco.ir.scf.model.CreditAccounts;
import caspco.ir.scf.model.FinancingRequests;
import caspco.ir.scf.model.WorkflowConfig;
import caspco.ir.scf.model.WorkflowState;
import caspco.ir.scf.model.WorkflowStep;
import caspco.ir.scf.model.WorkflowTransition;
import caspco.ir.scf.repository.*;
import caspco.ir.scf.util.OracleDateConverter;
import caspco.ir.scf.exception.BaseException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WorkflowServiceTest {

    private static final BigDecimal FINANCING_REQUESTS_ID = BigDecimal.valueOf(1000);
    private static final BigDecimal USER_ID = BigDecimal.ONE;
    private static final BigDecimal BRANCH_ID = BigDecimal.valueOf(10);
    private static final BigDecimal CREDIT_TYPE_ID = BigDecimal.valueOf(5);

    @Mock
    private WorkflowStepRepository workflowStepRepository;
    @Mock
    private WorkflowStateRepository workflowStateRepository;
    @Mock
    private WorkflowTransitionRepository workflowTransitionRepository;
    @Mock
    private WorkflowConfigRepository workflowConfigRepository;
    @Mock
    private WorkflowHistoryRepository workflowHistoryRepository;
    @Mock
    private FinancingRequestsRepository financingRequestsRepository;
    @Mock
    private OracleDateConverter oracleDateConverter;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private WorkflowService workflowService;

    private WorkflowState workflowState;
    private FinancingRequests financingRequest;
    private WorkflowConfig workflowConfig;

    @BeforeEach
    void setUp() {
        workflowService = new WorkflowService(
                workflowStepRepository,
                workflowStateRepository,
                workflowTransitionRepository,
                workflowConfigRepository,
                workflowHistoryRepository,
                financingRequestsRepository,
                oracleDateConverter,
                notificationService);
        workflowState = WorkflowState.builder()
                .workflowStateId(BigDecimal.ONE)
                .financingRequestsId(FINANCING_REQUESTS_ID)
                .status("PENDING")
                .build();

        financingRequest = FinancingRequests.builder()
                .financingRequestsId(FINANCING_REQUESTS_ID)
                .branchId(BRANCH_ID)
                .creditType(CREDIT_TYPE_ID)
                .status(BigDecimal.valueOf(2))
                .build();

        workflowConfig = WorkflowConfig.builder()
                .providerBranchId(BRANCH_ID)
                .creditTypeId(CREDIT_TYPE_ID)
                .isActive(BigDecimal.ONE)
                .build();

        when(workflowStateRepository.findByFinancingRequestsId(FINANCING_REQUESTS_ID))
                .thenReturn(Optional.of(workflowState));
        when(financingRequestsRepository.findById(FINANCING_REQUESTS_ID))
                .thenReturn(Optional.of(financingRequest));
        doReturn(Optional.of(workflowConfig)).when(workflowConfigRepository)
                .findByProviderBranchIdAndCreditTypeIdAndIsActive(any(), any(), any());
        doReturn(Optional.empty()).when(workflowConfigRepository)
                .findGenericByProviderBranchIdAndIsActive(any(), any());
        when(workflowStateRepository.save(any(WorkflowState.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(financingRequestsRepository.save(any(FinancingRequests.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(workflowHistoryRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @ParameterizedTest(name = "bankApprovalSteps={0} from step {1} routes to step {2}")
    @CsvSource({
            "3, 22, 23",
            "1, 22, 25",
            "2, 22, 23",
            "3, 23, 24",
            "2, 23, 25"
    })
    void transitionToNextStep_discountBankApprovalSteps_routesByCondition(
            int bankApprovalSteps, long fromStepId, long toStepId) {
        BigDecimal fromId = BigDecimal.valueOf(fromStepId);
        BigDecimal toId = BigDecimal.valueOf(toStepId);

        workflowConfig.setBankApprovalSteps(BigDecimal.valueOf(bankApprovalSteps));
        workflowState.setCurrentStepId(fromId);

        WorkflowStep currentStep = step(fromId, stepCodeFor(fromStepId), "BANK");
        WorkflowStep nextStep = step(toId, stepCodeFor(toStepId), "BANK");

        when(workflowStepRepository.findById(fromId)).thenReturn(Optional.of(currentStep));
        when(workflowStepRepository.findById(toId)).thenReturn(Optional.of(nextStep));
        when(workflowTransitionRepository.findActiveTransitionsFromStep(fromId))
                .thenReturn(transitionsFromStep(fromStepId));

        WorkflowState result = workflowService.transitionToNextStep(
                FINANCING_REQUESTS_ID, USER_ID, "NEXT", "approved");

        assertThat(result.getCurrentStepId()).isEqualTo(toId);
        assertThat(result.getStatus()).isEqualTo("PENDING");
    }

    @Test
    void transitionToNextStep_resolvesConfigFromCreditAccountsWhenRequestCreditTypeIsNull() {
        financingRequest.setCreditType(null);
        financingRequest.setCreditAccounts(CreditAccounts.builder()
                .creditType(CREDIT_TYPE_ID)
                .build());

        workflowConfig.setBankApprovalSteps(BigDecimal.valueOf(3));
        workflowState.setCurrentStepId(BigDecimal.valueOf(22));

        BigDecimal toId = BigDecimal.valueOf(23);
        WorkflowStep currentStep = step(BigDecimal.valueOf(22), "BANK_CHECK_21", "BANK");
        WorkflowStep nextStep = step(toId, "BANK_CHECK_22", "BANK");

        when(workflowStepRepository.findById(BigDecimal.valueOf(22))).thenReturn(Optional.of(currentStep));
        when(workflowStepRepository.findById(toId)).thenReturn(Optional.of(nextStep));
        when(workflowTransitionRepository.findActiveTransitionsFromStep(BigDecimal.valueOf(22)))
                .thenReturn(transitionsFromStep(22));

        WorkflowState result = workflowService.transitionToNextStep(
                FINANCING_REQUESTS_ID, USER_ID, "NEXT", "approved");

        assertThat(result.getCurrentStepId()).isEqualTo(toId);
        verify(workflowConfigRepository).findByProviderBranchIdAndCreditTypeIdAndIsActive(
                eq(BRANCH_ID), eq(CREDIT_TYPE_ID), eq(BigDecimal.ONE));
    }

    @Test
    void transitionToNextStep_throwsWhenNoConfigExistsForBranchAndCreditType() {
        doReturn(Optional.empty()).when(workflowConfigRepository)
                .findByProviderBranchIdAndCreditTypeIdAndIsActive(any(), any(), any());
        doReturn(Optional.empty()).when(workflowConfigRepository)
                .findGenericByProviderBranchIdAndIsActive(any(), any());

        workflowConfig.setBankApprovalSteps(BigDecimal.valueOf(3));
        workflowState.setCurrentStepId(BigDecimal.valueOf(22));

        WorkflowStep currentStep = step(BigDecimal.valueOf(22), "BANK_CHECK_21", "BANK");
        when(workflowStepRepository.findById(BigDecimal.valueOf(22))).thenReturn(Optional.of(currentStep));
        when(workflowTransitionRepository.findActiveTransitionsFromStep(BigDecimal.valueOf(22)))
                .thenReturn(transitionsFromStep(22));

        assertThatThrownBy(() -> workflowService.transitionToNextStep(
                FINANCING_REQUESTS_ID, USER_ID, "NEXT", "approved"))
                .isInstanceOf(BaseException.class)
                .hasMessage("فرایند گردش شعبه وجود ندارد");

        verify(workflowConfigRepository, never()).findByProviderBranchIdAndIsActive(any(), any());
        verify(notificationService, never()).notifySellerOnWorkflowStep(any(), any());
    }

    @Test
    void transitionToNextStep_notifiesSellerAfterSuccessfulTransition() {
        workflowState.setCurrentStepId(BigDecimal.valueOf(71));

        BigDecimal toId = BigDecimal.valueOf(72);
        WorkflowStep currentStep = step(BigDecimal.valueOf(71), "STEP_71", "BANK");
        WorkflowStep nextStep = WorkflowStep.builder()
                .workflowStepId(toId)
                .stepCode("SELLER_ACCEPT")
                .stepNameForUser("Seller accept")
                .actorType("SELLER")
                .build();

        when(workflowStepRepository.findById(BigDecimal.valueOf(71))).thenReturn(Optional.of(currentStep));
        when(workflowStepRepository.findById(toId)).thenReturn(Optional.of(nextStep));
        when(workflowTransitionRepository.findActiveTransitionsFromStep(BigDecimal.valueOf(71)))
                .thenReturn(List.of(alwaysTransition(71, 72, null)));

        workflowService.transitionToNextStep(FINANCING_REQUESTS_ID, USER_ID, "NEXT", "approved");

        verify(notificationService).notifySellerOnWorkflowStep(FINANCING_REQUESTS_ID, nextStep);
    }

    @Test
    void transitionToNextStep_matchesAlwaysTransitionWithNullActionType() {
        workflowState.setCurrentStepId(BigDecimal.valueOf(71));

        BigDecimal toId = BigDecimal.valueOf(72);
        WorkflowStep currentStep = step(BigDecimal.valueOf(71), "STEP_71", "BANK");
        WorkflowStep nextStep = step(toId, "STEP_72", "BANK");

        when(workflowStepRepository.findById(BigDecimal.valueOf(71))).thenReturn(Optional.of(currentStep));
        when(workflowStepRepository.findById(toId)).thenReturn(Optional.of(nextStep));
        when(workflowTransitionRepository.findActiveTransitionsFromStep(BigDecimal.valueOf(71)))
                .thenReturn(List.of(alwaysTransition(71, 72, null)));

        WorkflowState result = workflowService.transitionToNextStep(
                FINANCING_REQUESTS_ID, USER_ID, "NEXT", "approved");

        assertThat(result.getCurrentStepId()).isEqualTo(toId);
    }

    @Test
    void transitionToNextStep_matchesConditionalTransitionWithBlankActionType() {
        workflowConfig.setBankApprovalSteps(BigDecimal.valueOf(2));
        workflowState.setCurrentStepId(BigDecimal.valueOf(22));

        BigDecimal toId = BigDecimal.valueOf(23);
        WorkflowStep currentStep = step(BigDecimal.valueOf(22), "BANK_CHECK_21", "BANK");
        WorkflowStep nextStep = step(toId, "BANK_CHECK_22", "BANK");

        when(workflowStepRepository.findById(BigDecimal.valueOf(22))).thenReturn(Optional.of(currentStep));
        when(workflowStepRepository.findById(toId)).thenReturn(Optional.of(nextStep));
        when(workflowTransitionRepository.findActiveTransitionsFromStep(BigDecimal.valueOf(22)))
                .thenReturn(List.of(conditionalTransition(22, 25, " ", "BANK_APPROVAL_STEPS = 1"),
                        conditionalTransition(22, 23, "", "BANK_APPROVAL_STEPS >= 2")));

        WorkflowState result = workflowService.transitionToNextStep(
                FINANCING_REQUESTS_ID, USER_ID, "NEXT", "approved");

        assertThat(result.getCurrentStepId()).isEqualTo(toId);
    }

    @Test
    void processAction_editDiscount_matchesAlwaysTransitionWithUnsetActionType() {
        workflowState.setCurrentStepId(BigDecimal.valueOf(71));

        BigDecimal toId = BigDecimal.valueOf(72);
        WorkflowStep currentStep = step(BigDecimal.valueOf(71), "STEP_71", "BANK");
        WorkflowStep nextStep = step(toId, "STEP_72", "BANK");
        WorkflowTransition transition = alwaysTransition(71, 72, null);

        when(workflowStepRepository.findById(BigDecimal.valueOf(71))).thenReturn(Optional.of(currentStep));
        when(workflowStepRepository.findById(toId)).thenReturn(Optional.of(nextStep));
        when(workflowTransitionRepository.findActiveTransitionsFromStep(BigDecimal.valueOf(71)))
                .thenReturn(List.of(transition));
        when(workflowTransitionRepository.findActiveTransition(BigDecimal.valueOf(71), toId))
                .thenReturn(Optional.of(transition));

        WorkflowState result = workflowService.processAction(
                FINANCING_REQUESTS_ID, "EDITDISCOUNT", "BANK", USER_ID, "edit", null, null, BigDecimal.TEN);

        assertThat(result.getCurrentStepId()).isEqualTo(toId);
        assertThat(result.getStatus()).isEqualTo("PENDING");
        assertThat(result.getCompletedDate()).isNull();
    }

    private static String stepCodeFor(long stepId) {
        return switch ((int) stepId) {
            case 22 -> "BANK_CHECK_21";
            case 23 -> "BANK_CHECK_22";
            case 24 -> "BANK_CHECK_23";
            case 25 -> "THP2_SEPAM_CODE";
            default -> "STEP_" + stepId;
        };
    }

    private static List<WorkflowTransition> transitionsFromStep(long fromStepId) {
        if (fromStepId == 22) {
            return List.of(
                    conditionalTransition(22, 25, "NEXT", "BANK_APPROVAL_STEPS = 1"),
                    conditionalTransition(22, 23, "NEXT", "BANK_APPROVAL_STEPS >= 2"));
        }
        if (fromStepId == 23) {
            return List.of(
                    conditionalTransition(23, 25, "NEXT", "BANK_APPROVAL_STEPS = 2"),
                    conditionalTransition(23, 24, "NEXT", "BANK_APPROVAL_STEPS >= 3"));
        }
        throw new IllegalArgumentException("Unsupported from step: " + fromStepId);
    }

    private static WorkflowStep step(BigDecimal stepId, String stepCode, String actorType) {
        return WorkflowStep.builder()
                .workflowStepId(stepId)
                .stepCode(stepCode)
                .actorType(actorType)
                .build();
    }

    private static WorkflowTransition alwaysTransition(long fromStepId, long toStepId, String actionType) {
        return WorkflowTransition.builder()
                .fromStepId(BigDecimal.valueOf(fromStepId))
                .toStepId(BigDecimal.valueOf(toStepId))
                .actionType(actionType)
                .conditionType("ALWAYS")
                .build();
    }

    private static WorkflowTransition conditionalTransition(
            long fromStepId, long toStepId, String actionType, String conditionExpression) {
        return WorkflowTransition.builder()
                .fromStepId(BigDecimal.valueOf(fromStepId))
                .toStepId(BigDecimal.valueOf(toStepId))
                .actionType(actionType)
                .conditionType("CONDITIONAL")
                .conditionExpression(conditionExpression)
                .build();
    }
}
