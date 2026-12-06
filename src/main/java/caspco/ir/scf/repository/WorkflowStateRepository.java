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




    @Query("SELECT i FROM Invoices i " +
            "JOIN FinancingRequests fr ON i.financingRequestsId = fr.financingRequestsId " +
            "WHERE i.invoicesTaxStatus = 0 " +
            "AND fr.status IN (1, 2) " +
//            "/*AND fr.sepamBaratNumber IS NOT NULL*/ AND i.invoicesTaxInquiryCount < 5 " +
            " AND i.invoicesTaxInquiryCount < 5 " +
            "ORDER BY i.financingRequestsId")
    List<Invoices> findPendingForTaxInquiry();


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

