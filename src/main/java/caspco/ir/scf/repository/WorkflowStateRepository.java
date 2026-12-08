package caspco.ir.scf.repository;

import caspco.ir.scf.model.Invoices;
import caspco.ir.scf.model.WorkflowState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface WorkflowStateRepository extends JpaRepository<WorkflowState, BigDecimal> {
    Optional<WorkflowState> findByFinancingRequestsId(BigDecimal financingRequestsId);


    List<WorkflowState> findByAssignedToUserIdAndStatus(BigDecimal userId, String status);


    @Query("SELECT ws FROM WorkflowState ws " +
            "JOIN WorkflowStep step ON ws.currentStepId = step.workflowStepId " +
            "WHERE step.actorType = :actorType AND ws.status = :status")
    List<WorkflowState> findByActorTypeAndStatus(@Param("actorType") String actorType, @Param("status") String status);


    @Query("SELECT ws FROM WorkflowState ws " +
            "JOIN FinancingRequests fr ON ws.financingRequestsId = fr.financingRequestsId " +
            "JOIN CreditAccounts ca ON fr.creditAccountsId = ca.creditAccountsId " +
            "JOIN WorkflowStep step ON ws.currentStepId = step.workflowStepId " +
            "WHERE ca.companyId = :companyId AND step.actorType = 'BUYER' " +
            "AND ws.status = 'PENDING'")
    List<WorkflowState> findPendingForBuyerCompany(@Param("companyId") BigDecimal companyId);


    @Query("SELECT ws FROM WorkflowState ws " +
            "JOIN FinancingRequests fr ON ws.financingRequestsId = fr.financingRequestsId " +
            "JOIN WorkflowStep step ON ws.currentStepId = step.workflowStepId " +
            "WHERE fr.beneficiaryCompanyId = :companyId AND step.actorType = 'SELLER' " +
            "AND ws.status = 'PENDING'")
    List<WorkflowState> findPendingForSellerCompany(@Param("companyId") BigDecimal companyId);


    @Query("SELECT ws FROM WorkflowState ws " +
            "JOIN WorkflowStep step ON ws.currentStepId = step.workflowStepId " +
            "WHERE step.actorType = 'BANK' AND ws.assignedToBranchId = :providerBranchId " +
            "AND ws.status = 'PENDING'")
    List<WorkflowState> findPendingForBankBranch(@Param("providerBranchId") BigDecimal providerBranchId);


    @Query("SELECT DISTINCT ws FROM WorkflowState ws " +
            "JOIN WorkflowStep step ON ws.currentStepId = step.workflowStepId " +
            "JOIN FinancingRequests fr ON ws.financingRequestsId = fr.financingRequestsId " +
            "WHERE fr.creditType=1 AND step.actorType = 'SYSTEM' " +
            "AND step.stepCode IN ('THP1_SEPAM_CODE', 'BUYER_PAY_FEE_TO_EGH','FINAL_CHECK') " +
            "AND ws.currentStepId IN (3, 8,10) " +
            "AND fr.status IN (1, 2) " +
            "AND ws.status = 'PENDING'")
    List<WorkflowState> findPendingForSepamCode();

    @Query("SELECT DISTINCT ws FROM WorkflowState ws " +
            "JOIN WorkflowStep step ON ws.currentStepId = step.workflowStepId " +
            "JOIN FinancingRequests fr ON ws.financingRequestsId = fr.financingRequestsId " +
            "WHERE fr.creditType in(4,5) AND step.actorType = 'SYSTEM' " +
            "AND step.stepCode IN ('THP2_SEPAM_CODE','THP2_SEMAP_CODE_TO_EGH','DISCOUNT_FINAL_CHECK','TRANSFER_SEMAP_CODE','TRANSFER_SEMAP_CODE_TO_EGH','TRANSFER_FINAL_CHECK') " +
            "AND ws.currentStepId IN (25,27,29,68,69,71) " +
            "AND fr.status IN (1, 2) " +
            "AND ws.status = 'PENDING'")
    List<WorkflowState> findPendingForDiscountSepamCode();




    /**
     * Invoices awaiting tax inquiry (scheduler pass 1), limited to financing requests whose current
     * step is BUYER_REGISTER, TRANSFER_REGISTER or TRANSFER_SELLER_ACCEPT. Other steps are not affected.
     */
    @Query("SELECT i FROM Invoices i " +
            "JOIN FinancingRequests fr ON i.financingRequestsId = fr.financingRequestsId " +
            "JOIN WorkflowState ws ON ws.financingRequestsId = fr.financingRequestsId " +
            "JOIN WorkflowStep step ON ws.currentStepId = step.workflowStepId " +
            "WHERE i.invoicesTaxStatus = 0 " +
            "AND step.stepCode IN ('BUYER_REGISTER', 'TRANSFER_REGISTER', 'TRANSFER_SELLER_ACCEPT') " +
            "AND fr.status IN (1, 2) " +
//            "/*AND fr.sepamBaratNumber IS NOT NULL*/ AND i.invoicesTaxInquiryCount < 5 " +
            " AND i.invoicesTaxInquiryCount < 5 " +
            "ORDER BY i.financingRequestsId")
    List<Invoices>findPendingForTaxInquiry();

    /**
     * BRAT financing requests ready to be advanced from BUYER_REGISTER to SELLER_ACCEPT by the tax
     * inquiry scheduler (pass 2): at least one invoice and every invoice INVOICES_TAX_STATUS = 1.
     * Once advanced, a request is no longer at BUYER_REGISTER and is never selected again.
     */
    @Query("SELECT ws.financingRequestsId FROM WorkflowState ws " +
            "JOIN WorkflowStep step ON ws.currentStepId = step.workflowStepId " +
            "JOIN FinancingRequests fr ON fr.financingRequestsId = ws.financingRequestsId " +
            "WHERE step.stepCode = 'BUYER_REGISTER' " +
            "AND fr.creditType = 1 " +
            "AND ws.status = 'PENDING' " +
            "AND fr.status IN (1, 2) " +
            "AND EXISTS (SELECT 1 FROM Invoices i WHERE i.financingRequestsId = fr.financingRequestsId) " +
            "AND NOT EXISTS (SELECT 1 FROM Invoices i2 WHERE i2.financingRequestsId = fr.financingRequestsId " +
            "AND (i2.invoicesTaxStatus IS NULL OR i2.invoicesTaxStatus <> 1)) " +
            "ORDER BY ws.financingRequestsId")
    List<BigDecimal> findBratRequestsReadyForTaxAdvance();

    /**
     * Locks the WORKFLOW_STATE row of a financing request (SELECT ... FOR UPDATE) and returns its
     * current step id as committed in the database. Must be called inside a transaction; the lock
     * is held until that transaction ends.
     */
    @Query(value = "SELECT CURRENT_STEP_ID FROM WORKFLOW_STATE WHERE FINANCING_REQUESTS_ID = :financingRequestsId FOR UPDATE",
            nativeQuery = true)
    BigDecimal lockCurrentStepId(@Param("financingRequestsId") BigDecimal financingRequestsId);


    @Query("SELECT DISTINCT ws FROM WorkflowState ws " +
            "JOIN WorkflowStep step ON ws.currentStepId = step.workflowStepId " +
            "JOIN FinancingRequests fr ON ws.financingRequestsId = fr.financingRequestsId " +
            "WHERE fr.creditType=4 AND step.actorType = 'SYSTEM' " +
            "AND step.stepCode IN ('TRANSFER_WITHDRAWAL_ACCOUNT') " +
            "AND ws.currentStepId IN (66) " +
            "AND fr.status IN (1, 2) " +
            "AND ws.status = 'PENDING'")
    List<WorkflowState> findPendingForCommission();

}

