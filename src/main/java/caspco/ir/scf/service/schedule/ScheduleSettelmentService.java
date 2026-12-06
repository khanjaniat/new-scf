package caspco.ir.scf.service.schedule;


import caspco.ir.scf.dto.*;
import caspco.ir.scf.model.Company;
import caspco.ir.scf.model.FinancingRequests;
import caspco.ir.scf.model.FinancingRequestsDoc;
import caspco.ir.scf.model.FinancingSettelments;
import caspco.ir.scf.model.ProviderBranch;
import caspco.ir.scf.model.type.IssuerPaidStatus;
import caspco.ir.scf.repository.FinancingRequestsDocRepository;
import caspco.ir.scf.repository.FinancingRequestsRepository;
import caspco.ir.scf.repository.FinancingSettelmentsRepository;
import caspco.ir.scf.repository.ProviderBranchRepository;
import caspco.ir.scf.service.api.BaratExternalService;
import caspco.ir.scf.service.api.EghtesadApiService;
import caspco.ir.scf.util.BaratCallReferenceUtil;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
@AllArgsConstructor
@Slf4j
public class ScheduleSettelmentService {

    private final BaratExternalService baratExternalService;
    private final FinancingRequestsRepository financingRequestsRepository;
    private final FinancingSettelmentsRepository financingSettelmentsRepository;
    private final FinancingRequestsDocRepository financingRequestsDocRepository;
    private final ProviderBranchRepository providerBranchRepository;
    private final EghtesadApiService eghtesadApiService;
    private final BaratCallReferenceUtil baratCallReferenceUtil;


    @Scheduled(
            initialDelayString = "${schedule.settlement.initial-delay-ms}",
            fixedDelayString = "${schedule.settlement.fixed-delay-ms}")
    @Transactional
    public void runsettleBarat() {

        MDC.put("requestId", UUID.randomUUID().toString());

        try {
            List<FinancingRequests> settleBarat = financingRequestsRepository.findDueDateTosettleBarat();

            log.error("ScheduleSettelmentService  requestId settleBarat list Size= {}", settleBarat.size());

            if (settleBarat.isEmpty()) {
                return;
            }

            for (FinancingRequests sb : settleBarat) {
                Optional<FinancingSettelments> fsOpt =
                        financingSettelmentsRepository.findByFinancingRequestId(sb.getFinancingRequestsId());
                if (fsOpt.isEmpty()) {
                    continue;
                }
                FinancingSettelments fs = fsOpt.get();

                if (fs.getBaratStatus() == null ||
                        (fs.getBaratStatus().equals(IssuerPaidStatus.NON_COMPLIANCE.name()) && IssuerPaidStatus.COMPLIANCE.equals(fs.getIssuerPaidStatus()))) {
                    log.error("ScheduleSettelmentService step=CBI_SETTLE financingRequestsId={} financingSettelmentsId={}",
                            sb.getFinancingRequestsId(), fs.getFinancingSettelmentsId());

                    if(IssuerPaidStatus.COMPLIANCE.equals(fs.getIssuerPaidStatus())) {
                        processSettleBaratCbi(sb, fs);
                    } else if(IssuerPaidStatus.NON_COMPLIANCE.equals(fs.getIssuerPaidStatus())) {
                        processNonComplianceBaratCbi(sb, fs);
                    }
                } else if (fs.getUnsignDoc() == null) {
                    log.error("ScheduleSettelmentService step=SETTLEMENT_REQUEST financingRequestsId={} financingSettelmentsId={} baratStatus={}",
                            sb.getFinancingRequestsId(), fs.getFinancingSettelmentsId(), fs.getBaratStatus());
                    processSettlementRequest(sb, fs);
                } else {
                    log.error("ScheduleSettelmentService step=SETTLEMENT_FINALIZE financingRequestsId={} financingSettelmentsId={} requestId={}",
                            sb.getFinancingRequestsId(), fs.getFinancingSettelmentsId(), fs.getRequestId());
                    processSettlementFinalize(fs);
                }
            }

            log.error("ScheduleSettelmentService settleBarat list Size= {} is finished!!!", settleBarat.size());
        } catch (Exception e) {
            log.error("ScheduleSettelmentService runsettleBarat Exception={} ", e);
        }
    }

    private void processSettleBaratCbi(FinancingRequests sb, FinancingSettelments fs) {

        if (!IssuerPaidStatus.COMPLIANCE.equals(fs.getIssuerPaidStatus())) {
            throw new RuntimeException("processSettleBaratCbi IssuerPaidStatus is invalid status: " + fs.getIssuerPaidStatus());
        }

        log.error("ScheduleSettelmentService CBI_SETTLE start financingRequestsId={}", sb.getFinancingRequestsId());
        Optional<FinancingRequests> opt =
                financingRequestsRepository.findByIdWithSellerAndBuyerCompany(sb.getFinancingRequestsId());
        if (opt.isEmpty()) {
            log.error("ScheduleSettelmentService CBI_SETTLE skip financingRequestsId={} reason=requestNotFound",
                    sb.getFinancingRequestsId());
            return;
        }
        FinancingRequests fr = opt.get();
        if (fr.getCreditAccounts() == null || fr.getCreditAccounts().getBranchId() == null
                || fr.getCreditAccounts().getCompany() == null) {
            log.error("ScheduleSettelmentService CBI_SETTLE skip financingRequestsId={} reason=missingCreditAccountsOrBranchOrCompany",
                    fr.getFinancingRequestsId());
            return;
        }

        Company buyerCompany = fr.getCreditAccounts().getCompany();
        Optional<ProviderBranch> providerBranchbyId =
                providerBranchRepository.findById(fr.getCreditAccounts().getBranchId());
        if (providerBranchbyId.isEmpty()) {
            log.error("ScheduleSettelmentService CBI_SETTLE skip financingRequestsId={} reason=providerBranchNotFound branchId={}",
                    fr.getFinancingRequestsId(), fr.getCreditAccounts().getBranchId());
            return;
        }
        String senderBranchSwiftCode = providerBranchbyId.get().getBranchSwiftCode();

        SettleBaratRequest settleBaratRequest = SettleBaratRequest.builder()
                .senderBranchSwiftCode(senderBranchSwiftCode)
                .callReferenceId(baratCallReferenceUtil.generateCallReferenceId(fr.getFinancingRequestsId()))
                .baratCode(fr.getSepamBaratNumber())
                .issuerNationalIdNumber(buyerCompany.getNationalId())
                .issuerCustomerType(buyerCompany.getCompanyType() != null
                        && buyerCompany.getCompanyType().getDbValue() == 1 ? "REAL" : "LEGAL")
                .build();


        SettleBaratResponse settleBaratResponse = baratExternalService.settleBaratBlocking(settleBaratRequest);


        if ("BRT000".equals(settleBaratResponse.getRetCode()) || "BRT001".equals(settleBaratResponse.getRetCode())) {
            SettleBaratResponse.SettleBaratResponseDto dto = settleBaratResponse.getSettleBaratResponseDto();
            if (dto != null) {
                fs.setBaratStatus(dto.getBaratStatus());
                fs.setSettleDatetime(dto.getSettleDateTime());
                if (dto.getAmount() != null) {
                    fs.setAmount(BigDecimal.valueOf(dto.getAmount()));
                }
                fs.setCodeGenerationDatetime(dto.getCodeGenerationDateTime() != null
                        ? dto.getCodeGenerationDateTime()
                        : settleBaratResponse.getDateTime());
            } else {
                fs.setBaratStatus(settleBaratResponse.getRetCode());
                fs.setCodeGenerationDatetime(settleBaratResponse.getDateTime());
            }
            fs.setCbiDate(LocalDateTime.now());
            if (fs.getAmount() == null && fr.getApprovedAmount() != null) {
                fs.setAmount(fr.getApprovedAmount());
            }
            financingSettelmentsRepository.save(fs);
            log.error("ScheduleSettelmentService CBI_SETTLE success financingRequestsId={} baratStatus={} settleDatetime={} amount={}",
                    fr.getFinancingRequestsId(), fs.getBaratStatus(), fs.getSettleDatetime(), fs.getAmount());
        } else {
            log.error("ScheduleSettelmentService CBI_SETTLE fail financingRequestsId={} retCode={} retDesc={}",
                    fr.getFinancingRequestsId(), settleBaratResponse.getRetCode(), settleBaratResponse.getRetDesc());
        }
    }

    private void processNonComplianceBaratCbi(FinancingRequests sb, FinancingSettelments fs) {

        if (!IssuerPaidStatus.NON_COMPLIANCE.equals(fs.getIssuerPaidStatus())) {
            throw new RuntimeException("processNonComplianceBaratCbi IssuerPaidStatus is invalid status: " + fs.getIssuerPaidStatus());
        }

        log.error("ScheduleSettelmentService CBI_NON_COMPLIANCE start financingRequestsId={}", sb.getFinancingRequestsId());
        Optional<FinancingRequests> opt =
                financingRequestsRepository.findByIdWithSellerAndBuyerCompany(sb.getFinancingRequestsId());
        if (opt.isEmpty()) {
            log.error("ScheduleSettelmentService CBI_NON_COMPLIANCE skip financingRequestsId={} reason=requestNotFound",
                    sb.getFinancingRequestsId());
            return;
        }
        FinancingRequests fr = opt.get();
        if (fr.getCreditAccounts() == null || fr.getCreditAccounts().getBranchId() == null
                || fr.getCreditAccounts().getCompany() == null) {
            log.error("ScheduleSettelmentService CBI_NON_COMPLIANCE skip financingRequestsId={} reason=missingCreditAccountsOrBranchOrCompany",
                    fr.getFinancingRequestsId());
            return;
        }

        Company buyerCompany = fr.getCreditAccounts().getCompany();
        Optional<ProviderBranch> providerBranchbyId =
                providerBranchRepository.findById(fr.getCreditAccounts().getBranchId());
        if (providerBranchbyId.isEmpty()) {
            log.error("ScheduleSettelmentService CBI_NON_COMPLIANCE skip financingRequestsId={} reason=providerBranchNotFound branchId={}",
                    fr.getFinancingRequestsId(), fr.getCreditAccounts().getBranchId());
            return;
        }
        String senderBranchSwiftCode = providerBranchbyId.get().getBranchSwiftCode();

        NonComplianceBaratRequest nonComplianceBaratRequest = NonComplianceBaratRequest.builder()
                .senderBranchSwiftCode(senderBranchSwiftCode)
                .callReferenceId(baratCallReferenceUtil.generateCallReferenceId(fr.getFinancingRequestsId()))
                .baratCode(fr.getSepamBaratNumber())
                .issuerNationalId(buyerCompany.getNationalId())
                .issuerCustomerType(buyerCompany.getCompanyType() != null
                        && buyerCompany.getCompanyType().getDbValue() == 1 ? "REAL" : "LEGAL")
                .build();

        Integer nonComplianceBaratResponse = baratExternalService.nonComplianceBaratBlocking(nonComplianceBaratRequest);

        if (Objects.equals(nonComplianceBaratResponse, 200)) {
            fs.setBaratStatus(IssuerPaidStatus.NON_COMPLIANCE.name());
            fs.setCbiDate(LocalDateTime.now());
            financingSettelmentsRepository.save(fs);
            log.error("ScheduleSettelmentService CBI_NON_COMPLIANCE success financingRequestsId={} baratStatus={} settleDatetime={} amount={}",
                    fr.getFinancingRequestsId(), fs.getBaratStatus(), fs.getSettleDatetime(), fs.getAmount());
        } else {
            log.error("ScheduleSettelmentService CBI_NON_COMPLIANCE fail financingRequestsId={} status={}",
                    fr.getFinancingRequestsId(), nonComplianceBaratResponse);
        }
    }

    private void processSettlementRequest(FinancingRequests sb, FinancingSettelments fs) {
        log.error("ScheduleSettelmentService SETTLEMENT_REQUEST start financingRequestsId={}", sb.getFinancingRequestsId());
        Optional<FinancingRequests> opt =
                financingRequestsRepository.findByIdWithSellerAndBuyerCompany(sb.getFinancingRequestsId());
        if (opt.isEmpty()) {
            log.error("ScheduleSettelmentService SETTLEMENT_REQUEST skip financingRequestsId={} reason=requestNotFound",
                    sb.getFinancingRequestsId());
            return;
        }
        FinancingRequests fr = opt.get();
        if (fr.getCreditAccounts() == null || fr.getCreditAccounts().getCompany() == null) {
            log.error("ScheduleSettelmentService SETTLEMENT_REQUEST skip financingRequestsId={} reason=missingCreditAccountsOrCompany",
                    fr.getFinancingRequestsId());
            return;
        }
        Company buyerCompany = fr.getCreditAccounts().getCompany();


        if (fr.getBeneficiaryCompany() == null ) {
            log.error("ScheduleSettelmentService SETTLEMENT_REQUEST skip financingRequestsId={} reason=missingBeneficiaryCompany",
                    fr.getFinancingRequestsId());
            return;
        }


        Company sellerCompany = fr.getBeneficiaryCompany();

        FinancingRequestsDoc financingRequestsDoc = financingRequestsDocRepository
                .findTopByFinancingRequestsIdAndIsEnableOrderByCreateDateDesc(fr.getFinancingRequestsId(), BigDecimal.ONE)
                .orElse(null);
        if (financingRequestsDoc == null) {
            log.error("ScheduleSettelmentService SETTLEMENT_REQUEST skip financingRequestsId={} reason=docNotFound",
                    fr.getFinancingRequestsId());
            return;
        }

        BigDecimal settlementAmount = fs.getAmount() != null ? fs.getAmount() : fr.getApprovedAmount();
        if (settlementAmount == null) {
            log.error("ScheduleSettelmentService SETTLEMENT_REQUEST skip financingRequestsId={} reason=amountNull",
                    fr.getFinancingRequestsId());
            return;
        }

        SettlementRequestRequest settlementRequestRequest = SettlementRequestRequest.builder()
                .ownerNN(sellerCompany.getNationalId())
                .settlementAmount(settlementAmount.toPlainString())
                .draftId(financingRequestsDoc.getDraftId())
                .build();


        SettlementRequestResponse settlementRequestResponse =
                eghtesadApiService.settlementRequestBlocking(settlementRequestRequest);


        if (settlementRequestResponse.getStatus().getStatusCode() == 200
                && settlementRequestResponse.getResult().getStatus().getStatusCode() == 200
                && Integer.parseInt(settlementRequestResponse.getResult().getData().getResCode()) == 1) {

            SettlementRequestResponse.ResultInfo info =
                    settlementRequestResponse.getResult().getData().getInfo();
            fs.setRequestId(info.getRequestId());
            if (info.getUnSignedPdf() != null && !info.getUnSignedPdf().isBlank()) {
                fs.setUnsignDoc(Base64.getDecoder().decode(info.getUnSignedPdf()));
            }
            financingSettelmentsRepository.save(fs);
            log.error("ScheduleSettelmentService SETTLEMENT_REQUEST success financingRequestsId={} requestId={} unsignDocLen={}",
                    fr.getFinancingRequestsId(),
                    fs.getRequestId(),
                    fs.getUnsignDoc() != null ? fs.getUnsignDoc().length : 0);
        }
    }

    private void processSettlementFinalize(FinancingSettelments fs) {
        log.error("ScheduleSettelmentService SETTLEMENT_FINALIZE start financingRequestsId={} requestId={}",
                fs.getFinancingRequestId(), fs.getRequestId());
        if (fs.getRequestId() == null || fs.getUnsignDoc() == null) {
            log.error("ScheduleSettelmentService SETTLEMENT_FINALIZE skip financingRequestsId={} reason=missingRequestIdOrUnsignDoc requestIdNull={} unsignDocNull={}",
                    fs.getFinancingRequestId(),
                    fs.getRequestId() == null,
                    fs.getUnsignDoc() == null);
            return;
        }


        String signDocPhase1 = baratCallReferenceUtil.dssSign(Base64.getEncoder().encodeToString(fs.getUnsignDoc()), fs.getFinancingRequestId());

        if (signDocPhase1 == null) {
            return;
        }

        String signDocPhase2 = baratCallReferenceUtil.dssSign(signDocPhase1, fs.getFinancingRequestId());

        if (signDocPhase2 == null) {
            return;
        }


        SettlementFinalizeRequest settlementFinalizeRequest = SettlementFinalizeRequest.builder()
                .requestId(fs.getRequestId())
                .signedPdf(Base64.getEncoder().encodeToString(fs.getUnsignDoc()))
                .build();


        SettlementFinalizeResponse settlementFinalizeResponse =
                eghtesadApiService.settlementFinalizeBlocking(settlementFinalizeRequest);


        if (settlementFinalizeResponse.getStatus().getStatusCode() == 200
                && settlementFinalizeResponse.getResult().getStatus().getStatusCode() == 200
                && Integer.parseInt(settlementFinalizeResponse.getResult().getData().getResCode()) == 1) {

            SettlementFinalizeResponse.ResultInfo info =
                    settlementFinalizeResponse.getResult().getData().getInfo();
            if (info.getMultiSignedPdf() != null && !info.getMultiSignedPdf().isBlank()) {
                fs.setSignDoc(Base64.getDecoder().decode(info.getMultiSignedPdf()));
            }
            fs.setFinalizeDate(LocalDateTime.now());
            financingSettelmentsRepository.save(fs);
            financingRequestsRepository.updatefinancingRequestsIdStatus(
                    fs.getFinancingRequestId(), BigDecimal.valueOf(9));
            log.error("ScheduleSettelmentService SETTLEMENT_FINALIZE success financingRequestsId={} status=9 signDocLen={} isSuccessfullyInformed={}",
                    fs.getFinancingRequestId(),
                    fs.getSignDoc() != null ? fs.getSignDoc().length : 0,
                    info.isSuccessfullyInformed());
        }
    }
}
