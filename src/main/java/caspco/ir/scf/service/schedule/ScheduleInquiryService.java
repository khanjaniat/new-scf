package caspco.ir.scf.service.schedule;


import caspco.ir.scf.dto.SendNotificationRequest;
import caspco.ir.scf.dto.SendNotificationResponse;
import caspco.ir.scf.dto.SettlementInquiryByTaxIdRequest;
import caspco.ir.scf.dto.SettlementInquiryByTaxIdResponse;
import caspco.ir.scf.model.Company;
import caspco.ir.scf.model.FinancingRequests;
import caspco.ir.scf.model.Invoices;
import caspco.ir.scf.model.Notification;
import caspco.ir.scf.repository.FinancingRequestsRepository;
import caspco.ir.scf.repository.InvoicesRepository;
import caspco.ir.scf.repository.NotificationRepository;
import caspco.ir.scf.repository.WorkflowStateRepository;
import caspco.ir.scf.service.api.ParsianApiService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@AllArgsConstructor
@Slf4j
public class ScheduleInquiryService {

    private static final int TAX_STATUS_DESCRIPTION_MAX_LENGTH = 520;

    private final NotificationRepository notificationRepository;
    private final WorkflowStateRepository workflowStateRepository;
    private final InvoicesRepository invoicesRepository;
    private final FinancingRequestsRepository financingRequestsRepository;
    private final ParsianApiService parsianApiService;

    @Scheduled(
            initialDelayString = "${schedule.inquiry.initial-delay-ms}",
            fixedDelayString = "${schedule.inquiry.fixed-delay-ms}")
    @Transactional
    public void runTaxInquirt() {
        MDC.put("requestId", UUID.randomUUID().toString());
        try {
            List<Invoices> pendingInvoices = workflowStateRepository.findPendingForTaxInquiry();
            log.info("ScheduleInquiryService runTaxInquirt pending invoices size={}", pendingInvoices.size());

            for (Invoices invoice : pendingInvoices) {
                try {
                    processTaxInquiry(invoice);
                } catch (Exception e) {
                    log.error("Tax inquiry failed for invoiceId={} financingRequestsId={}",
                            invoice.getInvoicesId(), invoice.getFinancingRequestsId(), e);
                    saveTaxInquiryResult(invoice, BigDecimal.ZERO,
                            "خطا در استعلام از سامانه مودیان: " + e.getMessage());
                }
            }
        } finally {
            MDC.remove("requestId");
        }
    }

    private void processTaxInquiry(Invoices invoice) {
        Optional<FinancingRequests> financingRequestOpt = financingRequestsRepository
                .findByIdWithSellerAndBuyerCompany(invoice.getFinancingRequestsId());
        if (financingRequestOpt.isEmpty()) {
            log.error("Tax inquiry skipped, financing request not found. invoiceId={} financingRequestsId={}",
                    invoice.getInvoicesId(), invoice.getFinancingRequestsId());
            saveTaxInquiryResult(invoice, BigDecimal.ZERO, "درخواست مالی یافت نشد");
            return;
        }

        log.error("Tax inquiry ,  invoiceId={} financingRequestsId={}",
                invoice.getInvoicesId(), invoice.getFinancingRequestsId());


        SettlementInquiryByTaxIdRequest request = SettlementInquiryByTaxIdRequest.builder()
                .taxId(invoice.getTaxId())
                .build();

        SettlementInquiryByTaxIdResponse response =
                parsianApiService.settlementInquiryByTaxIdBlock(request);

        if (!isSuccessfulApiResponse(response)) {
            saveTaxInquiryResult(invoice, BigDecimal.ZERO, "خطا در استعلام از سامانه مودیان");
            return;
        }

        if (!Boolean.TRUE.equals(response.getResult().getData().getExecutionStatus())) {
            saveTaxInquiryResult(invoice, BigDecimal.ZERO, "استعلام از سامانه مودیان ناموفق بود");
            return;
        }

        FinancingRequests financingRequest = financingRequestOpt.get();
        SettlementInquiryByTaxIdResponse.TaxInvoiceResponse taxResponse =
                response.getResult().getData().getResponse();

        Company sellerCompany = financingRequest.getBeneficiaryCompany();
        Company buyerCompany = financingRequest.getCreditAccounts().getCompany();

        if (!sellerCompany.getNationalId().equals(taxResponse.getSellerEconomicNumber())) {
            saveTaxInquiryResult(invoice, BigDecimal.ZERO,
                    "کد اقتصادی فروشنده استعلام شده از سامانه مودیان با ثبت شده در سیستم تطابق ندارد");
            return;
        }

        if (!buyerCompany.getNationalId().equals(taxResponse.getBuyerEconomicNumber())) {
            saveTaxInquiryResult(invoice, BigDecimal.ZERO,
                    "کد اقتصادی خریدار استعلام شده از سامانه مودیان با ثبت شده در سیستم تطابق ندارد");
            return;
        }

        if (invoice.getInvoiceAmount().compareTo(taxResponse.getTotalAmount()) != 0) {
            saveTaxInquiryResult(invoice, BigDecimal.ZERO,
                    "مبلغ فاکتور اعلامی با مبلغ استعلام شده از سامانه مودیان تطابق ندارد");
            return;
        }

        BigDecimal taxStatus = BigDecimal.ZERO;
        if (taxResponse.getStatus() != null
                && (taxResponse.getStatus() == 2 ||
                taxResponse.getStatus() == 3 ||
                taxResponse.getStatus() == 6)
        ) {
            taxStatus = BigDecimal.ONE;
        }

        saveTaxInquiryResult(invoice, taxStatus, String.valueOf(taxResponse.getStatus()));
    }

    private boolean isSuccessfulApiResponse(SettlementInquiryByTaxIdResponse response) {
        return response != null
                && response.getStatus() != null
                && response.getStatus().getStatusCode() == 200
                && response.getResult() != null
                && response.getResult().getStatus() != null
                && response.getResult().getStatus().getStatusCode() == 200
                && response.getResult().getData() != null
                && response.getResult().getData().getResponse() != null;
    }

    private void saveTaxInquiryResult(Invoices invoice, BigDecimal taxStatus, String description) {
        invoice.setInvoicesTaxStatus(taxStatus);
        invoice.setInvoicesTaxStatusName(truncateDescription(description));

        BigDecimal inquiryCount = invoice.getInvoicesTaxInquiryCount();
        if (inquiryCount == null) {
            inquiryCount = BigDecimal.ZERO;
        }
        invoice.setInvoicesTaxInquiryCount(inquiryCount.add(BigDecimal.ONE));


        invoicesRepository.save(invoice);

        log.error("Tax inquiry update status ,  invoiceId={} financingRequestsId={} taxStatus={} inquiryCount={}",
                invoice.getInvoicesId(), invoice.getFinancingRequestsId(), taxStatus, inquiryCount);
    }

    private static String truncateDescription(String description) {
        if (description == null) {
            return null;
        }
        if (description.length() <= TAX_STATUS_DESCRIPTION_MAX_LENGTH) {
            return description;
        }
        return description.substring(0, TAX_STATUS_DESCRIPTION_MAX_LENGTH);
    }

    @Scheduled(
            initialDelayString = "${schedule.notification.initial-delay-ms}",
            fixedDelayString = "${schedule.notification.fixed-delay-ms}")
    @Transactional
    public void runNotification() {
        MDC.put("requestId", UUID.randomUUID().toString());

        List<Notification> activeNotificationsForSend =
                notificationRepository.findActiveNotificationsForSend(LocalDateTime.now());

        log.error("ScheduleNotificationService runNotification activeNotificationsForSend list Size= {}",
                activeNotificationsForSend.size());

        if (activeNotificationsForSend.size() > 0) {
            for (Notification notify : activeNotificationsForSend) {
                SendNotificationRequest buildSendNotificationRequest =
                        SendNotificationRequest.builder()
                                .mobileNumber(notify.getMobile())
                                .smsMessage(notify.getTitle() + " ؛" + notify.getMessage())
                                .build();

                SendNotificationResponse sendNotification = parsianApiService.getSendNotification(buildSendNotificationRequest);
                if (sendNotification.isResult()) {
                    notify.setIsSend(BigDecimal.ONE);
                    notificationRepository.saveAndFlush(notify);
                }

            }
            log.error("ScheduleNotificationService runNotification activeNotificationsForSend list Size= {} is finished!!!!!",
                    activeNotificationsForSend.size());
        }

    }


}
