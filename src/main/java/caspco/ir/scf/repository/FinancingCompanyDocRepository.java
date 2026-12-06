package caspco.ir.scf.repository;

import caspco.ir.scf.model.FinancingCompanyDoc;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface FinancingCompanyDocRepository extends JpaRepository<FinancingCompanyDoc, BigDecimal> {

    List<FinancingCompanyDoc> findByFinancingRequestIdOrderByCreateDateDesc(BigDecimal financingRequestId);

    List<FinancingCompanyDoc> findByFinancingRequestIdAndDocTypeOrderByCreateDateDesc(
            BigDecimal financingRequestId, BigDecimal docType);

    Optional<FinancingCompanyDoc> findFirstByFinancingRequestIdAndDocTypeOrderByCreateDateDesc(
            BigDecimal financingRequestId, BigDecimal docType);

    @Query("SELECT fcd FROM FinancingCompanyDoc fcd "
            + "JOIN FinancingRequests fr ON fcd.financingRequestId = fr.financingRequestsId "
            + "LEFT JOIN CreditAccounts ca ON fr.creditAccountsId = ca.creditAccountsId "
            + "LEFT JOIN FinancingRequests parentFr ON fr.parentFinancingRequestsId = parentFr.financingRequestsId "
            + "LEFT JOIN CreditAccounts parentCa ON parentFr.creditAccountsId = parentCa.creditAccountsId "
            + "WHERE fcd.financingRequestId = :financingRequestId "
            + "AND fcd.docType = :docType "
            + "AND (fr.beneficiaryCompanyId = :companyId "
            + "     OR ca.companyId = :companyId "
            + "     OR parentFr.beneficiaryCompanyId = :companyId "
            + "     OR parentCa.companyId = :companyId) "
            + "ORDER BY fcd.createDate DESC")
    Optional<FinancingCompanyDoc> findFirstByFinancingRequestIdAndDocTypeAndCompanyIdOrderByCreateDateDesc(
            @Param("financingRequestId") BigDecimal financingRequestId,
            @Param("docType") BigDecimal docType,
            @Param("companyId") BigDecimal companyId);
}
