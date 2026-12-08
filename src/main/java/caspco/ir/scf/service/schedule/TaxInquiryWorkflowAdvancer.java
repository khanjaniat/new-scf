package caspco.ir.scf.service.schedule;

import caspco.ir.scf.model.FinancingRequests;
import caspco.ir.scf.model.Invoices;
import caspco.ir.scf.model.WorkflowStep;
import caspco.ir.scf.repository.FinancingRequestsRepository;
import caspco.ir.scf.repository.InvoicesRepository;
import caspco.ir.scf.repository.WorkflowStateRepository;
import caspco.ir.scf.repository.WorkflowStepRepository;
import caspco.ir.scf.service.WorkflowService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Scheduler pass 2: moves a BRAT financing request from BUYER_REGISTER to SELLER_ACCEPT once every
 * invoice has passed tax inquiry. Runs in its own REQUIRES_NEW transaction, separate from the
 * inquiry transaction ({@link TaxInquiryProcessor}), so a failed transition never rolls back
 * committed inquiry results; the next scheduler run retries it.
 * <p>
 * Duplicate transitions/history are prevented by locking the WORKFLOW_STATE row first
 * (the same lock {@code WorkflowService.processAction} takes for the buyer's NEXT) and re-checking
 * all conditions under that lock.
 * <p>
 * Must be a separate Spring bean: REQUIRES_NEW only applies through the Spring proxy.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TaxInquiryWorkflowAdvancer {

    static final String TAX_INQUIRY_SUCCESS_COMMENT = "استعلام شناسه مالیاتی موفق بود و منتظر تایید فروشنده میباشد";
    private static final String BUYER_REGISTER = "BUYER_REGISTER";
    private static final BigDecimal BRAT_CREDIT_TYPE = BigDecimal.ONE;
    private static final BigDecimal SYSTEM_USER_ID = BigDecimal.ZERO;

    private final WorkflowStateRepository workflowStateRepository;
    private final WorkflowStepRepository workflowStepRepository;
    private final FinancingRequestsRepository financingRequestsRepository;
    private final InvoicesRepository invoicesRepository;
    private final WorkflowService workflowService;

    /**
     * @return true if the request was transitioned, false if it was skipped
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public boolean advanceToSellerAccept(BigDecimal financingRequestsId) {
        // 1. Lock first: serializes with other scheduler instances and with the buyer's NEXT
        BigDecimal lockedStepId = workflowStateRepository.lockCurrentStepId(financingRequestsId);
        if (lockedStepId == null) {
            log.error("Tax inquiry advance skipped, workflow state not found. financingRequestsId={}", financingRequestsId);
            return false;
        }

        // 2. Re-check every condition under the lock
        Optional<WorkflowStep> currentStep = workflowStepRepository.findById(lockedStepId);
        if (currentStep.isEmpty() || !BUYER_REGISTER.equalsIgnoreCase(currentStep.get().getStepCode())) {
            log.info("Tax inquiry advance skipped, request no longer at BUYER_REGISTER. financingRequestsId={} stepId={}",
                    financingRequestsId, lockedStepId);
            return false;
        }

        FinancingRequests financingRequest = financingRequestsRepository.findById(financingRequestsId).orElse(null);
        if (financingRequest == null
                || financingRequest.getCreditType() == null
                || financingRequest.getCreditType().compareTo(BRAT_CREDIT_TYPE) != 0
                || financingRequest.getStatus() == null
                || !(financingRequest.getStatus().compareTo(BigDecimal.ONE) == 0
                || financingRequest.getStatus().compareTo(BigDecimal.valueOf(2)) == 0)) {
            log.info("Tax inquiry advance skipped, request not an active BRAT request. financingRequestsId={}",
                    financingRequestsId);
            return false;
        }

        List<Invoices> invoices = invoicesRepository.findByFinancingRequestsId(financingRequestsId);
        boolean allInquired = !invoices.isEmpty() && invoices.stream()
                .allMatch(invoice -> invoice.getInvoicesTaxStatus() != null
                        && invoice.getInvoicesTaxStatus().compareTo(BigDecimal.ONE) == 0);
        if (!allInquired) {
            log.info("Tax inquiry advance skipped, not all invoices inquired. financingRequestsId={}", financingRequestsId);
            return false;
        }

        // 3. Standard transition: state, FR status (via step), history, seller notification
        workflowService.transitionToNextStep(financingRequestsId, SYSTEM_USER_ID, "NEXT", TAX_INQUIRY_SUCCESS_COMMENT);
        log.info("Tax inquiry complete, financingRequestsId={} moved from BUYER_REGISTER to next step", financingRequestsId);
        return true;
    }
}
