package caspco.ir.scf.service.schedule;

import caspco.ir.scf.dto.SettlementInquiryByTaxIdRequest;
import caspco.ir.scf.dto.SettlementInquiryByTaxIdResponse;
import caspco.ir.scf.model.Company;
import caspco.ir.scf.model.FinancingRequests;
import caspco.ir.scf.model.Invoices;
import caspco.ir.scf.repository.FinancingRequestsRepository;
import caspco.ir.scf.repository.InvoicesRepository;
import caspco.ir.scf.service.api.ParsianApiService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Processes the scheduled tax inquiry of ONE financing request in its own transaction
 * (REQUIRES_NEW), so a failure for one request never rolls back another request's results.
 * <p>
 * Tax inquiry acts as a gate, not as a workflow step: this class never calls the workflow
 * service and never writes workflow history.
 * <ul>
 *     <li>All invoices INVOICES_TAX_STATUS = 1 → TAX_INQUIRY_COMPLETE = 1 (seller may approve).</li>
 *     <li>Any invoice exhausted ({@value #MAX_TAX_INQUIRY_ATTEMPTS} attempts) and not successful
 *     → financing request STATUS = 5; the workflow stays at its current step.</li>
 *     <li>Otherwise nothing changes on the financing request; failed invoices are retried
 *     on the next run while their attempt count is below the maximum.</li>
 * </ul>
 * Must be a separate Spring bean: REQUIRES_NEW only applies through the Spring proxy.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TaxInquiryProcessor {

    static final int MAX_TAX_INQUIRY_ATTEMPTS = 5;
    static final BigDecimal FR_STATUS_TAX_INQUIRY_FAILED = BigDecimal.valueOf(7);
    private static final int TAX_STATUS_DESCRIPTION_MAX_LENGTH = 520;
    private static final BigDecimal MAX_ATTEMPTS = BigDecimal.valueOf(MAX_TAX_INQUIRY_ATTEMPTS);

    private final InvoicesRepository invoicesRepository;
    private final FinancingRequestsRepository financingRequestsRepository;
    private final ParsianApiService parsianApiService;

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void processFinancingRequest(BigDecimal financingRequestsId, Collection<BigDecimal> invoiceIds) {
        Optional<FinancingRequests> financingRequestOpt = financingRequestsRepository
                .findByIdWithSellerAndBuyerCompany(financingRequestsId);

        // Re-load inside this transaction: the scheduler's snapshot may be stale
        // (e.g. the branch manual inquiry may have updated an invoice meanwhile).
        List<Invoices> pendingInvoices = invoicesRepository.findAllById(invoiceIds);
        for (Invoices invoice : pendingInvoices) {
            if (!isEligibleForInquiry(invoice)) {
                log.error("Tax inquiry skipped, invoice no longer eligible. invoiceId={} financingRequestsId={} taxStatus={} inquiryCount={}",
                        invoice.getInvoicesId(), financingRequestsId,
                        invoice.getInvoicesTaxStatus(), invoice.getInvoicesTaxInquiryCount());
                continue;
            }
            TaxInquiryResult result;
            try {
                result = inquireInvoice(invoice, financingRequestOpt.orElse(null));
            } catch (Exception e) {
                // Temporary/external failure: count the attempt, keep the invoice eligible for retry
                log.error("Tax inquiry failed for invoiceId={} financingRequestsId={}",
                        invoice.getInvoicesId(), financingRequestsId, e);
                result = TaxInquiryResult.failed("خطا در استعلام از سامانه مودیان: " + e.getMessage());
            }
            // Single place where the inquiry outcome of an invoice is written to the database
            saveTaxInquiryResult(invoice, result.taxStatus(), result.description());
        }

        financingRequestOpt.ifPresent(this::evaluateFinancingRequest);
    }

    private void evaluateFinancingRequest(FinancingRequests financingRequest) {
        BigDecimal financingRequestsId = financingRequest.getFinancingRequestsId();
        List<Invoices> allInvoices = invoicesRepository.findByFinancingRequestsId(financingRequestsId);

        boolean allSucceeded = !allInvoices.isEmpty() && allInvoices.stream().allMatch(TaxInquiryProcessor::isSuccessful);
        if (allSucceeded) {
            financingRequest.setTaxInquiryComplete(BigDecimal.ONE);
            financingRequestsRepository.saveAndFlush(financingRequest);
            log.info("Tax inquiry complete for all invoices, financingRequestsId={}", financingRequestsId);
            return;
        }

        boolean anyExhausted = allInvoices.stream()
                .anyMatch(invoice -> !isSuccessful(invoice) && inquiryCount(invoice).compareTo(MAX_ATTEMPTS) >= 0);
        if (anyExhausted) {
            financingRequest.setStatus(FR_STATUS_TAX_INQUIRY_FAILED);
            financingRequestsRepository.saveAndFlush(financingRequest);
            log.error("Tax inquiry attempts exhausted, financingRequestsId={} status set to {}",
                    financingRequestsId, FR_STATUS_TAX_INQUIRY_FAILED);
        }
    }

    /**
     * Performs the inquiry of one invoice and returns its outcome. Does not write to the
     * database: the caller persists the returned result.
     */
    private TaxInquiryResult inquireInvoice(Invoices invoice, FinancingRequests financingRequest) {
        if (financingRequest == null) {
            log.error("Tax inquiry skipped, financing request not found. invoiceId={} financingRequestsId={}",
                    invoice.getInvoicesId(), invoice.getFinancingRequestsId());
            return TaxInquiryResult.failed("درخواست مالی یافت نشد");
        }

        log.info("Tax inquiry, invoiceId={} financingRequestsId={}",
                invoice.getInvoicesId(), invoice.getFinancingRequestsId());

        SettlementInquiryByTaxIdRequest request = SettlementInquiryByTaxIdRequest.builder()
                .taxId(invoice.getTaxId())
                .build();

        SettlementInquiryByTaxIdResponse response = parsianApiService.settlementInquiryByTaxIdBlock(request);

        if (!isSuccessfulApiResponse(response)) {
            return TaxInquiryResult.failed("خطا در استعلام از سامانه مودیان");
        }

        if (!Boolean.TRUE.equals(response.getResult().getData().getExecutionStatus())) {
            return TaxInquiryResult.failed("استعلام از سامانه مودیان ناموفق بود");
        }

        SettlementInquiryByTaxIdResponse.TaxInvoiceResponse taxResponse =
                response.getResult().getData().getResponse();

        Company sellerCompany = financingRequest.getBeneficiaryCompany();
        Company buyerCompany = financingRequest.getCreditAccounts().getCompany();

//        if (!sellerCompany.getNationalId().equals(taxResponse.getSellerEconomicNumber())) {
//            return TaxInquiryResult.failed(
//                    "کد اقتصادی فروشنده استعلام شده از سامانه مودیان با ثبت شده در سیستم تطابق ندارد");
//        }
//
//        if (!buyerCompany.getNationalId().equals(taxResponse.getBuyerEconomicNumber())) {
//            return TaxInquiryResult.failed(
//                    "کد اقتصادی خریدار استعلام شده از سامانه مودیان با ثبت شده در سیستم تطابق ندارد");
//        }

//        if (invoice.getInvoiceAmount().compareTo(taxResponse.getTotalAmount()) != 0) {
//            return TaxInquiryResult.failed(
//                    "مبلغ فاکتور اعلامی با مبلغ استعلام شده از سامانه مودیان تطابق ندارد");
//        }

        BigDecimal taxStatus = BigDecimal.ZERO;
        if (taxResponse.getStatus() != null
                && (taxResponse.getStatus() == 2 ||
                taxResponse.getStatus() == 3 ||
                taxResponse.getStatus() == 6)
        ) {
            taxStatus = BigDecimal.ONE;
        }

        return new TaxInquiryResult(taxStatus, String.valueOf(taxResponse.getStatus()));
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
        invoice.setInvoicesTaxInquiryCount(inquiryCount(invoice).add(BigDecimal.ONE));

        invoicesRepository.save(invoice);

        log.info("Tax inquiry update status, invoiceId={} financingRequestsId={} taxStatus={} inquiryCount={}",
                invoice.getInvoicesId(), invoice.getFinancingRequestsId(), taxStatus,
                invoice.getInvoicesTaxInquiryCount());
    }

    /** Outcome of one invoice inquiry: INVOICES_TAX_STATUS and its description. */
    private record TaxInquiryResult(BigDecimal taxStatus, String description) {
        static TaxInquiryResult failed(String description) {
            return new TaxInquiryResult(BigDecimal.ZERO, description);
        }
    }

    private static boolean isEligibleForInquiry(Invoices invoice) {
        return !isSuccessful(invoice) && inquiryCount(invoice).compareTo(MAX_ATTEMPTS) < 0;
    }

    private static boolean isSuccessful(Invoices invoice) {
        return invoice.getInvoicesTaxStatus() != null
                && invoice.getInvoicesTaxStatus().compareTo(BigDecimal.ONE) == 0;
    }

    private static BigDecimal inquiryCount(Invoices invoice) {
        return invoice.getInvoicesTaxInquiryCount() == null ? BigDecimal.ZERO : invoice.getInvoicesTaxInquiryCount();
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
}
