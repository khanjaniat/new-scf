package caspco.ir.scf.repository;

import caspco.ir.scf.model.Invoices;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface InvoicesRepository extends JpaRepository<Invoices, BigDecimal> {
    

    List<Invoices> findByFinancingRequestsId(BigDecimal financingRequestsId);

    Page<Invoices> findByFinancingRequestsId(BigDecimal financingRequestsId, Pageable pageable);

    List<Invoices> findByFinancingRequestsIdIn(List<BigDecimal> financingRequestsIds);

//    Optional<Invoices> findByFinancingRequestsIdAndTaxId(BigDecimal financingRequestsId, BigDecimal taxId);


    

    @Query("SELECT i FROM Invoices i " +
           "JOIN FinancingRequests fr ON i.financingRequestsId = fr.financingRequestsId " +
           "LEFT JOIN CreditAccounts ca ON fr.creditAccountsId = ca.creditAccountsId " +
           "WHERE i.financingRequestsId = :financingRequestsId " +
           "AND (ca.companyId = :companyId OR fr.beneficiaryCompanyId = :companyId)")
    List<Invoices> findByFinancingRequestsIdAndCompanyId(
            @Param("financingRequestsId") BigDecimal financingRequestsId,
            @Param("companyId") BigDecimal companyId);


    @Query("SELECT i FROM Invoices i " +
            "JOIN FinancingRequests fr ON i.financingRequestsId = fr.financingRequestsId " +
            "LEFT JOIN CreditAccounts ca ON fr.creditAccountsId = ca.creditAccountsId " +
            "WHERE i.financingRequestsId = :financingRequestsId " +
            "AND (ca.companyId = :companyId OR fr.beneficiaryCompanyId = :companyId)")
    Page<Invoices> findByFinancingRequestsIdAndCompanyIdByPage(
            @Param("financingRequestsId") BigDecimal financingRequestsId,
            @Param("companyId") BigDecimal companyId, Pageable pageable);



    @Query("SELECT i FROM Invoices i " +
           "JOIN FinancingRequests fr ON i.financingRequestsId = fr.financingRequestsId " +
           "LEFT JOIN CreditAccounts ca ON fr.creditAccountsId = ca.creditAccountsId " +
           "WHERE i.invoicesId = :invoicesId " +
           "AND (ca.companyId = :companyId OR fr.beneficiaryCompanyId = :companyId)")
    java.util.Optional<Invoices> findByInvoicesIdAndCompanyId(
            @Param("invoicesId") BigDecimal invoicesId,
            @Param("companyId") BigDecimal companyId);
}

