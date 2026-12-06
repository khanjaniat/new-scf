package caspco.ir.scf.repository;

import caspco.ir.scf.dto.FinancialRequestStatusCountDTO;
import caspco.ir.scf.dto.FinancialRequestStatusCreditTypeCountDTO;
import caspco.ir.scf.dto.FinancialRequestWorkflowStepCountDTO;
import caspco.ir.scf.dto.FinancingRequestWithRemainingDTO;
import caspco.ir.scf.dto.system.DiscountInquiryRowDTO;
import caspco.ir.scf.model.CancelBaratDto;
import caspco.ir.scf.model.FinancingRequests;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@Repository
public interface FinancingRequestsRepository extends JpaRepository<FinancingRequests, BigDecimal> {

//    @Query("SELECT new caspco.ir.scf.dto.FinancialRequestStatusCreditTypeCountDTO(" +
//            "fr.status, st.financingRequestsStatusName, fr.creditType, ct.name, COUNT(fr.financingRequestsId)) " +
//            "FROM FinancingRequests fr " +
//            "LEFT JOIN FinancingRequestsStatus st ON st.financingRequestsStatusId = fr.status " +
//            "LEFT JOIN fr.creditTypeEntity ct " +
//            "WHERE (:branchId IS NULL OR fr.branchId = :branchId) " +
//            "GROUP BY fr.status, st.financingRequestsStatusName, fr.creditType, ct.name " +
//            "ORDER BY fr.status, fr.creditType")
//    List<FinancialRequestStatusCreditTypeCountDTO> countAllGroupedByStatusAndCreditTypeAll(
//            @Param("branchId") BigDecimal branchId);


    @Query("""
            SELECT new caspco.ir.scf.dto.FinancialRequestStatusCreditTypeCountDTO(
                    CASE
                        WHEN fr.status IN (1, 2) THEN 0
                        WHEN fr.status IN (3, 8,9) THEN 1
                        ELSE -1
                    END as  status,
                     CASE
                        WHEN fr.status IN (1, 2) THEN 'در حال بررسی'
                        WHEN fr.status IN (3, 8,9) THEN 'نهایی شده'
                        ELSE 'رد شده'
                    END as  financingRequestsStatusName,
                    fr.creditType,
                    ct.name,
                    COUNT(fr.financingRequestsId)
                )
                FROM FinancingRequests fr
                LEFT JOIN FinancingRequestsStatus st
                    ON st.financingRequestsStatusId = fr.status
                LEFT JOIN fr.creditTypeEntity ct
                WHERE (:branchId IS NULL OR fr.branchId = :branchId)
                GROUP BY
                      CASE
                        WHEN fr.status IN (1, 2) THEN 0
                        WHEN fr.status IN (3, 8,9) THEN 1
                        ELSE -1
                    END,
                     CASE
                        WHEN fr.status IN (1, 2) THEN 'در حال بررسی'
                        WHEN fr.status IN (3, 8,9) THEN 'نهایی شده'
                        ELSE 'رد شده'
                    END ,
                    fr.creditType,
                    ct.name
                ORDER BY
                    fr.creditType
            """)
    List<FinancialRequestStatusCreditTypeCountDTO> countAllGroupedByStatusAndCreditType(
            @Param("branchId") BigDecimal branchId);


    @Query("SELECT new caspco.ir.scf.dto.FinancialRequestStatusCountDTO(" +
            "fr.status, st.financingRequestsStatusName, COUNT(fr.financingRequestsId)) " +
            "FROM FinancingRequests fr " +
            "LEFT JOIN FinancingRequestsStatus st ON st.financingRequestsStatusId = fr.status " +
            "WHERE (:branchId IS NULL OR fr.branchId = :branchId) " +
            "GROUP BY fr.status, st.financingRequestsStatusName " +
            "ORDER BY fr.status")
    List<FinancialRequestStatusCountDTO> countAllGroupedByStatus(@Param("branchId") BigDecimal branchId);

    @Query("SELECT new caspco.ir.scf.dto.FinancialRequestWorkflowStepCountDTO(" +
            "ws.currentStepId, step.stepCode, step.stepName, fr.creditType, ct.name, COUNT(fr.financingRequestsId)) " +
            "FROM FinancingRequests fr " +
            "LEFT JOIN fr.workflowState ws " +
            "LEFT JOIN ws.currentStep step " +
            "LEFT JOIN fr.creditTypeEntity ct " +
            "WHERE fr.status IN (1,2) AND (:branchId IS NULL OR fr.branchId = :branchId) " +
            "GROUP BY ws.currentStepId, step.stepCode, step.stepName, fr.creditType, ct.name " +
            "ORDER BY ws.currentStepId, fr.creditType")
    List<FinancialRequestWorkflowStepCountDTO> countOpenGroupedByWorkflowStep(@Param("branchId") BigDecimal branchId);


    @Query(value = """
            SELECT fr FROM FinancingRequests fr
            JOIN CreditAccounts ca ON fr.creditAccountsId = ca.creditAccountsId
            WHERE ca.companyId = :companyId
              AND (:branchId IS NULL OR fr.branchId = :branchId)
              AND (:status IS NULL OR fr.status = :status)
              AND (:creditType IS NULL OR fr.creditType = :creditType)
            """,
            countQuery = """
            SELECT COUNT(fr) FROM FinancingRequests fr
            JOIN CreditAccounts ca ON fr.creditAccountsId = ca.creditAccountsId
            WHERE ca.companyId = :companyId
              AND (:branchId IS NULL OR fr.branchId = :branchId)
              AND (:status IS NULL OR fr.status = :status)
              AND (:creditType IS NULL OR fr.creditType = :creditType)
            """)
    Page<FinancingRequests> findByCustomerCompanyId(
            @Param("companyId") BigDecimal companyId,
            @Param("branchId") BigDecimal branchId,
            @Param("status") BigDecimal status,
            @Param("creditType") BigDecimal creditType,
            Pageable pageable);

    List<FinancingRequests> findByBeneficiaryCompanyId(BigDecimal sellerCompanyId);

    List<FinancingRequests> findByStatus(BigDecimal status);

    List<FinancingRequests> findByParentFinancingRequestsIdAndStatusInOrderByCreatedDateDesc(
            BigDecimal parentFinancingRequestsId,
            List<BigDecimal> statuses
    );

    List<FinancingRequests> findByParentFinancingRequestsIdAndCreditTypeAndStatusInOrderByCreatedDateDesc(
            BigDecimal parentFinancingRequestsId,
            BigDecimal creditType,
            List<BigDecimal> statuses
    );


    @Query("SELECT DISTINCT fr FROM FinancingRequests fr " +
            "JOIN FETCH fr.beneficiaryCompany " +
            "LEFT JOIN FETCH fr.providerBranch " +
            "JOIN CreditAccounts ca ON fr.creditAccountsId = ca.creditAccountsId " +
            "INNER JOIN Invoices i ON fr.financingRequestsId = i.financingRequestsId " +
            "WHERE ca.companyId = :companyId " +
            "ORDER BY fr.createdDate DESC")
    Page<FinancingRequests> findByBuyerCompanyIdWithInvoices(
            @Param("companyId") BigDecimal companyId,
            Pageable pageable);


    @Query("SELECT DISTINCT fr FROM FinancingRequests fr " +
            "JOIN FETCH fr.beneficiaryCompany " +
            "LEFT JOIN FETCH fr.providerBranch " +
            "INNER JOIN Invoices i ON fr.financingRequestsId = i.financingRequestsId " +
            "WHERE fr.beneficiaryCompanyId = :companyId " +
            "ORDER BY fr.createdDate DESC")
    Page<FinancingRequests> findBySellerCompanyIdWithInvoices(
            @Param("companyId") BigDecimal companyId,
            Pageable pageable);


    @Query("SELECT DISTINCT fr FROM FinancingRequests fr " +
            "JOIN FETCH fr.beneficiaryCompany " +
            "LEFT JOIN FETCH fr.providerBranch " +
            "LEFT JOIN Invoices i ON fr.financingRequestsId = i.financingRequestsId " +
            "JOIN FETCH fr.workflowState ws " +
            "JOIN FETCH ws.currentStep step " +
            "WHERE fr.status IN (1,2) AND fr.creditType IN :creditType  AND step.actorType = 'BANK' " +
            "ORDER BY fr.createdDate DESC")
    Page<FinancingRequests> findReviweInvoices(
                                               @Param("creditType") List<BigDecimal> creditType,
                                               Pageable pageable);


    @Query("SELECT DISTINCT fr FROM FinancingRequests fr " +
            "JOIN FETCH fr.beneficiaryCompany " +
            "LEFT JOIN FETCH fr.providerBranch " +
            "INNER JOIN Invoices i ON fr.financingRequestsId = i.financingRequestsId " +
            " where fr.status in (3)  ORDER BY fr.createdDate DESC")
    Page<FinancingRequests> findSuccessInvoices(Pageable pageable);

    @Query("SELECT DISTINCT fr FROM FinancingRequests fr " +
            "JOIN FETCH fr.beneficiaryCompany " +
            "LEFT JOIN FETCH fr.providerBranch " +
            "INNER JOIN Invoices i ON fr.financingRequestsId = i.financingRequestsId " +
            " where fr.status in (4,5,6,7)  ORDER BY fr.createdDate DESC")
    Page<FinancingRequests> findFailInvoices(Pageable pageable);

    @Query("SELECT DISTINCT fr FROM FinancingRequests fr " +
            "JOIN FETCH fr.beneficiaryCompany " +
            "LEFT JOIN FETCH fr.providerBranch " +
            "INNER JOIN Invoices i ON fr.financingRequestsId = i.financingRequestsId " +
            " where fr.status in (2)  ORDER BY fr.createdDate DESC")
    Page<FinancingRequests> findreViweInvoices(Pageable pageable);


    @Query("SELECT DISTINCT fr FROM FinancingRequests fr " +
            "LEFT JOIN FETCH fr.beneficiaryCompany " +
            "LEFT JOIN FETCH fr.providerBranch " +
            "LEFT JOIN Invoices i ON fr.financingRequestsId = i.financingRequestsId " +
            "LEFT JOIN FinancingSettelments fs ON fs.financingRequestId = fr.financingRequestsId " +
            "WHERE (fr.status IN (8) or (fr.status = 9 and fs.issuerPaidStatus = 0)) AND fr.creditType = 1 " +
            "AND (:branchId IS NULL OR fr.branchId = :branchId) " +
            "ORDER BY fr.createdDate DESC")
    Page<FinancingRequests> findDueDateInvoices(@Param("branchId") BigDecimal branchId, Pageable pageable);


    @Query("SELECT DISTINCT fr FROM FinancingRequests fr " +
            "JOIN FETCH fr.beneficiaryCompany " +
            "LEFT JOIN FETCH fr.providerBranch " +
            "INNER JOIN Invoices i ON fr.financingRequestsId = i.financingRequestsId " +
            "WHERE fr.status IN :statuses " +
            "ORDER BY fr.createdDate DESC")
    Page<FinancingRequests> findByStatusInWithInvoices(@Param("statuses") List<BigDecimal> statuses, Pageable pageable);


    @Query("SELECT DISTINCT fr FROM FinancingRequests fr " +
            "JOIN FETCH fr.beneficiaryCompany " +
            "LEFT JOIN FETCH fr.providerBranch " +
            "JOIN CreditAccounts ca ON fr.creditAccountsId = ca.creditAccountsId " +
            "LEFT JOIN Invoices i ON fr.financingRequestsId = i.financingRequestsId " +
            "WHERE ca.companyId = :companyId AND fr.creditType= :creditTypes AND fr.status IN :statuses " +
            "ORDER BY fr.createdDate DESC")
    Page<FinancingRequests> findByBuyerCompanyIdAndStatusInWithInvoices(
            @Param("companyId") BigDecimal companyId,
            @Param("statuses") List<BigDecimal> statuses,
            @Param("creditTypes") BigDecimal creditTypes,
            Pageable pageable);

    @Query(value = "SELECT new caspco.ir.scf.dto.FinancingRequestWithRemainingDTO(fr, fa.remainingAmount) " +
            "FROM FinancingRequests fr " +
            "JOIN fr.beneficiaryCompany " +
            "LEFT JOIN fr.providerBranch " +
            "JOIN CreditAccounts ca ON fr.creditAccountsId = ca.creditAccountsId " +
            "LEFT JOIN FinancingAllocations fa ON fa.financingRequestsId = fr.financingRequestsId " +
            "AND fa.beneficiaryCompanyId = fr.beneficiaryCompanyId " +
            "WHERE ca.companyId = :companyId AND fr.creditType IN :creditTypeId " +
            "ORDER BY fr.createdDate DESC",
            countQuery = "SELECT COUNT(DISTINCT fr) " +
            "FROM FinancingRequests fr " +
            "JOIN CreditAccounts ca ON fr.creditAccountsId = ca.creditAccountsId " +
            "LEFT JOIN FinancingAllocations fa ON fa.financingRequestsId = fr.financingRequestsId " +
            "AND fa.beneficiaryCompanyId = fr.beneficiaryCompanyId " +
            "WHERE ca.companyId = :companyId AND fr.creditType IN :creditTypeId")
    Page<FinancingRequestWithRemainingDTO> findByBuyerCompanyIdAndStatusInWithInvoices(
            @Param("companyId") BigDecimal companyId,
            @Param("creditTypeId") List<BigDecimal> creditTypeId,
            Pageable pageable);


    @Query("SELECT DISTINCT fr FROM FinancingRequests fr " +
            "JOIN FETCH fr.beneficiaryCompany " +
            "LEFT JOIN FETCH fr.providerBranch " +
            "LEFT JOIN Invoices i ON fr.financingRequestsId = i.financingRequestsId " +
            "WHERE fr.beneficiaryCompanyId = :companyId AND fr.status IN :statuses " +
            "ORDER BY fr.createdDate DESC")
    Page<FinancingRequests> findBySellerCompanyIdAndStatusInWithInvoices(
            @Param("companyId") BigDecimal companyId,
            @Param("statuses") List<BigDecimal> statuses,
            Pageable pageable);

    @Query(value = "SELECT new caspco.ir.scf.dto.FinancingRequestWithRemainingDTO(fr, fa.remainingAmount) " +
            "FROM FinancingRequests fr " +
            "JOIN fr.beneficiaryCompany " +
            "LEFT JOIN fr.providerBranch " +
            "LEFT JOIN FinancingAllocations fa ON fa.financingRequestsId = fr.financingRequestsId " +
            "AND fa.beneficiaryCompanyId = fr.beneficiaryCompanyId " +
            "WHERE fr.beneficiaryCompanyId = :companyId AND fr.creditType IN :creditTypeId " +
            "ORDER BY fr.createdDate DESC",
            countQuery = "SELECT COUNT(DISTINCT fr) " +
            "FROM FinancingRequests fr " +
            "LEFT JOIN FinancingAllocations fa ON fa.financingRequestsId = fr.financingRequestsId " +
            "AND fa.beneficiaryCompanyId = fr.beneficiaryCompanyId " +
            "WHERE fr.beneficiaryCompanyId = :companyId AND fr.creditType IN :creditTypeId")
    Page<FinancingRequestWithRemainingDTO> findBySellerCompanyIdAndcreditTypeWithInvoices(
            @Param("companyId") BigDecimal companyId,
            @Param("creditTypeId") List<BigDecimal> creditTypeId,
            Pageable pageable);


    @Query("SELECT DISTINCT fr FROM FinancingRequests fr " +
            "JOIN FETCH fr.beneficiaryCompany " +
            "LEFT JOIN FETCH fr.providerBranch " +
            "LEFT JOIN CreditAccounts ca ON fr.creditAccountsId = ca.creditAccountsId " +
            "INNER JOIN Invoices i ON fr.financingRequestsId = i.financingRequestsId " +
            "WHERE fr.status IN :statuses AND (fr.beneficiaryCompanyId = :companyId OR ca.companyId = :companyId) " +
            "ORDER BY fr.createdDate DESC")
    Page<FinancingRequests> findByCompanyIdAndStatusInWithInvoices(
            @Param("companyId") BigDecimal companyId,
            @Param("statuses") List<BigDecimal> statuses,
            Pageable pageable);

    @Query("SELECT DISTINCT fr FROM FinancingRequests fr " +
            "LEFT JOIN CreditAccounts ca ON fr.creditAccountsId = ca.creditAccountsId " +
            "WHERE (fr.beneficiaryCompanyId = :companyId OR ca.companyId = :companyId) " +
            "AND fr.status IN (1,2,4,5) " +
            "ORDER BY fr.createdDate DESC")
    List<FinancingRequests> findByCompanyIdAndStatusOpen(@Param("companyId") BigDecimal companyId);

    @Query("SELECT COUNT(DISTINCT fr.financingRequestsId) FROM FinancingRequests fr " +
            "WHERE fr.beneficiaryCompanyId = :companyId  " +
            "AND fr.status IN (1,2,4,5)")
    long countByCompanyIdAndStatusOpen(@Param("companyId") BigDecimal companyId);

    @Query("SELECT COUNT(DISTINCT fr.financingRequestsId) FROM FinancingRequests fr " +
            "WHERE fr.parentFinancingRequestsId = :parentFinancingRequestsId " +
            "AND fr.status IN (1,2,4,5)")
    long countByParentFinancingRequestsIdAndStatusOpen(
            @Param("parentFinancingRequestsId") BigDecimal parentFinancingRequestsId);

    @Query("SELECT COUNT(DISTINCT fr.financingRequestsId) FROM FinancingRequests fr " +
            "WHERE fr.rootParentFinancingRequestsId = :rootParentFinancingRequestsId " +
            "AND fr.status IN (1,2,4,5)")
    long countByRootParentFinancingRequestsIdAndStatusOpen(
            @Param("rootParentFinancingRequestsId") BigDecimal rootParentFinancingRequestsId);

    @Query("SELECT COUNT(DISTINCT fr.financingRequestsId) FROM FinancingRequests fr " +
            "WHERE fr.creditAccountsId = :creditAccountsId  " +
            "AND fr.status IN (1,2,4,5)")
    long countByCreditAccountIdAndStatusOpen(@Param("creditAccountsId") BigDecimal creditAccountsId);

    @Query("SELECT fr FROM FinancingRequests fr LEFT JOIN FETCH fr.creditAccounts WHERE fr.financingRequestsId = :id")
    Optional<FinancingRequests> findByIdWithCreditAccounts(@Param("id") BigDecimal id);


    @Query("SELECT DISTINCT fr FROM FinancingRequests fr "
            + "LEFT JOIN FETCH fr.beneficiaryCompany "
            + "LEFT JOIN FETCH fr.creditAccounts ca "
            + "LEFT JOIN FETCH ca.company "
            + "LEFT JOIN FETCH fr.providerCompany "
            + "WHERE fr.financingRequestsId = :id")
    Optional<FinancingRequests> findByIdWithPayParties(@Param("id") BigDecimal id);


    @Query("SELECT DISTINCT fr FROM FinancingRequests fr " +
            "LEFT JOIN FETCH fr.beneficiaryCompany sc " +
            "LEFT JOIN FETCH sc.companyAccounts ca " +
            "LEFT JOIN FETCH fr.creditAccounts ca2 " +
            "LEFT JOIN FETCH ca2.company " +
            "WHERE fr.financingRequestsId = :id and ca.isPrimary = 1 AND ca.status = 1")
    Optional<FinancingRequests> findByIdWithSellerAndBuyerCompany(@Param("id") BigDecimal id);


    @Query("SELECT DISTINCT fr FROM FinancingRequests fr " +
            "JOIN FETCH fr.beneficiaryCompany " +
            "LEFT JOIN FETCH fr.providerBranch " +
            "INNER JOIN Invoices i ON fr.financingRequestsId = i.financingRequestsId  where fr.status in (1,2)" +
            "ORDER BY fr.createdDate DESC")
    Page<FinancingRequests> findAllReviewWithInvoices(Pageable pageable);


    @Query(value = "SELECT CASE "
            + "WHEN NOT EXISTS (SELECT 1 FROM FINANCING_REQUESTS fr WHERE fr.FINANCING_REQUESTS_ID = :financingRequestsId) THEN -1 "
            + "WHEN NOT EXISTS (SELECT 1 FROM FINANCING_REQUESTS fr "
            + "INNER JOIN CREDIT_ACCOUNTS ca ON fr.CREDIT_ACCOUNTS_ID = ca.CREDIT_ACCOUNTS_ID "
            + "WHERE fr.FINANCING_REQUESTS_ID = :financingRequestsId AND ca.COMPANY_ID = :buyerCompanyId) THEN 0 "
            + "ELSE 1 END FROM DUAL",
            nativeQuery = true)
    BigDecimal resolveFinancingRequestBuyerCompanyMatch(
            @Param("financingRequestsId") BigDecimal financingRequestsId,
            @Param("buyerCompanyId") BigDecimal buyerCompanyId);


    @Query(value = "SELECT CASE "
            + "WHEN NOT EXISTS (SELECT 1 FROM FINANCING_REQUESTS fr WHERE fr.FINANCING_REQUESTS_ID = :financingRequestsId and fr.BENEFICIARY_COMPANY_ID = :beneficiaryCompanyId) THEN 0 "
            + "ELSE 1 END FROM DUAL",
            nativeQuery = true)
    BigDecimal resolveFinancingRequestBeneficiaryDiscountCompanyMatch(
            @Param("financingRequestsId") BigDecimal financingRequestsId,
            @Param("beneficiaryCompanyId") BigDecimal beneficiaryCompanyId);


    @Query("SELECT new caspco.ir.scf.model.CancelBaratDto(fr,fe.requestId,co.nationalId,co.companyType,pr.branchSwiftCode) FROM FinancingRequests fr " +
            "LEFT JOIN CreditAccounts cr on fr.creditAccountsId=cr.creditAccountsId " +
            "LEFT JOIN ProviderBranch pr on pr.providerBranchId=cr.branchId " +
            "LEFT JOIN Company co on cr.companyId=co.companyId " +
            "LEFT JOIN FeePay fe on fr.financingRequestsId=fe.financingRequestsId" +
            "  WHERE fr.status in (4,5)")
    List<CancelBaratDto> findForCancleBarat();

    @Modifying
    @Query("UPDATE FinancingRequests fr SET fr.status = :status WHERE fr.financingRequestsId = :financingRequestsId")
    void updatefinancingRequestsIdStatus(@Param("financingRequestsId") BigDecimal financingRequestsId,
                                         @Param("status") BigDecimal status);


//    @Query("SELECT new caspco.ir.scf.model.CancelBaratDto(fr,fe.requestId,co.nationalId,co.companyType,pr.branchCode) FROM FinancingRequests fr " +
//            "LEFT JOIN CreditAccounts cr on fr.creditAccountsId=cr.creditAccountsId " +
//            "LEFT JOIN Company co on cr.companyId=co.companyId " +
//            "  WHERE fr.status in (3,8,9)")
//    List<CancelBaratDto> findFinalSignDoc(@Param("financingRequestsId") BigDecimal financingRequestsId);


    @Query("SELECT DISTINCT fr FROM FinancingRequests fr " +
            "JOIN FETCH fr.beneficiaryCompany beneficiary " +
            "LEFT JOIN FETCH fr.providerBranch " +
            "LEFT JOIN fr.creditAccounts ca " +
            "LEFT JOIN ca.company buyer " +
            "LEFT JOIN Invoices i ON fr.financingRequestsId = i.financingRequestsId " +
            "WHERE fr.status IN :statuses " +
            "AND (:branchId IS NULL OR fr.branchId = :branchId) " +
            "AND (:beneficiaryNationalId IS NULL OR beneficiary.nationalId = :beneficiaryNationalId) " +
            "AND (:beneficiaryCompanyName IS NULL OR LOWER(beneficiary.name) LIKE LOWER(CONCAT('%', :beneficiaryCompanyName, '%'))) " +
            "AND (:buyerNationalId IS NULL OR buyer.nationalId = :buyerNationalId) " +
            "AND (:buyerCompanyName IS NULL OR LOWER(buyer.name) LIKE LOWER(CONCAT('%', :buyerCompanyName, '%'))) " +
            "AND (:startDate IS NULL OR fr.createdDate >= :startDate) " +
            "AND (:endDate IS NULL OR  fr.createdDate <= :endDate) " +
            "AND fr.creditType IN :creditTypeIds " +
            "ORDER BY fr.createdDate DESC")
    Page<FinancingRequests> searchBarart(
            @Param("statuses") List<BigDecimal> statuses,
            @Param("branchId") BigDecimal branchId,
            @Param("beneficiaryNationalId") String beneficiaryNationalId,
            @Param("beneficiaryCompanyName") String beneficiaryCompanyName,
            @Param("buyerNationalId") String buyerNationalId,
            @Param("buyerCompanyName") String buyerCompanyName,
            @Param("startDate") Date startDate,
            @Param("endDate") Date endDate,
            @Param("creditTypeIds") List<BigDecimal> creditTypeIds,
            Pageable pageable);


    @Query("SELECT DISTINCT fr FROM FinancingRequests fr " +
            "JOIN FETCH fr.beneficiaryCompany " +
            "LEFT JOIN FETCH fr.providerBranch " +
            "INNER JOIN Invoices i ON fr.financingRequestsId = i.financingRequestsId " +
            "WHERE fr.creditType = :creditType AND fr.status = :status " +
            "AND (:branchId IS NULL OR fr.branchId = :branchId) " +
            "ORDER BY fr.createdDate DESC")
    Page<FinancingRequests> findByCreditTypeAndStatusWithInvoices(
            @Param("creditType") BigDecimal creditType,
            @Param("status") BigDecimal status,
            @Param("branchId") BigDecimal branchId,
            Pageable pageable);

    @Query("""
            SELECT DISTINCT fr FROM FinancingRequests fr
            LEFT JOIN FETCH fr.creditAccounts ca
            LEFT JOIN FETCH ca.company
            LEFT JOIN FETCH fr.providerBranch
            WHERE fr.sepamBaratNumber = :sepamBaratNumber
              AND fr.creditType = :creditType
              AND fr.status = :status
            """)
    Optional<FinancingRequests> findBySepamBaratNumberAndCreditTypeAndStatus(
            @Param("sepamBaratNumber") String sepamBaratNumber,
            @Param("creditType") BigDecimal creditType,
            @Param("status") BigDecimal status);

    Optional<FinancingRequests> findFirstByParentFinancingRequestsIdAndBeneficiaryCompanyIdAndCreditTypeAndStatusInOrderByCreatedDateDesc(
            BigDecimal parentFinancingRequestsId,
            BigDecimal beneficiaryCompanyId,
            BigDecimal creditType,
            List<BigDecimal> statuses);


    @Query("SELECT DISTINCT fr FROM FinancingRequests fr " +
            "LEFT JOIN FETCH fr.beneficiaryCompany " +
            "LEFT JOIN FETCH fr.providerBranch " +
            "LEFT JOIN Invoices i ON fr.financingRequestsId = i.financingRequestsId " +
            "LEFT JOIN FinancingSettelments fs ON fs.financingRequestId = fr.financingRequestsId " +
            " where (fr.status in (8) or (fr.status = 9 and fs.issuerPaidStatus = 0)) and fr.creditType=1 ORDER BY fr.createdDate DESC")
    List<FinancingRequests> findDueDateTosettleBarat();

    @Query("SELECT DISTINCT fr FROM FinancingRequests fr " +
            "LEFT JOIN FETCH fr.beneficiaryCompany " +
            "LEFT JOIN FETCH fr.providerBranch " +
            "LEFT JOIN Invoices i ON fr.financingRequestsId = i.financingRequestsId " +
            "WHERE fr.status IN (8, 9) AND fr.creditType = 1 " +
            "AND NOT EXISTS (SELECT 1 FROM Repayments r WHERE r.financingRequestsId = fr.financingRequestsId) " +
            "AND (:branchId IS NULL OR fr.branchId = :branchId) " +
            "ORDER BY fr.createdDate DESC")
    Page<FinancingRequests> findElectronicBaratForRepayment(@Param("branchId") BigDecimal branchId, Pageable pageable);

    @Query("""
            SELECT new caspco.ir.scf.dto.system.DiscountInquiryRowDTO(
                fr.sepamBaratNumber,
                fa.remainingAmount,
                fa.createdDate,
                fpr.sepamBaratNumber,
                fpr.requestedDueDate,
                fpr.approvedDueDate,
                fap.remainingAmount,
                fap.originalAmount,
                co.nationalId,
                co.name,
                ac.iban,
                ac.cif,
                ac.shahabCode,
                fr.status,
                frs.financingRequestsStatusName,
                ct.name,
                ct.creditTypeId,
                buyer.nationalId,
                buyer.name,
                fr.financingRequestsId,
                fa.financingAllocationsId
            )
            FROM FinancingRequests fr
            INNER JOIN FinancingAllocations fa ON fa.financingRequestsId = fr.financingRequestsId
            INNER JOIN FinancingRequests fpr ON fpr.financingRequestsId = fr.rootParentFinancingRequestsId
            INNER JOIN FinancingAllocations fap ON fap.financingRequestsId = fpr.financingRequestsId
            INNER JOIN Company co ON co.companyId = fr.beneficiaryCompanyId
            INNER JOIN CompanyAccounts ac ON ac.companyId = co.companyId
                AND ac.isPrimary = 1
                AND ac.status = 1
            INNER JOIN FinancingRequestsStatus frs ON frs.financingRequestsStatusId = fr.status
            INNER JOIN CreditType ct ON ct.creditTypeId = fr.creditType
            LEFT JOIN FinancingRequests parentFr ON parentFr.financingRequestsId = fr.parentFinancingRequestsId
            LEFT JOIN CreditAccounts parentCa ON parentCa.creditAccountsId = parentFr.creditAccountsId
            LEFT JOIN Company buyer ON buyer.companyId = parentCa.companyId
            WHERE fr.creditType = 5
              AND fr.status = 3
              AND fr.sepamBaratNumber = :baratDiscountCode
              AND (:cif IS NULL OR ac.cif = :cif)
            """)
    List<DiscountInquiryRowDTO> findDiscountInquiryRows(
            @Param("baratDiscountCode") String baratDiscountCode,
            @Param("cif") BigDecimal cif);

}

