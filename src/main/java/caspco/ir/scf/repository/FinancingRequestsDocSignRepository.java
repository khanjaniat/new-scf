package caspco.ir.scf.repository;

import caspco.ir.scf.model.FinancingRequestsDocSign;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface FinancingRequestsDocSignRepository extends JpaRepository<FinancingRequestsDocSign, BigDecimal> {


    List<FinancingRequestsDocSign> findByFinancingRequestsSignId(BigDecimal financingRequestsDocId);

    Optional<FinancingRequestsDocSign> findByFinancingRequestsSignIdAndSignatureId(
            BigDecimal financingRequestsDocId,
            BigDecimal signatureId);


    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = "UPDATE FINANCING_REQUESTS_DOC_SIGN s SET s.ISENABLE = 0 WHERE EXISTS ("
            + "SELECT 1 FROM FINANCING_REQUESTS_DOC d WHERE d.FINANCING_REQUESTS_DOC_ID = s.FINANCING_REQUESTS_SIGN_ID "
            + "AND d.FINANCING_REQUESTS_ID = :financingRequestsId)", nativeQuery = true)
    int disableAllSignRowsForFinancingRequest(@Param("financingRequestsId") BigDecimal financingRequestsId);

    Optional<FinancingRequestsDocSign> findByFinancingRequestsSignIdAndSignerNationalCode(
            BigDecimal financingRequestsDocId,
            String natinalCode);

}
