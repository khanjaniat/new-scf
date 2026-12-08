package caspco.ir.scf.service.schedule;


import caspco.ir.scf.dto.SendNotificationRequest;
import caspco.ir.scf.dto.SendNotificationResponse;
import caspco.ir.scf.model.Invoices;
import caspco.ir.scf.model.Notification;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
@Slf4j
public class ScheduleInquiryService {

    private final NotificationRepository notificationRepository;
    private final WorkflowStateRepository workflowStateRepository;
    private final ParsianApiService parsianApiService;
    private final TaxInquiryProcessor taxInquiryProcessor;
    private final TaxInquiryWorkflowAdvancer taxInquiryWorkflowAdvancer;

    /**
     * Coordinator only (intentionally NOT transactional). Per financing request, in independent
     * REQUIRES_NEW transactions, so a failure never rolls back another request or the other pass:
     * <ol>
     *     <li>Pass 1 – {@link TaxInquiryProcessor#processFinancingRequest}: tax inquiry and invoice results.</li>
     *     <li>Pass 2 – {@link TaxInquiryWorkflowAdvancer#advanceToSellerAccept}: BRAT requests at
     *     BUYER_REGISTER whose invoices are all successful move to SELLER_ACCEPT. Selected from invoice
     *     statuses on every run, so failed transitions are retried automatically.</li>
     * </ol>
     * Transfer requests are never advanced; the seller performs NEXT (gated by invoice statuses).
     */
    @Scheduled(
            initialDelayString = "${schedule.inquiry.initial-delay-ms}",
            fixedDelayString = "${schedule.inquiry.fixed-delay-ms}")
    public void runTaxInquirt() {
        MDC.put("requestId", UUID.randomUUID().toString());
        try {
            List<Invoices> pendingInvoices = workflowStateRepository.findPendingForTaxInquiry();
            log.error("ScheduleInquiryService runTaxInquirt pending invoices size={}", pendingInvoices.size());

            Map<BigDecimal, List<BigDecimal>> invoiceIdsByFinancingRequest = pendingInvoices.stream()
                    .collect(Collectors.groupingBy(Invoices::getFinancingRequestsId, LinkedHashMap::new,
                            Collectors.mapping(Invoices::getInvoicesId, Collectors.toList())));

            for (Map.Entry<BigDecimal, List<BigDecimal>> entry : invoiceIdsByFinancingRequest.entrySet()) {
                try {
                    taxInquiryProcessor.processFinancingRequest(entry.getKey(), entry.getValue());
                } catch (Exception e) {
                    log.error("Tax inquiry failed and rolled back for financingRequestsId={} invoiceIds={}",
                            entry.getKey(), entry.getValue(), e);
                }
            }

            List<BigDecimal> readyForAdvance = workflowStateRepository.findBratRequestsReadyForTaxAdvance();
            log.info("ScheduleInquiryService runTaxInquirt requests ready for advance size={}", readyForAdvance.size());
            for (BigDecimal financingRequestsId : readyForAdvance) {
                try {
                    taxInquiryWorkflowAdvancer.advanceToSellerAccept(financingRequestsId);
                } catch (Exception e) {
                    log.error("Tax inquiry workflow advance failed and rolled back for financingRequestsId={}, will retry",
                            financingRequestsId, e);
                }
            }
        } finally {
            MDC.remove("requestId");
        }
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
