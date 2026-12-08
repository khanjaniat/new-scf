package caspco.ir.scf.service.schedule;


import caspco.ir.scf.config.ParsianProperties;
import caspco.ir.scf.dto.*;
import caspco.ir.scf.model.*;
import caspco.ir.scf.repository.*;
import caspco.ir.scf.service.WorkflowService;
import caspco.ir.scf.service.api.BaratExternalService;
import caspco.ir.scf.service.api.EghtesadApiService;
import caspco.ir.scf.service.api.ParsianApiService;
import caspco.ir.scf.util.BaratCallReferenceUtil;
import caspco.ir.scf.util.OracleDateConverter;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Service
@AllArgsConstructor
@Slf4j
public class ScheduleBaratService {


    private final BaratExternalService baratExternalService;
    private final FinancingTransfersRepository financingTransfersRepository;
    private final FinancingDiscountsRepository financingDiscountsRepository;

    private final EghtesadApiService eghtesadApiService;

    private final WorkflowStateRepository workflowStateRepository;

    private final FinancingRequestsRepository financingRequestsRepository;

    private final ProviderBranchRepository providerBranchRepository;

    private final UserRepository userRepository;
    private final ParsianApiService parsianApiService;

    private final OracleDateConverter oracleDateConverter;

    private final WorkflowService workflowService;
    private final FeePayRepository feePayRepository;
    private final CompanyAccountsRepository companyAccountsRepository;
    private final FinancingRequestsDocRepository financingRequestsDocRepository;
    private final FinancingRequestsDocSignRepository financingRequestsDocSignRepository;

    private final ParsianProperties parsianProperties;


    private final FinancingAllocationsRepository financingAllocationsRepository;


    private final NotificationRepository notificationRepository;
    private final CreditAccountsRepository creditAccountsRepository;
    private final BaratCallReferenceUtil baratCallReferenceUtil;


    private static final int COMMISSION_MAX_RETRIES = 3;
    private static final Map<BigDecimal, AtomicInteger> commissionRetryCounter = new ConcurrentHashMap<>();
    /**
     * Stores the last sent (but unconfirmed) clientTrackingCode per financingRequestsId.
     */
    private static final Map<BigDecimal, String> commissionPendingTrackingCode = new ConcurrentHashMap<>();


    @Scheduled(
            initialDelayString = "${schedule.barat.endorsement.initial-delay-ms}",
            fixedDelayString = "${schedule.barat.endorsement.fixed-delay-ms}")
    @Transactional
    public void runBaratEndoresmentJob() {


        MDC.put("requestId", UUID.randomUUID().toString());
        try {


            List<WorkflowState> pendingForSepamCode = workflowStateRepository.findPendingForDiscountSepamCode();

            log.error("ScheduleBaratService runBaratEndoresmentJob  workflowState list Size= {}", pendingForSepamCode.size());

            if (pendingForSepamCode.isEmpty()) {
                return;
            }

            for (WorkflowState ws : pendingForSepamCode) {
                Optional<FinancingRequests> opt = financingRequestsRepository
                        .findByIdWithSellerAndBuyerCompany(ws.getFinancingRequestsId());

                if (opt.isEmpty()) {
                    continue;
                }

                FinancingRequests fr = opt.get();
                Company sellerCompany = fr.getBeneficiaryCompany();
                Company buyerCompany = fr.getCreditAccounts().getCompany();
                Company providerCompany = fr.getProviderCompany();
                Optional<User> providerUser = userRepository.findByCompanyIdAndNationalCode(
                        providerCompany.getCompanyId(), providerCompany.getNationalId());


                if (fr.getCreditAccounts() == null || fr.getCreditAccounts().getBranchId() == null) {
                    continue;
                }
                Optional<ProviderBranch> providerBranchbyId =
                        providerBranchRepository.findById(fr.getCreditAccounts().getBranchId());
                if (providerBranchbyId.isEmpty()) {
                    continue;
                }
                String senderBranchSwiftCode = providerBranchbyId.get().getBranchSwiftCode();

                Optional<User> sellerUser = Optional.empty();
                Optional<User> buyerUser = Optional.empty();
                if (sellerCompany.getCompanyType().getDbValue() == 1) {
                    sellerUser = userRepository.findByCompanyIdAndNationalCode(
                            sellerCompany.getCompanyId(), sellerCompany.getNationalId());
                } else {
                    sellerUser = userRepository.findFirstByCompanyIdOrderByUserIdAsc(sellerCompany.getCompanyId());
                }

                if (buyerCompany.getCompanyType().getDbValue() == 1) {
                    buyerUser = userRepository.findByCompanyIdAndNationalCode(
                            buyerCompany.getCompanyId(), buyerCompany.getNationalId());
                } else {
                    buyerUser = userRepository.findFirstByCompanyIdOrderByUserIdAsc(buyerCompany.getCompanyId());
                }

                /**
                 * root and parent request
                 */

                Optional<FinancingRequests> rootFinancingRequestsOpt =
                        financingRequestsRepository.findById(fr.getRootParentFinancingRequestsId());


                if (!rootFinancingRequestsOpt.isPresent()) {
                    return;
                }
                FinancingRequests rootFinancingRequests = rootFinancingRequestsOpt.get();


                Optional<FinancingRequests> parentFinancingRequestsOpt =
                        financingRequestsRepository.findById(fr.getParentFinancingRequestsId());


                if (!parentFinancingRequestsOpt.isPresent()) {
                    return;
                }
                FinancingRequests parnetFinancingRequests = parentFinancingRequestsOpt.get();


                BigDecimal workflowStepId = fr.getWorkflowState().getCurrentStep().getWorkflowStepId();


                //cbi get discount barat sepam code
                if (workflowStepId.compareTo(BigDecimal.valueOf(25)) == 0 || workflowStepId.compareTo(BigDecimal.valueOf(68)) == 0) {
                    processDiscountSepamCodeStep(fr, sellerCompany, buyerCompany, sellerUser, buyerUser, senderBranchSwiftCode,
                            parnetFinancingRequests, rootFinancingRequests, providerUser, providerCompany
                    );

                    // ethtsad set discount code endorsementRequest
                } else if (workflowStepId.compareTo(BigDecimal.valueOf(27)) == 0 || workflowStepId.compareTo(BigDecimal.valueOf(69)) == 0) {
                    processDiscountSepamCodeToEgthStep(fr, sellerCompany, buyerCompany, sellerUser, buyerUser, senderBranchSwiftCode, providerCompany, providerUser);
                    //endorsementFinalize
                } else if (workflowStepId.compareTo(BigDecimal.valueOf(29)) == 0 || workflowStepId.compareTo(BigDecimal.valueOf(71)) == 0) {
                    processEndoresmentFinalizeStep(fr, sellerCompany, buyerCompany, sellerUser, buyerUser, senderBranchSwiftCode, providerCompany, providerUser);
                }

            }
            log.error("ScheduleBaratService runBaratJob workflowState list Size= {} is finished!!!", pendingForSepamCode.size());
        } catch (Exception e) {
            log.error("ScheduleBaratService runBaratJob Exception={} ", e);
        }


    }

    //5 min * 60 sec *1000 milisec
//    @Scheduled(
//            initialDelayString = "${schedule.barat.commission.initial-delay-ms}",
//            fixedDelayString = "${schedule.barat.commission.fixed-delay-ms}")
//    @Transactional
//    public void runCommissionJob() {
//        MDC.put("requestId", UUID.randomUUID().toString());
//
//        try {
//
//
//            List<WorkflowState> pendingForSepamCode = workflowStateRepository.findPendingForCommission();
//
//            log.error("ScheduleBaratService runCommissionJob workflowState list Size= {}",
//                    pendingForSepamCode.size()
//            );
//
//            if (pendingForSepamCode.isEmpty()) {
//                return;
//            }
//
//            for (WorkflowState ws : pendingForSepamCode) {
//                Optional<FinancingRequests> opt = financingRequestsRepository
//                        .findByIdWithSellerAndBuyerCompany(ws.getFinancingRequestsId());
//
//                if (opt.isEmpty()) {
//                    continue;
//                }
//
//                FinancingRequests fr = opt.get();
//

    /// /                Company sellerCompany = fr.getBeneficiaryCompany();
//                Company buyerCompany = fr.getCreditAccounts().getCompany();
//
//                String accountNumber = "";
//                for (CompanyAccounts ca : buyerCompany.getCompanyAccounts()) {
//                    if (BigDecimal.ONE.equals(ca.getIsPrimary()) && ca.getAccountNumber() != null) {
//                        accountNumber = ca.getAccountNumber();
//                        break;
//                    }
//                }
//
//
//                Optional<FinancingRequests> rootFinancingRequestsOpt =
//                        financingRequestsRepository.findById(fr.getRootParentFinancingRequestsId());
//
//
//                if (!rootFinancingRequestsOpt.isPresent()) {
//                    return;
//                }
//
//
//                FinancingRequests rootFinancingRequests = rootFinancingRequestsOpt.get();
//
//
//                BigDecimal multiply = parsianProperties.getScftransferfee().multiply(fr.getApprovedAmount())
//                        .setScale(0, RoundingMode.UP);
//
//
//                // Step 1: if a previous call ended in an unknown state, inquiry its result first
//                String pendingCode = commissionPendingTrackingCode.get(fr.getFinancingRequestsId());
//                if (pendingCode != null) {
//                    log.error("runCommissionJob inquiry previous tracking code financingRequestsId={} pendingCode={}",
//                            fr.getFinancingRequestsId(), pendingCode);
//                    try {
//                        BaratElectronicInquiryPayCommissionResponse inquiryResponse =
//                                parsianApiService.getBaratElectronicInquiryPayCommissionRequestBlock(
//                                        BaratElectronicInquiryPayCommissionRequest.builder()
//                                                .clientTrackingCode(pendingCode)
//                                                .build());
//
//                        boolean confirmedByInquiry = inquiryResponse != null
//                                && inquiryResponse.getRequestTrackingDTOList() != null
//                                && !inquiryResponse.getRequestTrackingDTOList().isEmpty();
//
//                        if (confirmedByInquiry) {
//                            log.error("runCommissionJob inquiry confirmed previous payment financingRequestsId={}",
//                                    fr.getFinancingRequestsId());
//                            commissionPendingTrackingCode.remove(fr.getFinancingRequestsId());
//                            commissionRetryCounter.remove(fr.getFinancingRequestsId());
//                            workflowService.processAction(
//                                    fr.getFinancingRequestsId(),
//                                    "NEXT",
//                                    "SYSTEM",
//                                    BigDecimal.ZERO,
//                                    "برداشت کارمزد انتقال انجام شد",
//                                    null, null, null
//                            );
//                            continue;
//                        }
//                        // inquiry returned empty — previous payment truly did not go through, proceed to new call
//                        log.error("runCommissionJob inquiry returned empty for pendingCode={} financingRequestsId={} — will retry",
//                                pendingCode, fr.getFinancingRequestsId());
//
//                    } catch (Exception inquiryEx) {
//                        log.error("runCommissionJob inquiry failed financingRequestsId={} error={}",
//                                fr.getFinancingRequestsId(), inquiryEx.getMessage());
//                        // cannot confirm either way — skip this cycle, try inquiry again next run
//                        //continue;
//                    }
//                }
//
//                // Step 2: issue a new pay commission call
//                String commissionClientTrackingCode = System.currentTimeMillis() + fr.getFinancingRequestsId().toPlainString();
//
//                BaratElectronicPayCommissionRequest buildBaratElectronicPayCommissionRequest = BaratElectronicPayCommissionRequest.builder()
//                        .baratNumber(Long.valueOf(rootFinancingRequests.getSepamBaratNumber()))
//                        .externalRef(accountNumber)
//                        .amount(multiply)
//                        .clientTrackingCode(commissionClientTrackingCode)
//                        .branchCode(Integer.valueOf(rootFinancingRequests.getProviderBranch().getBranchCode()))
//                        .build();
//
//                // Store tracking code BEFORE the call so it is available for inquiry if the call throws
//                commissionPendingTrackingCode.put(fr.getFinancingRequestsId(), commissionClientTrackingCode);
//
//
//                try {
//                    BaratElectronicPayCommissionResponse baratElectronicPayCommissionResponse =
//                            parsianApiService.getbaratElectronicPayCommissionBlock(buildBaratElectronicPayCommissionRequest);
//
//                    boolean paymentSucceeded = baratElectronicPayCommissionResponse != null
//                            && baratElectronicPayCommissionResponse.getReference() != null
//                            && !baratElectronicPayCommissionResponse.getReference().isEmpty();
//
//                    if (paymentSucceeded) {
//
//                        fr.setCoreDocNo(baratElectronicPayCommissionResponse.getReference());
//                        fr.setCoreGranteeFee(String.valueOf(multiply));
//                        financingRequestsRepository.saveAndFlush(fr);
//
//                        commissionPendingTrackingCode.remove(fr.getFinancingRequestsId());
//                        commissionRetryCounter.remove(fr.getFinancingRequestsId());
//                        workflowService.processAction(
//                                fr.getFinancingRequestsId(),
//                                "NEXT",
//                                "SYSTEM",
//                                BigDecimal.ZERO,
//                                "استعلام شناسه مالیاتی موفق بود و منتظر تایید فروشنده میباشد",
//                                null, null, null
//                        );
//                    } else {
//                        // pendingCode remains in cache for inquiry on the next run
//                        int retryCount = commissionRetryCounter
//                                .computeIfAbsent(fr.getFinancingRequestsId(), k -> new AtomicInteger(0))
//                                .incrementAndGet();
//                        log.error("runCommissionJob commission payment failed financingRequestsId={} retryCount={}",
//                                fr.getFinancingRequestsId(), retryCount);
//
//                        if (retryCount > COMMISSION_MAX_RETRIES) {
//                            commissionPendingTrackingCode.remove(fr.getFinancingRequestsId());
//                            commissionRetryCounter.remove(fr.getFinancingRequestsId());
//                            workflowService.processAction(
//                                    fr.getFinancingRequestsId(),
//                                    "FAIL",
//                                    "SYSTEM",
//                                    BigDecimal.ZERO,
//                                    "برداشت کارمزد انتقال انجام نشد و به شعبه ارجاع شد",
//                                    null, null, null
//                            );
//                        }
//                    }
//                } catch (Exception e) {
//                    log.error("ScheduleBaratService runBaratJob Exception={} ", e);
//
//                    int retryCount = commissionRetryCounter
//                            .computeIfAbsent(fr.getFinancingRequestsId(), k -> new AtomicInteger(0))
//                            .incrementAndGet();
//                    log.error("runCommissionJob commission payment failed financingRequestsId={} retryCount={}",
//                            fr.getFinancingRequestsId(), retryCount);
//
//                    if (retryCount > COMMISSION_MAX_RETRIES) {
//                        commissionPendingTrackingCode.remove(fr.getFinancingRequestsId());
//                        commissionRetryCounter.remove(fr.getFinancingRequestsId());
//                        workflowService.processAction(
//                                fr.getFinancingRequestsId(),
//                                "FAIL",
//                                "SYSTEM",
//                                BigDecimal.ZERO,
//                                "برداشت کارمزد انتقال انجام نشد و به شعبه ارجاع شد",
//                                null, null, null
//                        );
//                    }
//                }
//
//
//            }
//        } catch (Exception e) {
//            log.error("ScheduleBaratService runBaratJob Exception={} ", e);
//        }
//
//    }

    //5 min * 60 sec *1000 milisec
    @Scheduled(
            initialDelayString = "${schedule.barat.commission.initial-delay-ms}",
            fixedDelayString = "${schedule.barat.commission.fixed-delay-ms}")
    @Transactional
    public void runCommissionJob() {
        MDC.put("requestId", UUID.randomUUID().toString());

        try {


            List<WorkflowState> pendingForSepamCode = workflowStateRepository.findPendingForCommission();

            log.error("ScheduleBaratService runCommissionJob workflowState list Size= {}",
                    pendingForSepamCode.size()
            );

            if (pendingForSepamCode.isEmpty()) {
                return;
            }

            for (WorkflowState ws : pendingForSepamCode) {
                Optional<FinancingRequests> opt = financingRequestsRepository
                        .findByIdWithSellerAndBuyerCompany(ws.getFinancingRequestsId());

                if (opt.isEmpty()) {
                    continue;
                }

                FinancingRequests fr = opt.get();

//                Company sellerCompany = fr.getBeneficiaryCompany();
                Company buyerCompany = fr.getCreditAccounts().getCompany();

                String accountNumber = "";
                for (CompanyAccounts ca : buyerCompany.getCompanyAccounts()) {
                    if (BigDecimal.ONE.equals(ca.getIsPrimary()) && ca.getAccountNumber() != null) {
                        accountNumber = ca.getAccountNumber();
                        break;
                    }
                }


                Optional<FinancingRequests> rootFinancingRequestsOpt =
                        financingRequestsRepository.findById(fr.getRootParentFinancingRequestsId());


                if (!rootFinancingRequestsOpt.isPresent()) {
                    return;
                }


                FinancingRequests rootFinancingRequests = rootFinancingRequestsOpt.get();


                BigDecimal multiply = parsianProperties.getScftransferfee().multiply(fr.getApprovedAmount())
                        .setScale(0, RoundingMode.UP);


                // Step 1: if a previous call ended in an unknown state, inquiry its result first
                String pendingCode = commissionPendingTrackingCode.get(fr.getFinancingRequestsId());
                if (pendingCode != null) {
                    log.error("runCommissionJob inquiry previous tracking code financingRequestsId={} pendingCode={}",
                            fr.getFinancingRequestsId(), pendingCode);
                    try {
                        BaratElectronicInquiryPayCommissionResponse inquiryResponse =
                                parsianApiService.getBaratElectronicInquiryPayCommissionRequestBlock(
                                        BaratElectronicInquiryPayCommissionRequest.builder()
                                                .clientTrackingCode(pendingCode)
                                                .build());

                        // Null body: uncertain — count failure, do not issue a new pay this cycle
                        if (inquiryResponse == null) {
                            log.error("runCommissionJob inquiry returned null financingRequestsId={} pendingCode={}",
                                    fr.getFinancingRequestsId(), pendingCode);
                            handleCommissionFailure(fr.getFinancingRequestsId());
                            continue;
                        }

                        boolean confirmedByInquiry = inquiryResponse.getRequestTrackingDTOList() != null
                                && !inquiryResponse.getRequestTrackingDTOList().isEmpty();

                        if (confirmedByInquiry) {
                            log.error("runCommissionJob inquiry confirmed previous payment financingRequestsId={}",
                                    fr.getFinancingRequestsId());
                            commissionPendingTrackingCode.remove(fr.getFinancingRequestsId());
                            commissionRetryCounter.remove(fr.getFinancingRequestsId());
                            workflowService.processAction(
                                    fr.getFinancingRequestsId(),
                                    "NEXT",
                                    "SYSTEM",
                                    BigDecimal.ZERO,
                                    "برداشت کارمزد انتقال انجام شد",
                                    null, null, null
                            );
                            continue;
                        }

                        // Empty list — previous payment truly did not go through; count and maybe re-pay
                        log.error("runCommissionJob inquiry returned empty for pendingCode={} financingRequestsId={} — will retry",
                                pendingCode, fr.getFinancingRequestsId());
                        if (handleCommissionFailure(fr.getFinancingRequestsId())) {
                            continue;
                        }
                        // under limit: fall through to issue a new pay call

                    } catch (Exception inquiryEx) {
                        log.error("runCommissionJob inquiry failed financingRequestsId={} error={}",
                                fr.getFinancingRequestsId(), inquiryEx.getMessage());
                        // Uncertain (incl. empty-body cast) — count failure, skip pay this cycle
                        handleCommissionFailure(fr.getFinancingRequestsId());
                        continue;
                    }
                }

                Integer branchCode = 5010;
                Optional<ProviderBranch> providerBranchbyId =
                        providerBranchRepository.findById(fr.getCreditAccounts().getBranchId());
                if (!providerBranchbyId.isEmpty()) {
                    branchCode = Integer.parseInt(providerBranchbyId.get().getBranchCode());
                }
                // Step 2: issue a new pay commission call
                String commissionClientTrackingCode = System.currentTimeMillis() + fr.getFinancingRequestsId().toPlainString();

                BaratElectronicPayCommissionRequest buildBaratElectronicPayCommissionRequest = BaratElectronicPayCommissionRequest.builder()
                        .baratNumber(Long.valueOf(rootFinancingRequests.getSepamBaratNumber()))
                        .externalRef(accountNumber)
                        .amount(multiply)
                        .clientTrackingCode(commissionClientTrackingCode)
                        .branchCode(branchCode)
                        .build();

                // Store tracking code BEFORE the call so it is available for inquiry if the call throws
                commissionPendingTrackingCode.put(fr.getFinancingRequestsId(), commissionClientTrackingCode);


                try {
                    BaratElectronicPayCommissionResponse baratElectronicPayCommissionResponse =
                            parsianApiService.getbaratElectronicPayCommissionBlock(buildBaratElectronicPayCommissionRequest);

                    boolean paymentSucceeded = baratElectronicPayCommissionResponse != null
                            && baratElectronicPayCommissionResponse.getReference() != null
                            && !baratElectronicPayCommissionResponse.getReference().isEmpty();

                    if (paymentSucceeded) {

                        fr.setCoreDocNo(baratElectronicPayCommissionResponse.getReference());
                        fr.setCoreGranteeFee(String.valueOf(multiply));
                        financingRequestsRepository.saveAndFlush(fr);

                        commissionPendingTrackingCode.remove(fr.getFinancingRequestsId());
                        commissionRetryCounter.remove(fr.getFinancingRequestsId());
                        workflowService.processAction(
                                fr.getFinancingRequestsId(),
                                "NEXT",
                                "SYSTEM",
                                BigDecimal.ZERO,
                                "برداشت کارمزد انتقال انجام شد",
                                null, null, null
                        );
                    } else {
                        // pendingCode remains in cache for inquiry on the next run
                        handleCommissionFailure(fr.getFinancingRequestsId());
                    }
                } catch (Exception e) {
                    log.error("ScheduleBaratService runBaratJob Exception={} ", e);
                    handleCommissionFailure(fr.getFinancingRequestsId());
                }


            }
        } catch (Exception e) {
            log.error("ScheduleBaratService runBaratJob Exception={} ", e);
        }

    }

    /**
     * Increments the commission retry counter for the FR. On reaching COMMISSION_MAX_RETRIES,
     * clears pending/retry maps and moves the workflow to FAIL.
     *
     * @return true if the FR was failed (max retries reached); false if under the limit
     */

    private boolean handleCommissionFailure(BigDecimal financingRequestsId) {
        int retryCount = commissionRetryCounter
                .computeIfAbsent(financingRequestsId, k -> new AtomicInteger(0))
                .incrementAndGet();
        log.error("runCommissionJob commission failed financingRequestsId={} retryCount={}",
                financingRequestsId, retryCount);

        if (retryCount >= COMMISSION_MAX_RETRIES) {
            commissionPendingTrackingCode.remove(financingRequestsId);
            commissionRetryCounter.remove(financingRequestsId);
            workflowService.processAction(
                    financingRequestsId,
                    "FAIL",
                    "SYSTEM",
                    BigDecimal.ZERO,
                    "برداشت کارمزد انتقال انجام نشد و به شعبه ارجاع شد",
                    null, null, null
            );
            return true;
        }
        return false;
    }

    //5 min * 60 sec *1000 milisec
    @Scheduled(
            initialDelayString = "${schedule.barat.job.initial-delay-ms}",
            fixedDelayString = "${schedule.barat.job.fixed-delay-ms}")
    @Transactional
    public void runBaratJob() {

        MDC.put("requestId", UUID.randomUUID().toString());
        try {


            List<WorkflowState> pendingForSepamCode = workflowStateRepository.findPendingForSepamCode();

            log.error("ScheduleBaratService runBaratJob workflowState list Size= {}", pendingForSepamCode.size());

            if (pendingForSepamCode.isEmpty()) {
                return;
            }

            for (WorkflowState ws : pendingForSepamCode) {
                Optional<FinancingRequests> opt = financingRequestsRepository
                        .findByIdWithSellerAndBuyerCompany(ws.getFinancingRequestsId());

                if (opt.isEmpty()) {
                    continue;
                }

                FinancingRequests fr = opt.get();
                Company sellerCompany = fr.getBeneficiaryCompany();
                Company buyerCompany = fr.getCreditAccounts().getCompany();
                Company providerCompany = fr.getProviderCompany();


                if (fr.getCreditAccounts() == null || fr.getCreditAccounts().getBranchId() == null) {
                    continue;
                }
                Optional<ProviderBranch> providerBranchbyId =
                        providerBranchRepository.findById(fr.getCreditAccounts().getBranchId());
                if (providerBranchbyId.isEmpty()) {
                    continue;
                }
                String senderBranchSwiftCode = providerBranchbyId.get().getBranchSwiftCode();

                Optional<User> sellerUser = Optional.empty();
                Optional<User> buyerUser = Optional.empty();
                if (sellerCompany.getCompanyType().getDbValue() == 1) {
                    sellerUser = userRepository.findByCompanyIdAndNationalCode(
                            sellerCompany.getCompanyId(), sellerCompany.getNationalId());
                } else {
                    sellerUser = userRepository.findFirstByCompanyIdOrderByUserIdAsc(sellerCompany.getCompanyId());
                }

                if (buyerCompany.getCompanyType().getDbValue() == 1) {
                    buyerUser = userRepository.findByCompanyIdAndNationalCode(
                            buyerCompany.getCompanyId(), buyerCompany.getNationalId());
                } else {
                    buyerUser = userRepository.findFirstByCompanyIdOrderByUserIdAsc(buyerCompany.getCompanyId());
                }


                BigDecimal workflowStepId = fr.getWorkflowState().getCurrentStep().getWorkflowStepId();

                //cbi get barat sepam code
                if (workflowStepId.compareTo(BigDecimal.valueOf(3)) == 0) {
                    processThp1SepamCodeStep(fr, sellerCompany, buyerCompany, sellerUser, buyerUser, senderBranchSwiftCode);

                    // ethtsad set payment data
                } else if (workflowStepId.compareTo(BigDecimal.valueOf(8)) == 0) {
                    processBuyerPayFeeToEghStep(
                            fr, sellerCompany, buyerCompany, providerCompany, sellerUser, buyerUser, senderBranchSwiftCode);
                    //   ethtsad finalize barat
                } else if (workflowStepId.compareTo(BigDecimal.valueOf(10)) == 0) {
                    processFinalCheckStep(fr, sellerCompany, buyerCompany);
                }

            }
            log.error("ScheduleBaratService runBaratJob workflowState list Size= {} is finished!!!!!!!!!", pendingForSepamCode.size());
        } catch (Exception e) {
            log.error("ScheduleBaratService runBaratJob Exception={} ", e);
        }


    }


    @Scheduled(
            initialDelayString = "${schedule.barat.cancel.initial-delay-ms}",
            fixedDelayString = "${schedule.barat.cancel.fixed-delay-ms}")
    @Transactional
    public void runBaratCancleJob() {


        List<CancelBaratDto> forCancleBarat = financingRequestsRepository.findForCancleBarat();
        if (forCancleBarat.size() > 0) {


            for (CancelBaratDto cancleFr : forCancleBarat) {
                //if send to eghtesad
                if (cancleFr.getRequestId() != null) {

                    PublishRequestCancelRequest buildPublishRequestCancelRequest =
                            PublishRequestCancelRequest.builder()
                                    .requestId(cancleFr.getRequestId())
                                    .nationalNumber(cancleFr.getNationalId())
                                    .build();


                    PublishRequestCancelResponse publishRequestCancelResponse =
                            eghtesadApiService.getpublishRequestCancel(buildPublishRequestCancelRequest);

                    if (publishRequestCancelResponse.getStatus().getStatusCode() == 200
                            && publishRequestCancelResponse.getResult().getStatus().getStatusCode() == 200
                            && Integer.parseInt(publishRequestCancelResponse.getResult().getData().getResCode()) == 1) {


                        // 4 -> 6
                        if (cancleFr.getFinancingRequest().getStatus().compareTo(BigDecimal.valueOf(4)) == 0) {
                            updateCancle(cancleFr.getFinancingRequest().getFinancingRequestsId(), BigDecimal.valueOf(6));

                            // 5 -> 7
                        } else if (cancleFr.getFinancingRequest().getStatus().compareTo(BigDecimal.valueOf(5)) == 0) {
                            updateCancle(cancleFr.getFinancingRequest().getFinancingRequestsId(), BigDecimal.valueOf(7));

                        }

                    }

                    // if send to cbi
                } else if (cancleFr.getFinancingRequest().getSepamBaratNumber() != null) {

                    if (cancleFr.getFinancingRequest().getCreditType().compareTo(BigDecimal.ONE) == 0) {


                        CancelBaratCodeRequest buildCancelBaratCodeRequest = CancelBaratCodeRequest.builder()
                                .baratCode(cancleFr.getFinancingRequest().getSepamBaratNumber())
                                .callReferenceId(baratCallReferenceUtil.generateCallReferenceId(
                                        cancleFr.getFinancingRequest().getFinancingRequestsId()))
                                .issuerNationalIdNumber(cancleFr.getNationalId())
                                .senderBranchSwiftCode(cancleFr.getBranchCode())
                                .issuerCustomerType(cancleFr.getCompanyType().getDbValue() == 1 ? "REAL" : "LEGAL")
                                .build();


                        GetBaratCodeResponse getBaratCodeResponse =
                                baratExternalService.getcancelCode(buildCancelBaratCodeRequest);

                        if ("BRT000".equals(getBaratCodeResponse.getRetCode()) || "BRT001".equals(getBaratCodeResponse.getRetCode())) {


                            // 4 -> 6
                            if (cancleFr.getFinancingRequest().getStatus().compareTo(BigDecimal.valueOf(4)) == 0) {
                                updateCancle(cancleFr.getFinancingRequest().getFinancingRequestsId(), BigDecimal.valueOf(6));

                                // 5 -> 7
                            } else if (cancleFr.getFinancingRequest().getStatus().compareTo(BigDecimal.valueOf(5)) == 0) {
                                updateCancle(cancleFr.getFinancingRequest().getFinancingRequestsId(), BigDecimal.valueOf(7));

                            }
                        }
                    } else {

                        RevokeTransferCodeRequest buildRevokeTransferCodeRequest = RevokeTransferCodeRequest.builder()
                                .callReferenceId(baratCallReferenceUtil.generateCallReferenceId(
                                        cancleFr.getFinancingRequest().getFinancingRequestsId()))
                                .issuerNationalIdNumber(cancleFr.getNationalId())
                                .senderBranchSwiftCode(cancleFr.getBranchCode())
                                .issuerCustomerType(cancleFr.getCompanyType().getDbValue() == 1 ? "REAL" : "LEGAL")
                                .amount(cancleFr.getFinancingRequest().getApprovedAmount())
                                .transferType(cancleFr.getFinancingRequest().getTransferType())
                                .transferId(BigDecimal.valueOf(Long.parseLong(cancleFr.getFinancingRequest().getSepamBaratNumber())))

                                .build();
                        GetBaratCodeResponse getBaratCodeResponse =
                                baratExternalService.getrevokeTransferCode(buildRevokeTransferCodeRequest);
                        if ("BRT000".equals(getBaratCodeResponse.getRetCode()) || "BRT001".equals(getBaratCodeResponse.getRetCode())) {


                            // 4 -> 6
                            if (cancleFr.getFinancingRequest().getStatus().compareTo(BigDecimal.valueOf(4)) == 0) {
                                updateCancle(cancleFr.getFinancingRequest().getFinancingRequestsId(), BigDecimal.valueOf(6));

                                // 5 -> 7
                            } else if (cancleFr.getFinancingRequest().getStatus().compareTo(BigDecimal.valueOf(5)) == 0) {
                                updateCancle(cancleFr.getFinancingRequest().getFinancingRequestsId(), BigDecimal.valueOf(7));

                            }
                        }

                    }


                    //else not do not  any thing
                } else {
                    // 4 -> 6
                    if (cancleFr.getFinancingRequest().getStatus().compareTo(BigDecimal.valueOf(4)) == 0) {
                        updateCancle(cancleFr.getFinancingRequest().getFinancingRequestsId(), BigDecimal.valueOf(6));

                        // 5 -> 7
                    } else if (cancleFr.getFinancingRequest().getStatus().compareTo(BigDecimal.valueOf(5)) == 0) {
                        updateCancle(cancleFr.getFinancingRequest().getFinancingRequestsId(), BigDecimal.valueOf(7));

                    }
                }


            }

        }

    }

    private void updateCancle(BigDecimal financialRequestId, BigDecimal status) {
        financingRequestsRepository.updatefinancingRequestsIdStatus(financialRequestId, status);
    }

    /**
     * THP2_SEPAM_CODE — workflow step id 23
     */
    private void processDiscountSepamCodeToEgthStep(
            FinancingRequests fr,
            Company sellerCompany,
            Company buyerCompany,
            Optional<User> sellerUser,
            Optional<User> buyerUser,
            String senderBranchSwiftCode,
            Company providerCompany,
            Optional<User> providerUser
    ) throws Exception {

        log.error("ScheduleBaratService runBaratEndoresmentJob THP2_SEMAP_CODE_TO_EGH(27) TRANSFER_SEMAP_CODE_TO_EGH(69) FinancingRequestsId= {}",
                fr.getFinancingRequestsId());

        Optional<FinancingRequests> rootFinancingRequestsOpt =
                financingRequestsRepository.findById(fr.getRootParentFinancingRequestsId());


        if (!rootFinancingRequestsOpt.isPresent()) {
            return;
        }


        FinancingRequests rootFinancingRequests = rootFinancingRequestsOpt.get();


        CompanyAccounts buyerCompanyIdAndStatusAndIsPrimary =
                companyAccountsRepository.findByCompanyIdAndStatusAndIsPrimary(buyerCompany.getCompanyId(), BigDecimal.ONE, BigDecimal.ONE);

        CompanyAccounts sellerCompanyIdAndStatusAndIsPrimary =
                companyAccountsRepository.findByCompanyIdAndStatusAndIsPrimary(sellerCompany.getCompanyId(), BigDecimal.ONE, BigDecimal.ONE);

        CompanyAccounts providerCompanyIdAndStatusAndIsPrimary =
                companyAccountsRepository.findByCompanyIdAndStatusAndIsPrimary(providerCompany.getCompanyId(), BigDecimal.ONE, BigDecimal.ONE);


        FinancingRequestsDoc financingRequestsDoc = financingRequestsDocRepository
                .findTopByFinancingRequestsIdAndIsEnableOrderByCreateDateDesc(rootFinancingRequests.getFinancingRequestsId(), BigDecimal.ONE)
                .orElseThrow(() -> new IllegalStateException(
                        "FinancingRequestsDoc not found for financingRequestsId=" + fr.getFinancingRequestsId()));
        EndorsementRequest request;

        String endorsementSerialNumberByRootParentId =
                financingRequestsDocRepository.findEndorsementSerialNumberByRootParentId(rootFinancingRequests.getFinancingRequestsId());

        if (fr.getCreditType().compareTo(BigDecimal.valueOf(5)) == 0) {

            request = EndorsementRequest.fromFinancingRequest(fr, sellerCompany, providerCompany, sellerUser, providerUser,
                    senderBranchSwiftCode, oracleDateConverter, rootFinancingRequests, providerCompanyIdAndStatusAndIsPrimary, sellerCompanyIdAndStatusAndIsPrimary
                    , financingRequestsDoc, endorsementSerialNumberByRootParentId);

        } else {


            request = EndorsementRequest.fromFinancingRequest(fr, buyerCompany, sellerCompany, buyerUser, sellerUser,
                    senderBranchSwiftCode, oracleDateConverter, rootFinancingRequests, buyerCompanyIdAndStatusAndIsPrimary, sellerCompanyIdAndStatusAndIsPrimary
                    , financingRequestsDoc, endorsementSerialNumberByRootParentId);
        }

        log.error("ScheduleBaratService runBaratEndoresmentJob THP2_SEMAP_CODE_TO_EGH(27)  TRANSFER_SEMAP_CODE_TO_EGH(69) for FinancingRequestsId={}, request ={}",
                fr.getFinancingRequestsId(),
                new ObjectMapper().writeValueAsString(request));

        EndorsementResponse endorsementResponse = eghtesadApiService.getEndorsementRequest(request);

        if (endorsementResponse.getStatus().getStatusCode() == 200
                && endorsementResponse.getResult().getStatus().getStatusCode() == 200
        ) {


            if (Integer.parseInt(endorsementResponse.getResult().getData().getResCode()) == 1) {

                FinancingRequestsDoc buildFinancingRequestsDoc = FinancingRequestsDoc.builder()
                        .financingRequestsId(fr.getFinancingRequestsId())
                        .createDate(LocalDateTime.now())
                        .doc(endorsementResponse.getResult().getData().getInfo().getUnSignedPdf())
                        .signDoc(endorsementResponse.getResult().getData().getInfo().getUnSignedPdf())
                        .signIsComplete(BigDecimal.ZERO)
                        .isEnable(BigDecimal.ONE)
                        .draftId("")
                        .requestId(endorsementResponse.getResult().getData().getInfo().getRequestId())
                        .state("E")
                        .endorsementSerialNumber(endorsementResponse.getResult().getData().getInfo().getEndorsementSerialnumber())
                        .build();

                saveOrUpdateEnabledFinancingRequestsDoc(buildFinancingRequestsDoc);

                workflowService.processAction(
                        fr.getFinancingRequestsId(),
                        "NEXT",
                        "SYSTEM",
                        BigDecimal.ZERO,
                        "تاییدیه پرداخت حق تمبر مالیاتی برای وزارت اقتصاد ارسال شد",
                        null,
                        null,
                        null
                );


            } else {

                //get pdf for sign
                if (Integer.parseInt(endorsementResponse.getResult().getData().getResCode()) == 32670) {

                    RequestInfoRequest buildRequestInfoRequest = RequestInfoRequest.builder()
                            .draftId(request.getDraftId())
                            .build();

                    RequestInfoResponse requestInfo = eghtesadApiService.getRequestInfo(buildRequestInfoRequest);

                    if (requestInfo.getStatus().getStatusCode() == 200
                            && requestInfo.getResult().getStatus().getStatusCode() == 200) {

                        if (Integer.parseInt(requestInfo.getResult().getData().getResCode()) == 1) {

                            FinancingRequestsDoc buildFinancingRequestsDoc = FinancingRequestsDoc.builder()
                                    .financingRequestsId(fr.getFinancingRequestsId())
                                    .createDate(LocalDateTime.now())
                                    .doc(requestInfo.getResult().getData().getInfo().getUnSignedPdf())
                                    .signDoc(requestInfo.getResult().getData().getInfo().getUnSignedPdf())
                                    .signIsComplete(BigDecimal.ZERO)
                                    .isEnable(BigDecimal.ONE)
                                    .draftId("")
                                    .requestId(endorsementResponse.getResult().getData().getInfo().getRequestId())
                                    .state("E")
                                    .endorsementSerialNumber(endorsementResponse.getResult().getData().getInfo().getEndorsementSerialnumber())
                                    .build();

                            saveOrUpdateEnabledFinancingRequestsDoc(buildFinancingRequestsDoc);

                            workflowService.processAction(
                                    fr.getFinancingRequestsId(),
                                    "NEXT",
                                    "SYSTEM",
                                    BigDecimal.ZERO,
                                    "دریافت پیش نویس از وزارت افتصاد انجام شد",
                                    null,
                                    null,
                                    null
                            );


                        }

                    }


                } else if (Integer.parseInt(endorsementResponse.getResult().getData().getResCode()) == 32660) {
                    fr.setStatus(BigDecimal.valueOf(4));
                    financingRequestsRepository.save(fr);
                }
            }


        }
    }

    /**
     * THP2_SEPAM_CODE — workflow step id 23
     * TRANSFER_FINAL_CHECK — workflow step id 69
     */
    @Transactional
    protected void processEndoresmentFinalizeStep(
            FinancingRequests fr,
            Company sellerCompany,
            Company buyerCompany,
            Optional<User> sellerUser,
            Optional<User> buyerUser,
            String senderBranchSwiftCode,
            Company providerCompany,
            Optional<User> providerUser
    ) throws Exception {

        log.error("ScheduleBaratService runBaratEndoresmentJob DISCOUNT_FINAL_CHECK(29)  TRANSFER_FINAL_CHECK(69) FinancingRequestsId= {}", fr.getFinancingRequestsId());


        FinancingRequestsDoc financingRequestsDoc = financingRequestsDocRepository
                .findTopByFinancingRequestsIdAndIsEnableOrderByCreateDateDesc(fr.getFinancingRequestsId(), BigDecimal.ONE)
                .orElseThrow(() -> new IllegalStateException(
                        "No enabled FinancingRequestsDoc for financingRequestsId=" + fr.getFinancingRequestsId()));


        Optional<FinancingRequests> parentFinancingRequestsOpt =
                financingRequestsRepository.findById(fr.getParentFinancingRequestsId());


        if (!parentFinancingRequestsOpt.isPresent()) {
            return;
        }
        FinancingRequests parentFinancingRequests = parentFinancingRequestsOpt.get();


        String signDocPhase1 = baratCallReferenceUtil.dssSign(financingRequestsDoc.getSignDoc(), fr.getFinancingRequestsId());

        if (signDocPhase1 == null) {
            return;
        }

        String signDocPhase2 = baratCallReferenceUtil.dssSign(signDocPhase1, fr.getFinancingRequestsId());

        if (signDocPhase2 == null) {
            return;
        }

        EndorsementFinalizeRequest buildEndorsementFinalizeRequest = EndorsementFinalizeRequest.builder()
                .signedPdf(signDocPhase2)
                .requestId(financingRequestsDoc.getRequestId())
                .build();


        EndorsementFinalizeResponse endorsementFinalize =
                eghtesadApiService.getEndorsementFinalize(buildEndorsementFinalizeRequest);


        if (endorsementFinalize.getStatus().getStatusCode() == 200
                && endorsementFinalize.getResult().getStatus().getStatusCode() == 200) {


            if (Integer.parseInt(endorsementFinalize.getResult().getData().getResCode()) == 1) {

                financingRequestsDoc.setFinalDoc(endorsementFinalize.getResult().getData().getInfo().getMultiSignedPdf());
                financingRequestsDoc.setDssSignDoc(signDocPhase2);
                financingRequestsDocRepository.save(financingRequestsDoc);


                FinancingAllocations byFinancingRequestsId =
                        financingAllocationsRepository.findByFinancingRequestsId(parentFinancingRequests.getFinancingRequestsId());

                byFinancingRequestsId.setRemainingAmount(byFinancingRequestsId.getRemainingAmount().subtract(fr.getApprovedAmount()));
                byFinancingRequestsId.setModifyDate(LocalDateTime.now());

                financingAllocationsRepository.saveAndFlush(byFinancingRequestsId);

                FinancingAllocations buildFinancingAllocations = FinancingAllocations.builder()
                        .financingRequestsId(fr.getFinancingRequestsId())
                        .allocationStatus(BigDecimal.ONE)
                        .levelNo(BigDecimal.ONE)
                        .parentAllocationId(fr.getParentFinancingRequestsId())
                        .rootAllocationId(fr.getRootParentFinancingRequestsId())
                        .originalAmount(fr.getApprovedAmount())
                        .remainingAmount(fr.getApprovedAmount())
                        .beneficiaryCompanyId(sellerCompany.getCompanyId())
                        .originalAmount(fr.getApprovedAmount())
                        .build();


                FinancingAllocations saveFinancingAllocations = financingAllocationsRepository.save(buildFinancingAllocations);


                if (fr.getCreditType().compareTo(BigDecimal.valueOf(4)) == 0) {

                    FinancingTransfers buildFinancingTransfers = FinancingTransfers.builder()
                            .financingRequestId(fr.getFinancingRequestsId())
                            .fromAllocationId(saveFinancingAllocations.getFinancingAllocationsId())
                            .toSellerId(sellerCompany.getCompanyId())
                            .transferAmount(fr.getApprovedAmount())
                            .transferDate(LocalDateTime.now())
                            .build();

                    financingTransfersRepository.saveAndFlush(buildFinancingTransfers);
                } else {
                    FinancingDiscounts buildFinancingDiscounts = FinancingDiscounts.builder()
                            .financingRequestId(fr.getFinancingRequestsId())
                            .allocationId(saveFinancingAllocations.getFinancingAllocationsId())
                            .providerId(BigDecimal.ONE)
                            .discountAmount(fr.getApprovedAmount())
                            .discountRate(BigDecimal.ZERO)
                            .netPaidAmount(BigDecimal.ZERO)
                            .discountDate(LocalDateTime.now())
                            .build();

                    financingDiscountsRepository.saveAndFlush(buildFinancingDiscounts);
                }

                workflowService.processAction(
                        fr.getFinancingRequestsId(),
                        "NEXT",
                        "SYSTEM",
                        BigDecimal.ZERO,
                        "نهایی سازی ظهرنویسی برات و دریافت فایل نهایی برات سپامی",
                        null,
                        null,
                        null
                );


            } else if (Integer.parseInt(endorsementFinalize.getResult().getData().getResCode()) == 32501) {


                FinancingRequestsDoc financingRequestsDocParent = financingRequestsDocRepository
                        .findTopByFinancingRequestsIdAndIsEnableOrderByCreateDateDesc(fr.getRootParentFinancingRequestsId(), BigDecimal.ONE)
                        .orElseThrow(() -> new IllegalStateException(
                                "No enabled FinancingRequestsDoc for financingRequestsId=" + fr.getFinancingRequestsId()));


                DocumentFetchRequest buildDocumentFetchRequest = DocumentFetchRequest.builder()
                        .docType("E")
                        .draftId(financingRequestsDocParent.getDraftId())
                        .nationalNumber(buyerCompany.getNationalId())
                        .build();
                DocumentFetchResponse documentFetchResponse = eghtesadApiService.getdocumentFetch(buildDocumentFetchRequest);

                if (documentFetchResponse.getStatus().getStatusCode() == 200
                        && documentFetchResponse.getResult().getStatus().getStatusCode() == 200
                        && Integer.parseInt(documentFetchResponse.getResult().getData().getResCode()) == 1) {


                    financingRequestsDoc.setFinalDoc(documentFetchResponse.getResult().getData().getInfo().getMultiSignedPdf());
                    financingRequestsDoc.setDssSignDoc(signDocPhase2);
                    financingRequestsDocRepository.save(financingRequestsDoc);


                    FinancingAllocations byFinancingRequestsId =
                            financingAllocationsRepository.findByFinancingRequestsId(parentFinancingRequests.getFinancingRequestsId());


                    byFinancingRequestsId.setRemainingAmount(byFinancingRequestsId.getRemainingAmount().subtract(fr.getApprovedAmount()));
                    byFinancingRequestsId.setModifyDate(LocalDateTime.now());

                    financingAllocationsRepository.saveAndFlush(byFinancingRequestsId);


                    FinancingAllocations buildFinancingAllocations = FinancingAllocations.builder()
                            .financingRequestsId(fr.getFinancingRequestsId())
                            .allocationStatus(BigDecimal.ONE)
                            .levelNo(BigDecimal.ONE)
                            .parentAllocationId(fr.getParentFinancingRequestsId())
                            .rootAllocationId(fr.getRootParentFinancingRequestsId())
                            .originalAmount(fr.getApprovedAmount())
                            .remainingAmount(fr.getApprovedAmount())
                            .beneficiaryCompanyId(sellerCompany.getCompanyId())
                            .originalAmount(fr.getApprovedAmount())
                            .build();


                    FinancingAllocations saveFinancingAllocations = financingAllocationsRepository.save(buildFinancingAllocations);


                    if (fr.getCreditType().compareTo(BigDecimal.valueOf(4)) == 0) {

                        FinancingTransfers buildFinancingTransfers = FinancingTransfers.builder()
                                .financingRequestId(fr.getFinancingRequestsId())
                                .fromAllocationId(saveFinancingAllocations.getFinancingAllocationsId())
                                .toSellerId(sellerCompany.getCompanyId())
                                .transferAmount(fr.getApprovedAmount())
                                .transferDate(LocalDateTime.now())
                                .build();

                        financingTransfersRepository.saveAndFlush(buildFinancingTransfers);
                    } else {
                        FinancingDiscounts buildFinancingDiscounts = FinancingDiscounts.builder()
                                .financingRequestId(fr.getFinancingRequestsId())
                                .allocationId(saveFinancingAllocations.getFinancingAllocationsId())
                                .providerId(BigDecimal.ONE)
                                .discountAmount(fr.getApprovedAmount())
                                .discountRate(BigDecimal.ZERO)
                                .netPaidAmount(BigDecimal.ZERO)
                                .discountDate(LocalDateTime.now())
                                .build();

                        financingDiscountsRepository.saveAndFlush(buildFinancingDiscounts);
                    }


                    workflowService.processAction(
                            fr.getFinancingRequestsId(),
                            "NEXT",
                            "SYSTEM",
                            BigDecimal.ZERO,
                            "نهایی سازی ظهرنویسی برات و دریافت فایل نهایی برات سپامی",
                            null,
                            null,
                            null
                    );


                }


//                //get transfer code
//                processDiscountSepamCodeStep(fr, sellerCompany, buyerCompany, sellerUser, buyerUser, senderBranchSwiftCode);
//
//                // ethtsad set discount code endorsementRequest
//                processDiscountSepamCodeToEgthStep(fr, sellerCompany, buyerCompany, sellerUser, buyerUser, senderBranchSwiftCode);

                //اين پيش نويس متعلق به روز جاری نيست و بايد پيش نويس جديد دريافت شود درخواست مورد نظر شما قبلا منقضی شده است
            } else if (Integer.parseInt(endorsementFinalize.getResult().getData().getResCode()) == 30572 ||
                    Integer.parseInt(endorsementFinalize.getResult().getData().getResCode()) == 31506) {


                workflowService.processAction(
                        fr.getFinancingRequestsId(),
                        "BACK",
                        "SYSTEM",
                        BigDecimal.ZERO,
                        "اين پيش نويس متعلق به روز جاری نيست و بايد پيش نويس جديد دريافت شود",
                        null,
                        null,
                        null
                );

                financingRequestsDoc.setSignDoc("");
                financingRequestsDoc.setDoc("");
                financingRequestsDoc.setDssSignDoc("");
                financingRequestsDoc.setFinalDoc("");
                financingRequestsDoc.setIsEnable(BigDecimal.ZERO);

                financingRequestsDocRepository.save(financingRequestsDoc);

                financingRequestsDocSignRepository.disableAllSignRowsForFinancingRequest(fr.getFinancingRequestsId());


                processDiscountSepamCodeToEgthStep(fr, sellerCompany, buyerCompany, sellerUser, buyerUser, senderBranchSwiftCode, providerCompany,
                        providerUser);


                sendNotification(
                        buyerCompany.getUsers().get(0).getMobile(),
                        "با توحه به عدم تایید قرارداد، لطفا نیست به امضای مجدد قرارداد اقدام نمایید",
                        "امضای قرارداد برات سپامی",
                        buyerCompany
                );

            } else if (Integer.parseInt(endorsementFinalize.getResult().getData().getResCode()) == 32503) {

                financingRequestsDoc.setSignDoc("");
                financingRequestsDoc.setDoc("");
                financingRequestsDoc.setDssSignDoc("");
                financingRequestsDoc.setFinalDoc("");
                financingRequestsDoc.setIsEnable(BigDecimal.ZERO);

                financingRequestsDocRepository.save(financingRequestsDoc);

                financingRequestsDocSignRepository.disableAllSignRowsForFinancingRequest(fr.getFinancingRequestsId());

                // Back 2 steps to SEPAM (29→25 or 71→68); next job run picks up processDiscountSepamCodeStep
//                BigDecimal currentStepId = fr.getWorkflowState().getCurrentStepId();
//                BigDecimal sepamStepId = BigDecimal.valueOf(68);
                BigDecimal sepamStepId;
                if (fr.getCreditType().compareTo(BigDecimal.valueOf(4)) == 0) {
                    sepamStepId = BigDecimal.valueOf(68);
                } else {
                    sepamStepId = BigDecimal.valueOf(25);
                }

                workflowService.transitionToStep(
                        fr.getFinancingRequestsId(),
                        sepamStepId,
                        BigDecimal.ZERO,
                        "BACK",
                        "اين پيش نويس متعلق به روز جاری نيست و بايد پيش نويس جديد دريافت شود",
                        null,
                        null
                );

                sendNotification(
                        buyerCompany.getUsers().get(0).getMobile(),
                        "با توحه به عدم تایید قرارداد، لطفا نیست به امضای مجدد قرارداد اقدام نمایید",
                        "امضای قرارداد برات سپامی",
                        buyerCompany
                );

            }

        }


    }


    /**
     * THP2_SEPAM_CODE — workflow step id 23
     * TRANSFER_SEMAP_CODE  tep id 68
     */
    private void processDiscountSepamCodeStep(
            FinancingRequests fr,
            Company sellerCompany,
            Company buyerCompany,
            Optional<User> sellerUser,
            Optional<User> buyerUser,
            String senderBranchSwiftCode,
            FinancingRequests parnetFinancingRequests,
            FinancingRequests rootFinancingRequests,
            Optional<User> providerUser,
            Company providerCompany
    ) throws Exception {

        log.error("ScheduleBaratService runBaratEndoresmentJob  THP2_SEPAM_CODE(23) or TRANSFER_SEMAP_CODE(68)  FinancingRequestsId= {}", fr.getFinancingRequestsId());


        BankTransferCodeRequest request;
        if (fr.getCreditType().compareTo(BigDecimal.valueOf(5)) == 0) {
            request = BankTransferCodeRequest.fromFinancingRequest(
                    fr, sellerCompany, providerCompany, sellerUser, providerUser, senderBranchSwiftCode,
                    oracleDateConverter, rootFinancingRequests, parnetFinancingRequests);

        } else {


            request = BankTransferCodeRequest.fromFinancingRequest(
                    fr, buyerCompany, sellerCompany, buyerUser, sellerUser, senderBranchSwiftCode,
                    oracleDateConverter, rootFinancingRequests, parnetFinancingRequests);

        }
        request.setCallReferenceId(baratCallReferenceUtil.generateCallReferenceId(fr.getFinancingRequestsId()));

        log.error("ScheduleBaratService runBaratEndoresmentJob THP2_SEPAM_CODE(23) TRANSFER_SEMAP_CODE(68)  for FinancingRequestsId={}, callRef={} request ={}",
                fr.getFinancingRequestsId(), request.getCallReferenceId(),
                new ObjectMapper().writeValueAsString(request));

        BankTransferCodeResponse bankTransferCodeResponse = baratExternalService.getbankTransferCodeBlocking(request);


        if ("BRT000".equals(bankTransferCodeResponse.getRetCode()) ||
                "BRT001".equals(bankTransferCodeResponse.getRetCode())) {


            fr.setSepamBaratNumber(bankTransferCodeResponse.getBaratTransferId());
            fr.setApprovedAmount(fr.getApprovedAmount());
            fr.setApprovedDueDate(fr.getApprovedDueDate());

            log.error("ScheduleBaratService runBaratEndoresmentJob THP2_SEPAM_CODE(23) TRANSFER_SEMAP_CODE(68) for " +
                            "FinancingRequestsId={}, callRef={} response ={}",
                    fr.getFinancingRequestsId(), request.getCallReferenceId(),
                    new ObjectMapper().writeValueAsString(bankTransferCodeResponse));

            financingRequestsRepository.saveAndFlush(fr);


            workflowService.processAction(
                    fr.getFinancingRequestsId(),
                    "NEXT",
                    "SYSTEM",
                    BigDecimal.ZERO,
                    "تاییدیه دریافت کد   تنزیل سپامی توسط سیستم",
                    null,
                    null,
                    null
            );
        }
    }


    /**
     * THP1_SEPAM_CODE — workflow step id 3
     */
    private void processThp1SepamCodeStep(
            FinancingRequests fr,
            Company sellerCompany,
            Company buyerCompany,
            Optional<User> sellerUser,
            Optional<User> buyerUser,
            String senderBranchSwiftCode) throws Exception {

        log.error("ScheduleBaratService runBaratJob THP1_SEPAM_CODE(3) FinancingRequestsId= {}", fr.getFinancingRequestsId());

        GetBaratCodeRequest request = GetBaratCodeRequest.fromFinancingRequest(
                fr, sellerCompany, buyerCompany, sellerUser, buyerUser, senderBranchSwiftCode, oracleDateConverter);

        request.setCallReferenceId(baratCallReferenceUtil.generateCallReferenceId(fr.getFinancingRequestsId()));

        log.error("ScheduleBaratService runBaratJob THP1_SEPAM_CODE(3) for FinancingRequestsId={}, callRef={} request ={}",
                fr.getFinancingRequestsId(), request.getCallReferenceId(),
                new ObjectMapper().writeValueAsString(request));

        GetBaratCodeResponse baratCodeBlocking = baratExternalService.getBaratCodeBlocking(request);

        if ("BRT000".equals(baratCodeBlocking.getRetCode()) || "BRT001".equals(baratCodeBlocking.getRetCode())) {

            fr.setSepamBaratNumber(baratCodeBlocking.getSepamBaratNumber());
            fr.setApprovedAmount(BigDecimal.valueOf(request.getAmount()));


            log.error("ScheduleBaratService runBaratJob THP1_SEPAM_CODE(3) for FinancingRequestsId={}, callRef={} response ={}",
                    fr.getFinancingRequestsId(), request.getCallReferenceId(),
                    new ObjectMapper().writeValueAsString(baratCodeBlocking));

            financingRequestsRepository.saveAndFlush(fr);

            workflowService.processAction(
                    fr.getFinancingRequestsId(),
                    "NEXT",
                    "SYSTEM",
                    BigDecimal.ZERO,
                    "تاییدیه دریافت کد سپامی توسط سیستم",
                    null,
                    null,
                    null
            );
        }
    }

    /**
     * BUYER_PAY_FEE_TO_EGH — workflow step id 8
     */
    private void processBuyerPayFeeToEghStep(
            FinancingRequests fr,
            Company sellerCompany,
            Company buyerCompany,
            Company providerCompany,
            Optional<User> sellerUser,
            Optional<User> buyerUser,
            String senderBranchSwiftCode) throws Exception {

        log.error("ScheduleBaratService runBaratJob BUYER_PAY_FEE_TO_EGH(8) FinancingRequestsId= {}", fr.getFinancingRequestsId());

        FeePay buyerFinancingRequestsIdAfterAndStatus =
                feePayRepository.findByFinancingRequestsIdAndStatus(fr.getFinancingRequestsId(), BigDecimal.ZERO);

        CompanyAccounts buyerCompanyIdAndStatusAndIsPrimary =
                companyAccountsRepository.findByCompanyIdAndStatusAndIsPrimary(buyerCompany.getCompanyId(), BigDecimal.ONE, BigDecimal.ONE);

        CompanyAccounts providerCompanyIdAndStatusAndIsPrimary =
                companyAccountsRepository.findByCompanyIdAndStatusAndIsPrimary(providerCompany.getCompanyId(), BigDecimal.ONE, BigDecimal.ONE);

        PublishSepamRequest request = PublishSepamRequest.fromFinancingRequestToSepamRequest(
                fr, sellerCompany, buyerCompany, sellerUser, buyerUser, senderBranchSwiftCode, oracleDateConverter,
                buyerFinancingRequestsIdAfterAndStatus, buyerCompanyIdAndStatusAndIsPrimary, providerCompany,
                providerCompanyIdAndStatusAndIsPrimary
        );

        log.error("request={}", new ObjectMapper().writeValueAsString(request));

        PublishSepamResponse publishSepamResponse = eghtesadApiService.getpublishSepamRequest(request);
        log.error("response ={}", new ObjectMapper().writeValueAsString(publishSepamResponse));

        if (publishSepamResponse.getStatus().getStatusCode() == 200
                && publishSepamResponse.getResult().getStatus().getStatusCode() == 200
        ) {


            if (Integer.parseInt(publishSepamResponse.getResult().getData().getResCode()) == 1) {
                FinancingRequestsDoc buildFinancingRequestsDoc = FinancingRequestsDoc.builder()
                        .financingRequestsId(fr.getFinancingRequestsId())
                        .createDate(LocalDateTime.now())
                        .doc(publishSepamResponse.getResult().getData().getInfo().getUnSignedPdf())
                        .signDoc(publishSepamResponse.getResult().getData().getInfo().getUnSignedPdf())
                        .signIsComplete(BigDecimal.ZERO)
                        .isEnable(BigDecimal.ONE)
                        .draftId(publishSepamResponse.getResult().getData().getInfo().getDraftId())
                        .requestId(publishSepamResponse.getResult().getData().getInfo().getRequestId())
                        .state(publishSepamResponse.getResult().getData().getInfo().getState())
                        .build();

                saveOrUpdateEnabledFinancingRequestsDoc(buildFinancingRequestsDoc);

                workflowService.processAction(
                        fr.getFinancingRequestsId(),
                        "NEXT",
                        "SYSTEM",
                        BigDecimal.ZERO,
                        "تاییدیه پرداخت حق تمبر مالیاتی برای وزارت اقتصاد ارسال شد",
                        null,
                        null,
                        null
                );

                //درخواست مورد نظر در انتظار امضا است
            } else if (Integer.parseInt(publishSepamResponse.getResult().getData().getResCode()) == 32504) {

                PublishRequestInquiryRequest buildPublishRequestInquiryRequest = PublishRequestInquiryRequest.builder()
                        .requestId(buyerFinancingRequestsIdAfterAndStatus.getRequestId())
                        .nationalNumber(buyerCompany.getNationalId())
                        .build();

                PublishRequestInquiryResponse publishRequestInquiryResponse =
                        eghtesadApiService.getpublishRequestInquiry(buildPublishRequestInquiryRequest);

                if (publishRequestInquiryResponse.getStatus().getStatusCode() == 200
                        && publishRequestInquiryResponse.getResult().getStatus().getStatusCode() == 200
                        && Integer.parseInt(publishRequestInquiryResponse.getResult().getData().getResCode()) == 1) {

                    FinancingRequestsDoc buildFinancingRequestsDoc = FinancingRequestsDoc.builder()
                            .financingRequestsId(fr.getFinancingRequestsId())
                            .createDate(LocalDateTime.now())
                            .doc(publishRequestInquiryResponse.getResult().getData().getInfo().getPdf())
                            .signDoc(publishRequestInquiryResponse.getResult().getData().getInfo().getPdf())
                            .signIsComplete(BigDecimal.ZERO)
                            .isEnable(BigDecimal.ONE)
                            .draftId(publishRequestInquiryResponse.getResult().getData().getInfo().getSerialNumber())
                            .requestId(publishRequestInquiryResponse.getResult().getData().getInfo().getRequestId())
                            .state(publishRequestInquiryResponse.getResult().getData().getInfo().getState())
                            .build();

                    saveOrUpdateEnabledFinancingRequestsDoc(buildFinancingRequestsDoc);

                    workflowService.processAction(
                            fr.getFinancingRequestsId(),
                            "NEXT",
                            "SYSTEM",
                            BigDecimal.ZERO,
                            "تاییدیه پرداخت حق تمبر مالیاتی برای وزارت اقتصاد ارسال شد",
                            null,
                            null,
                            null
                    );

                }

            }

        } else {
            log.error("ScheduleBaratService runBaratJob BUYER_PAY_FEE_TO_EGH(8) FinancingRequestsId= {} is fail!!!!!!", fr.getFinancingRequestsId());
        }
    }

    /**
     * FINAL_CHECK — workflow step id 10
     */
    private void processFinalCheckStep(FinancingRequests fr, Company sellerCompany, Company buyerCompany) throws
            Exception {

        log.error("ScheduleBaratService runBaratJob FINAL_CHECK(10) FinancingRequestsId= {}", fr.getFinancingRequestsId());

        FinancingRequestsDoc financingRequestsDoc = financingRequestsDocRepository
                .findTopByFinancingRequestsIdAndIsEnableOrderByCreateDateDesc(fr.getFinancingRequestsId(), BigDecimal.ONE)
                .orElseThrow(() -> new IllegalStateException(
                        "No enabled FinancingRequestsDoc for financingRequestsId=" + fr.getFinancingRequestsId()));


        String signDocPhase1 = baratCallReferenceUtil.dssSign(financingRequestsDoc.getSignDoc(), fr.getFinancingRequestsId());

        if (signDocPhase1 == null) {
            return;
        }

        String signDocPhase2 = baratCallReferenceUtil.dssSign(signDocPhase1, fr.getFinancingRequestsId());

        if (signDocPhase2 == null) {
            return;
        }

        PublishSepamFinalizeRequest buildPublishSepamFinalizeRequest = PublishSepamFinalizeRequest.builder()
                .signedPdf(signDocPhase2)
                .requestId(financingRequestsDoc.getRequestId())
                .build();

        PublishSepamFinalizeResponse publishSepamFinalizeResponse =
                eghtesadApiService.getpublishSepamFinalize(buildPublishSepamFinalizeRequest);

        log.error("response ={}", new ObjectMapper().writeValueAsString(publishSepamFinalizeResponse));

        if (publishSepamFinalizeResponse.getStatus().getStatusCode() != 200
                || publishSepamFinalizeResponse.getResult().getStatus().getStatusCode() != 200) {
            log.error("ScheduleBaratService runBaratJob FINAL_CHECK(10) FinancingRequestsId= {} semap finalize error {} is fail!!!!!!",
                    fr.getFinancingRequestsId(), publishSepamFinalizeResponse.getResult().getData().getResMessage());
            return;
        }

        int resCode = Integer.parseInt(publishSepamFinalizeResponse.getResult().getData().getResCode());
        if (resCode == 1) {
            financingRequestsDoc.setFinalDoc(publishSepamFinalizeResponse.getResult().getData().getInfo().getMultiSignedPdf());
            financingRequestsDoc.setDssSignDoc(signDocPhase2);
            financingRequestsDocRepository.save(financingRequestsDoc);
            workflowService.processAction(
                    fr.getFinancingRequestsId(),
                    "NEXT",
                    "SYSTEM",
                    BigDecimal.ZERO,
                    "نهایی سازی برات و دریافت فایل نهایی برات سپامی",
                    null,
                    null,
                    null
            );

            FinancingAllocations buildFinancingAllocations = FinancingAllocations.builder()
                    .financingRequestsId(fr.getFinancingRequestsId())
                    .allocationStatus(BigDecimal.ONE)
                    .levelNo(BigDecimal.ONE)
                    .parentAllocationId(fr.getParentFinancingRequestsId())
                    .rootAllocationId(fr.getRootParentFinancingRequestsId())
                    .originalAmount(fr.getApprovedAmount())
                    .remainingAmount(fr.getApprovedAmount())
                    .beneficiaryCompanyId(sellerCompany.getCompanyId())
                    .originalAmount(fr.getApprovedAmount())
                    .build();


            financingAllocationsRepository.save(buildFinancingAllocations);

            applyCreditUtilizationAfterFinalApproval(fr);

            //درخواست مورد نظر شما قبلا نهایی شده است
        } else if (resCode == 32501) {

            DocumentFetchRequest buildDocumentFetchRequest = DocumentFetchRequest.builder()
                    .docType("D")
                    .draftId(financingRequestsDoc.getDraftId())
                    .nationalNumber(buyerCompany.getNationalId())
                    .build();
            DocumentFetchResponse documentFetchResponse = eghtesadApiService.getdocumentFetch(buildDocumentFetchRequest);

            if (documentFetchResponse.getStatus().getStatusCode() == 200
                    && documentFetchResponse.getResult().getStatus().getStatusCode() == 200
                    && Integer.parseInt(documentFetchResponse.getResult().getData().getResCode()) == 1) {


                financingRequestsDoc.setFinalDoc(documentFetchResponse.getResult().getData().getInfo().getMultiSignedPdf());
                financingRequestsDoc.setDssSignDoc(signDocPhase2);
                financingRequestsDocRepository.save(financingRequestsDoc);


                workflowService.processAction(
                        fr.getFinancingRequestsId(),
                        "NEXT",
                        "SYSTEM",
                        BigDecimal.ZERO,
                        "نهایی سازی برات و دریافت فایل نهایی برات سپامی",
                        null,
                        null,
                        null
                );


                FinancingAllocations buildFinancingAllocations = FinancingAllocations.builder()
                        .financingRequestsId(fr.getFinancingRequestsId())
                        .allocationStatus(BigDecimal.ONE)
                        .levelNo(BigDecimal.ONE)
                        .parentAllocationId(fr.getParentFinancingRequestsId())
                        .rootAllocationId(fr.getRootParentFinancingRequestsId())
                        .originalAmount(fr.getApprovedAmount())
                        .remainingAmount(fr.getApprovedAmount())
                        .beneficiaryCompanyId(sellerCompany.getCompanyId())
                        .originalAmount(fr.getApprovedAmount())
                        .build();


                financingAllocationsRepository.save(buildFinancingAllocations);

                applyCreditUtilizationAfterFinalApproval(fr);

            }


            //اين پيش نويس متعلق به روز جاری نيست و بايد پيش نويس جديد دريافت شود
        } else if (resCode == 30572 || resCode == 31506) {
            PublishRequestInquiryRequest buildPublishRequestInquiryRequest = PublishRequestInquiryRequest.builder()
                    .nationalNumber(sellerCompany.getNationalId())
                    .requestId(financingRequestsDoc.getRequestId())
                    .build();

            PublishRequestInquiryResponse publishRequestInquiryResponse =
                    eghtesadApiService.getpublishRequestInquiry(buildPublishRequestInquiryRequest);

            if (publishRequestInquiryResponse.getStatus().getStatusCode() == 200
                    && publishRequestInquiryResponse.getResult().getStatus().getStatusCode() == 200
                    && Integer.parseInt(publishRequestInquiryResponse.getResult().getData().getResCode()) == 1) {

                financingRequestsDoc.setSignDoc(publishRequestInquiryResponse.getResult().getData().getInfo().getPdf());
                financingRequestsDoc.setDoc(publishRequestInquiryResponse.getResult().getData().getInfo().getPdf());
                financingRequestsDoc.setDssSignDoc("");
                financingRequestsDoc.setFinalDoc("");
//                financingRequestsDoc.setCreateDate(LocalDateTime.now());
                financingRequestsDoc.setModifyDate(LocalDateTime.now());
                financingRequestsDoc.setIsEnable(BigDecimal.ZERO);

                financingRequestsDocRepository.save(financingRequestsDoc);

                financingRequestsDocSignRepository.disableAllSignRowsForFinancingRequest(fr.getFinancingRequestsId());

                workflowService.processAction(
                        fr.getFinancingRequestsId(),
                        "BACK",
                        "SYSTEM",
                        BigDecimal.ZERO,
                        "اين پيش نويس متعلق به روز جاری نيست و بايد پيش نويس جديد دريافت شود",
                        null,
                        null,
                        null
                );

                sendNotification(
                        buyerCompany.getUsers().get(0).getMobile(),
                        "با توحه به عدم تایید قرارداد، لطفا نیست به امضای مجدد قرارداد اقدام نمایید",
                        "امضای قرارداد برات سپامی",
                        buyerCompany
                );
            } else {
                log.error("ScheduleBaratService runBaratJob FINAL_CHECK(10) FinancingRequestsId= {} semap finalize error {} is fail!!!!!!",
                        fr.getFinancingRequestsId(), publishSepamFinalizeResponse.getResult().getData().getResMessage());
            }
        } else {
            log.error("ScheduleBaratService runBaratJob FINAL_CHECK(10) FinancingRequestsId= {} semap finalize error {} is fail!!!!!!",
                    fr.getFinancingRequestsId(), publishSepamFinalizeResponse.getResult().getData().getResMessage());
        }
    }


    private void applyCreditUtilizationAfterFinalApproval(FinancingRequests fr) {
        CreditAccounts ca = fr.getCreditAccounts();
        if (ca == null || ca.getCreditAccountsId() == null || fr.getApprovedAmount() == null) {
            return;
        }
        BigDecimal approved = fr.getApprovedAmount();
        BigDecimal prevUtil = ca.getUtilizedAmount() != null ? ca.getUtilizedAmount() : BigDecimal.ZERO;
        BigDecimal newUtilized = prevUtil.add(approved);
        BigDecimal newAvailable;
        if (ca.getTotalLimit() != null) {
            newAvailable = ca.getTotalLimit().subtract(newUtilized);
        } else {
            BigDecimal prevAvail = ca.getAvailableAmount() != null ? ca.getAvailableAmount() : BigDecimal.ZERO;
            newAvailable = prevAvail.subtract(approved);
        }
        creditAccountsRepository.updateUtilizedAndAvailableById(
                ca.getCreditAccountsId(),
                newUtilized,
                newAvailable,
                LocalDateTime.now());
    }


    private void sendNotification(String mobile, String message, String title, Company company) {
        Notification notification = Notification.builder()
                .type(BigDecimal.valueOf(2))
                .message(message)
                .title(title)
                .mobile(mobile)
                .isSend(BigDecimal.ZERO)
                .isEnable(BigDecimal.ONE)
                .companyId(company.getCompanyId())
                .company(company)
                .expireTime(LocalDateTime.now().plusMinutes(30))
                .createDate(LocalDateTime.now())
                .userId(null)
                .build();

        notificationRepository.save(notification);
    }

    private void saveOrUpdateEnabledFinancingRequestsDoc(FinancingRequestsDoc candidate) {
        List<FinancingRequestsDoc> existing = financingRequestsDocRepository
                .findByFinancingRequestsIdOrderByCreateDateDesc(candidate.getFinancingRequestsId());

        if (!existing.isEmpty()) {
            FinancingRequestsDoc doc = existing.get(0);
            doc.setDoc(candidate.getDoc());
            doc.setSignDoc(candidate.getSignDoc());
            doc.setSignIsComplete(candidate.getSignIsComplete());
            doc.setIsEnable(BigDecimal.ONE);
            doc.setDraftId(candidate.getDraftId());
            doc.setRequestId(candidate.getRequestId());
            doc.setState(candidate.getState());
            doc.setEndorsementSerialNumber(candidate.getEndorsementSerialNumber());
            doc.setModifyDate(LocalDateTime.now());
            financingRequestsDocRepository.save(doc);
        } else {
            financingRequestsDocRepository.save(candidate);
        }
    }
}
