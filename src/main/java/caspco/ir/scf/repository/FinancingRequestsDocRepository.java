package caspco.ir.scf.repository;

import caspco.ir.scf.model.FinancingRequestsDoc;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface FinancingRequestsDocRepository extends JpaRepository<FinancingRequestsDoc, BigDecimal> {

    Optional<FinancingRequestsDoc> findTopByFinancingRequestsIdAndIsEnableOrderByCreateDateDesc(BigDecimal financingRequestsId, BigDecimal isEnable);

    List<FinancingRequestsDoc> findByFinancingRequestsIdAndIsEnableOrderByCreateDateDesc(
            BigDecimal financingRequestsId,
            BigDecimal isEnable);

    List<FinancingRequestsDoc> findByFinancingRequestsIdOrderByCreateDateDesc(BigDecimal financingRequestsId);

    @Query(value = """
            SELECT ENDORSEMENT_SERIAL_NUMBER
            FROM FINANCING_REQUESTS_DOC
            WHERE FINANCING_REQUESTS_ID IN (
                SELECT MAX(FINANCING_REQUESTS_ID)
                FROM FINANCING_REQUESTS
                WHERE ROOT_PARENT_FINANCING_REQUESTS_ID = :rootParentFinancingRequestsId
                  AND CREDIT_TYPE IN (4)
                  AND STATUS IN (3, 8, 9)
            )
            """, nativeQuery = true)
    String findEndorsementSerialNumberByRootParentId(
            @Param("rootParentFinancingRequestsId") BigDecimal rootParentFinancingRequestsId);
}
