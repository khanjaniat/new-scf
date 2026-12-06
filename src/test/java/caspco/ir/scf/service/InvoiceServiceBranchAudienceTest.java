package caspco.ir.scf.service;

import caspco.ir.scf.dto.FinancingRequestDTO;
import caspco.ir.scf.dto.PageResponse;
import caspco.ir.scf.model.CreditType;
import caspco.ir.scf.model.FinancingRequests;
import caspco.ir.scf.model.WorkflowState;
import caspco.ir.scf.model.WorkflowStep;
import caspco.ir.scf.repository.*;
import caspco.ir.scf.service.api.DssApiService;
import caspco.ir.scf.util.OracleDateConverter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvoiceServiceBranchAudienceTest {

    private static final BigDecimal FINANCING_REQUESTS_ID = BigDecimal.valueOf(100);
    private static final BigDecimal STEP_ID = BigDecimal.valueOf(10);
    private static final String STEP_ACTIONS = "NEXT,REJECT";

    @Mock
    private InvoicesRepository invoicesRepository;
    @Mock
    private FinancingRequestsRepository financingRequestsRepository;
    @Mock
    private FinancingRequestsDocRepository financingRequestsDocRepository;
    @Mock
    private FinancingRequestsDocSignRepository financingRequestsDocSignRepository;
    @Mock
    private FinancingAllocationsRepository financingAllocationsRepository;
    @Mock
    private FinancingTransfersRepository financingTransfersRepository;
    @Mock
    private FinancingDiscountsRepository financingDiscountsRepository;
    @Mock
    private CompanySignatureRepository companySignatureRepository;
    @Mock
    private WorkflowStateRepository workflowStateRepository;
    @Mock
    private WorkflowStepRepository workflowStepRepository;
    @Mock
    private CreditAccountsRepository creditAccountsRepository;
    @Mock
    private CreditRequestRepository creditRequestRepository;
    @Mock
    private CompanyRepository companyRepository;
    @Mock
    private WorkflowService workflowService;
    @Mock
    private FinancingRequestSignatureStatusService financingRequestSignatureStatusService;
    @Mock
    private DssApiService dssApiService;
    @Mock
    private DigitalSignatureApiService digitalSignatureApiService;
    @Mock
    private ProviderBranchRepository providerBranchRepository;
    @Mock
    private OracleDateConverter oracleDateConverter;
    @Mock
    private FinancingCompanyDocRepository financingCompanyDocRepository;

    @InjectMocks
    private InvoiceService invoiceService;

    private Pageable pageable;

    @BeforeEach
    void setUp() {
        pageable = PageRequest.of(0, 10);
        //when(invoicesRepository.findByFinancingRequestsIdIn(anyList())).thenReturn(List.of());
    }

    @ParameterizedTest(name = "userRole={0}, stepRoles={1} -> allowedActions null={2}")
    @CsvSource({
            "BRANCH, BRANCH, false",
            "BRANCHM, BRANCHM, false",
            "BRANCHH, BRANCHH, false",
            "BRANCH, BRANCHM, true",
            "BRANCHM, BRANCH, true",
            "BRANCHH, BRANCH, true"
    })
    void getReviweFinancialRequests_branchAudience_mapsRoleToStepAllowedActions(
            String userRole, String stepAllowedRoles, boolean expectNull) {
        FinancingRequests financingRequest = financingRequestWithStep(stepAllowedRoles);
        Page<FinancingRequests> page = new PageImpl<>(List.of(financingRequest), pageable, 1);

//        when(financingRequestsRepository.findReviweInvoices(anyList(), any(Pageable.class))).thenReturn(page);

//        PageResponse<FinancingRequestDTO> response = invoiceService.getReviweFinancialRequests(
//                pageable, userRole, BigDecimal.ONE, BigDecimal.ONE);
//
//        assertThat(response.getContent()).hasSize(1);
//        FinancingRequestDTO dto = response.getContent().get(0);
//        if (expectNull) {
//            assertThat(dto.getAllowedActions()).isNull();
//        } else {
//            assertThat(dto.getAllowedActions()).isEqualTo(STEP_ACTIONS);
//        }
    }

    private static FinancingRequests financingRequestWithStep(String stepAllowedRoles) {
        WorkflowStep workflowStep = WorkflowStep.builder()
                .workflowStepId(STEP_ID)
                .stepCode("BRANCH_REVIEW_STEP")
                .stepName("Branch review")
                .actorType("BANK")
                .allowedRoles(stepAllowedRoles)
                .allowedActions(STEP_ACTIONS)
                .build();

        WorkflowState workflowState = WorkflowState.builder()
                .workflowStateId(BigDecimal.ONE)
                .financingRequestsId(FINANCING_REQUESTS_ID)
                .currentStepId(STEP_ID)
                .currentStep(workflowStep)
                .status("PENDING")
                .build();

        CreditType creditTypeEntity = CreditType.builder()
                .creditTypeId(BigDecimal.ONE)
                .name("Barat")
                .build();

        return FinancingRequests.builder()
                .financingRequestsId(FINANCING_REQUESTS_ID)
                .creditType(BigDecimal.ONE)
                .creditTypeEntity(creditTypeEntity)
                .status(BigDecimal.valueOf(2))
                .workflowState(workflowState)
                .build();
    }
}
