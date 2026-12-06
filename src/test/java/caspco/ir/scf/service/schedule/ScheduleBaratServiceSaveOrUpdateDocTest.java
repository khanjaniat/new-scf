package caspco.ir.scf.service.schedule;

import caspco.ir.scf.config.ParsianProperties;
import caspco.ir.scf.model.FinancingRequestsDoc;
import caspco.ir.scf.repository.CompanyAccountsRepository;
import caspco.ir.scf.repository.CreditAccountsRepository;
import caspco.ir.scf.repository.FeePayRepository;
import caspco.ir.scf.repository.FinancingAllocationsRepository;
import caspco.ir.scf.repository.FinancingDiscountsRepository;
import caspco.ir.scf.repository.FinancingRequestsDocRepository;
import caspco.ir.scf.repository.FinancingRequestsDocSignRepository;
import caspco.ir.scf.repository.FinancingRequestsRepository;
import caspco.ir.scf.repository.FinancingTransfersRepository;
import caspco.ir.scf.repository.NotificationRepository;
import caspco.ir.scf.repository.ProviderBranchRepository;
import caspco.ir.scf.repository.UserRepository;
import caspco.ir.scf.repository.WorkflowStateRepository;
import caspco.ir.scf.service.WorkflowService;
import caspco.ir.scf.service.api.BaratExternalService;
import caspco.ir.scf.service.api.EghtesadApiService;
import caspco.ir.scf.service.api.ParsianApiService;
import caspco.ir.scf.util.BaratCallReferenceUtil;
import caspco.ir.scf.util.OracleDateConverter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScheduleBaratServiceSaveOrUpdateDocTest {

    private static final BigDecimal FINANCING_REQUESTS_ID = BigDecimal.valueOf(1001);
    private static final BigDecimal DOC_ID = BigDecimal.valueOf(55);

    @Mock
    private BaratExternalService baratExternalService;
    @Mock
    private FinancingTransfersRepository financingTransfersRepository;
    @Mock
    private FinancingDiscountsRepository financingDiscountsRepository;
    @Mock
    private EghtesadApiService eghtesadApiService;
    @Mock
    private WorkflowStateRepository workflowStateRepository;
    @Mock
    private FinancingRequestsRepository financingRequestsRepository;
    @Mock
    private ProviderBranchRepository providerBranchRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ParsianApiService parsianApiService;
    @Mock
    private OracleDateConverter oracleDateConverter;
    @Mock
    private WorkflowService workflowService;
    @Mock
    private FeePayRepository feePayRepository;
    @Mock
    private CompanyAccountsRepository companyAccountsRepository;
    @Mock
    private FinancingRequestsDocRepository financingRequestsDocRepository;
    @Mock
    private FinancingRequestsDocSignRepository financingRequestsDocSignRepository;
    @Mock
    private ParsianProperties parsianProperties;
    @Mock
    private FinancingAllocationsRepository financingAllocationsRepository;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private CreditAccountsRepository creditAccountsRepository;
    @Mock
    private BaratCallReferenceUtil baratCallReferenceUtil;

    @InjectMocks
    private ScheduleBaratService scheduleBaratService;

    private Method saveOrUpdateMethod;

    @BeforeEach
    void setUp() throws Exception {
        saveOrUpdateMethod = ScheduleBaratService.class
                .getDeclaredMethod("saveOrUpdateEnabledFinancingRequestsDoc", FinancingRequestsDoc.class);
        saveOrUpdateMethod.setAccessible(true);
    }

    @Test
    void whenNotExists_insertsNewEnabledDoc() throws Exception {
        FinancingRequestsDoc candidate = candidate("pdf-1", "draft-1", "req-1", "STATE-1", "SN-1");

        when(financingRequestsDocRepository.findByFinancingRequestsIdOrderByCreateDateDesc(FINANCING_REQUESTS_ID))
                .thenReturn(Collections.emptyList());

        saveOrUpdateMethod.invoke(scheduleBaratService, candidate);

        ArgumentCaptor<FinancingRequestsDoc> captor = ArgumentCaptor.forClass(FinancingRequestsDoc.class);
        verify(financingRequestsDocRepository).save(captor.capture());
        FinancingRequestsDoc saved = captor.getValue();
        assertThat(saved).isSameAs(candidate);
        assertThat(saved.getFinancingRequestsDocId()).isNull();
        assertThat(saved.getIsEnable()).isEqualByComparingTo(BigDecimal.ONE);
    }

    @Test
    void whenExistsEnabled_updatesSameRowAndKeepsEnabled() throws Exception {
        FinancingRequestsDoc enabled = storedDoc(BigDecimal.ONE, "old-pdf", "old-draft");

        when(financingRequestsDocRepository.findByFinancingRequestsIdOrderByCreateDateDesc(FINANCING_REQUESTS_ID))
                .thenReturn(List.of(enabled));

        saveOrUpdateMethod.invoke(scheduleBaratService,
                candidate("new-pdf", "draft-2", "req-2", "STATE-2", "SN-2"));

        ArgumentCaptor<FinancingRequestsDoc> captor = ArgumentCaptor.forClass(FinancingRequestsDoc.class);
        verify(financingRequestsDocRepository).save(captor.capture());

        FinancingRequestsDoc saved = captor.getValue();
        assertThat(saved.getFinancingRequestsDocId()).isEqualByComparingTo(DOC_ID);
        assertThat(saved.getIsEnable()).isEqualByComparingTo(BigDecimal.ONE);
        assertThat(saved.getDoc()).isEqualTo("new-pdf");
        assertThat(saved.getDraftId()).isEqualTo("draft-2");
        assertThat(saved.getRequestId()).isEqualTo("req-2");
        assertThat(saved.getState()).isEqualTo("STATE-2");
        assertThat(saved.getEndorsementSerialNumber()).isEqualTo("SN-2");
    }

    @Test
    void whenExistsDisabled_reusesSameRowAndReEnables() throws Exception {
        FinancingRequestsDoc disabled = storedDoc(BigDecimal.ZERO, "old-pdf", "old-draft");

        when(financingRequestsDocRepository.findByFinancingRequestsIdOrderByCreateDateDesc(FINANCING_REQUESTS_ID))
                .thenReturn(List.of(disabled));

        saveOrUpdateMethod.invoke(scheduleBaratService,
                candidate("new-pdf", "draft-2", "req-2", "STATE-2", "SN-2"));

        ArgumentCaptor<FinancingRequestsDoc> captor = ArgumentCaptor.forClass(FinancingRequestsDoc.class);
        verify(financingRequestsDocRepository).save(captor.capture());

        FinancingRequestsDoc saved = captor.getValue();
        assertThat(saved.getFinancingRequestsDocId()).isEqualByComparingTo(DOC_ID);
        assertThat(saved.getIsEnable()).isEqualByComparingTo(BigDecimal.ONE);
        assertThat(saved.getDoc()).isEqualTo("new-pdf");
        assertThat(saved.getSignDoc()).isEqualTo("sign-new");
        assertThat(saved.getDraftId()).isEqualTo("draft-2");
        assertThat(saved.getRequestId()).isEqualTo("req-2");
        assertThat(saved.getState()).isEqualTo("STATE-2");
        assertThat(saved.getEndorsementSerialNumber()).isEqualTo("SN-2");
        assertThat(saved.getModifyDate()).isNotNull();
    }

    @Test
    void lifecycle_insertThenDisableThenUpsert_reusesSameRowNeverSecondInsert() throws Exception {
        List<FinancingRequestsDoc> store = new ArrayList<>();

        when(financingRequestsDocRepository.findByFinancingRequestsIdOrderByCreateDateDesc(FINANCING_REQUESTS_ID))
                .thenAnswer(invocation -> new ArrayList<>(store));
        when(financingRequestsDocRepository.save(any(FinancingRequestsDoc.class)))
                .thenAnswer(invocation -> {
                    FinancingRequestsDoc doc = invocation.getArgument(0);
                    if (doc.getFinancingRequestsDocId() == null) {
                        doc.setFinancingRequestsDocId(DOC_ID);
                        store.clear();
                        store.add(doc);
                    } else {
                        store.replaceAll(existing ->
                                existing.getFinancingRequestsDocId().compareTo(doc.getFinancingRequestsDocId()) == 0
                                        ? doc
                                        : existing);
                        if (store.stream().noneMatch(e ->
                                e.getFinancingRequestsDocId().compareTo(doc.getFinancingRequestsDocId()) == 0)) {
                            store.add(doc);
                        }
                    }
                    return doc;
                });

        // 1) not exists → insert
        saveOrUpdateMethod.invoke(scheduleBaratService,
                candidate("pdf-1", "draft-1", "req-1", "STATE-1", "SN-1"));

        assertThat(store).hasSize(1);
        assertThat(store.get(0).getFinancingRequestsDocId()).isEqualByComparingTo(DOC_ID);
        assertThat(store.get(0).getIsEnable()).isEqualByComparingTo(BigDecimal.ONE);
        assertThat(store.get(0).getDraftId()).isEqualTo("draft-1");

        // 2) soft-disable (same as recovery paths: 30572 / 32503)
        FinancingRequestsDoc current = store.get(0);
        current.setDoc("");
        current.setSignDoc("");
        current.setDssSignDoc("");
        current.setFinalDoc("");
        current.setIsEnable(BigDecimal.ZERO);
        financingRequestsDocRepository.save(current);

        assertThat(store).hasSize(1);
        assertThat(store.get(0).getIsEnable()).isEqualByComparingTo(BigDecimal.ZERO);

        // 3) upsert after disable → same row, re-enabled
        saveOrUpdateMethod.invoke(scheduleBaratService,
                candidate("pdf-2", "draft-2", "req-2", "STATE-2", "SN-2"));

        assertThat(store).hasSize(1);
        FinancingRequestsDoc afterUpsert = store.get(0);
        assertThat(afterUpsert.getFinancingRequestsDocId()).isEqualByComparingTo(DOC_ID);
        assertThat(afterUpsert.getIsEnable()).isEqualByComparingTo(BigDecimal.ONE);
        assertThat(afterUpsert.getDoc()).isEqualTo("pdf-2");
        assertThat(afterUpsert.getDraftId()).isEqualTo("draft-2");
        assertThat(afterUpsert.getRequestId()).isEqualTo("req-2");
        assertThat(afterUpsert.getState()).isEqualTo("STATE-2");
        assertThat(afterUpsert.getEndorsementSerialNumber()).isEqualTo("SN-2");

        // 4) upsert again while enabled → still one row
        saveOrUpdateMethod.invoke(scheduleBaratService,
                candidate("pdf-3", "draft-3", "req-3", "STATE-3", "SN-3"));

        assertThat(store).hasSize(1);
        assertThat(store.get(0).getFinancingRequestsDocId()).isEqualByComparingTo(DOC_ID);
        assertThat(store.get(0).getIsEnable()).isEqualByComparingTo(BigDecimal.ONE);
        assertThat(store.get(0).getDoc()).isEqualTo("pdf-3");
        assertThat(store.get(0).getDraftId()).isEqualTo("draft-3");

        // insert once + disable save + 2 upserts = 4 saves; never a second PK
        verify(financingRequestsDocRepository, times(4)).save(any(FinancingRequestsDoc.class));
    }

    @Test
    void whenMultipleRowsExist_reusesLatestOnly() throws Exception {
        FinancingRequestsDoc older = FinancingRequestsDoc.builder()
                .financingRequestsDocId(BigDecimal.valueOf(1))
                .financingRequestsId(FINANCING_REQUESTS_ID)
                .isEnable(BigDecimal.ZERO)
                .build();
        FinancingRequestsDoc latest = FinancingRequestsDoc.builder()
                .financingRequestsDocId(BigDecimal.valueOf(2))
                .financingRequestsId(FINANCING_REQUESTS_ID)
                .isEnable(BigDecimal.ZERO)
                .build();

        when(financingRequestsDocRepository.findByFinancingRequestsIdOrderByCreateDateDesc(FINANCING_REQUESTS_ID))
                .thenReturn(List.of(latest, older));

        saveOrUpdateMethod.invoke(scheduleBaratService,
                candidate("pdf", "d", "r", "S", "SN"));

        ArgumentCaptor<FinancingRequestsDoc> captor = ArgumentCaptor.forClass(FinancingRequestsDoc.class);
        verify(financingRequestsDocRepository).save(captor.capture());
        assertThat(captor.getValue().getFinancingRequestsDocId()).isEqualByComparingTo(BigDecimal.valueOf(2));
        assertThat(captor.getValue().getIsEnable()).isEqualByComparingTo(BigDecimal.ONE);
    }

    private static FinancingRequestsDoc storedDoc(BigDecimal isEnable, String doc, String draftId) {
        return FinancingRequestsDoc.builder()
                .financingRequestsDocId(DOC_ID)
                .financingRequestsId(FINANCING_REQUESTS_ID)
                .doc(doc)
                .signDoc("old-sign")
                .signIsComplete(BigDecimal.ZERO)
                .isEnable(isEnable)
                .draftId(draftId)
                .requestId("old-req")
                .state("OLD")
                .endorsementSerialNumber("OLD-SN")
                .createDate(LocalDateTime.now().minusDays(1))
                .build();
    }

    private static FinancingRequestsDoc candidate(
            String pdf, String draftId, String requestId, String state, String serial) {
        return FinancingRequestsDoc.builder()
                .financingRequestsId(FINANCING_REQUESTS_ID)
                .doc(pdf)
                .signDoc("sign-new")
                .signIsComplete(BigDecimal.ZERO)
                .isEnable(BigDecimal.ONE)
                .draftId(draftId)
                .requestId(requestId)
                .state(state)
                .endorsementSerialNumber(serial)
                .createDate(LocalDateTime.now())
                .build();
    }
}
