package caspco.ir.scf.service;

import caspco.ir.scf.dto.CompanyType;
import caspco.ir.scf.model.Company;
import caspco.ir.scf.model.FinancingRequests;
import caspco.ir.scf.model.Notification;
import caspco.ir.scf.model.WorkflowStep;
import caspco.ir.scf.repository.CompanyRepository;
import caspco.ir.scf.repository.FinancingRequestsRepository;
import caspco.ir.scf.repository.NotificationRepository;
import caspco.ir.scf.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    private static final BigDecimal FINANCING_REQUESTS_ID = BigDecimal.valueOf(1000);
    private static final BigDecimal SELLER_COMPANY_ID = BigDecimal.valueOf(200);
    private static final String SELLER_MOBILE = "09123456789";
    private static final String SMS_MESSAGE = "Seller notification message";

    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private CompanyRepository companyRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ScfParamService scfParamService;
    @Mock
    private FinancingRequestsRepository financingRequestsRepository;

    @InjectMocks
    private NotificationService notificationService;

    private WorkflowStep nextStep;
    private Company sellerCompany;

    @BeforeEach
    void setUp() {
        nextStep = WorkflowStep.builder()
                .workflowStepId(BigDecimal.valueOf(10))
                .stepCode("SELLER_ACCEPT")
                .stepNameForUser("تایید فروشنده")
                .build();

        sellerCompany = Company.builder()
                .companyId(SELLER_COMPANY_ID)
                .companyType(CompanyType.LEGAL)
                .phone(SELLER_MOBILE)
                .build();
    }

    @Test
    void notifySellerOnWorkflowStep_skipsWhenParamMissing() {
        when(scfParamService.getParamValue("SELLER_ACCEPT")).thenReturn(null);

        notificationService.notifySellerOnWorkflowStep(FINANCING_REQUESTS_ID, nextStep);

        verify(notificationRepository, never()).save(any());
        verify(financingRequestsRepository, never()).findById(any());
    }

    @Test
    void notifySellerOnWorkflowStep_queuesSmsWhenParamPresentAndSellerMobileResolved() {
        when(scfParamService.getParamValue("SELLER_ACCEPT")).thenReturn(SMS_MESSAGE);
        when(financingRequestsRepository.findById(FINANCING_REQUESTS_ID))
                .thenReturn(Optional.of(FinancingRequests.builder()
                        .financingRequestsId(FINANCING_REQUESTS_ID)
                        .beneficiaryCompany(sellerCompany)
                        .build()));

        notificationService.notifySellerOnWorkflowStep(FINANCING_REQUESTS_ID, nextStep);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(captor.capture());
        Notification saved = captor.getValue();
        assertThat(saved.getType()).isEqualTo(BigDecimal.valueOf(2));
        assertThat(saved.getIsSend()).isEqualTo(BigDecimal.ZERO);
        assertThat(saved.getIsEnable()).isEqualTo(BigDecimal.ONE);
        assertThat(saved.getMessage()).isEqualTo(SMS_MESSAGE);
        assertThat(saved.getMobile()).isEqualTo(SELLER_MOBILE);
        assertThat(saved.getTitle()).isEqualTo("تایید فروشنده");
        assertThat(saved.getCompanyId()).isEqualTo(SELLER_COMPANY_ID);
        assertThat(saved.getCompany()).isSameAs(sellerCompany);
    }

    @Test
    void notifySellerOnWorkflowStep_skipsWhenSellerPhoneMissing() {
        sellerCompany.setPhone(null);
        when(scfParamService.getParamValue("SELLER_ACCEPT")).thenReturn(SMS_MESSAGE);
        when(financingRequestsRepository.findById(FINANCING_REQUESTS_ID))
                .thenReturn(Optional.of(FinancingRequests.builder()
                        .financingRequestsId(FINANCING_REQUESTS_ID)
                        .beneficiaryCompany(sellerCompany)
                        .build()));

        assertThatCode(() -> notificationService.notifySellerOnWorkflowStep(FINANCING_REQUESTS_ID, nextStep))
                .doesNotThrowAnyException();

        verify(notificationRepository, never()).save(any());
    }
}
