package caspco.ir.scf.repository;

import caspco.ir.scf.model.FinancingSettelments;
import caspco.ir.scf.model.projection.FinancingRequestsIdWithIssuerPaidStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface FinancingSettelmentsRepository extends JpaRepository<FinancingSettelments, BigDecimal> {

    Optional<FinancingSettelments> findByFinancingRequestId(BigDecimal financingRequestId);

    @Query("SELECT DISTINCT fs.financingRequestId FROM FinancingSettelments fs "
            + "WHERE fs.financingRequestId IN :ids")
    List<BigDecimal> findFinancingRequestIdsByFinancingRequestIdIn(@Param("ids") Collection<BigDecimal> ids);

    @Query("SELECT DISTINCT fs.financingRequestId AS financingRequestsId, fs.issuerPaidStatus AS issuerPaidStatus FROM FinancingSettelments fs "
            + "WHERE fs.financingRequestId IN :ids")
    List<FinancingRequestsIdWithIssuerPaidStatus> findFinancingRequestIdsAndPaidStatusByFinancingRequestIdIn(@Param("ids") Collection<BigDecimal> ids);
}
