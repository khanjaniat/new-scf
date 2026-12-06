package caspco.ir.scf.repository;

import caspco.ir.scf.model.CreditType;
import caspco.ir.scf.model.WorkflowConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface WorkflowConfigRepository extends JpaRepository<WorkflowConfig, BigDecimal> {
    List<WorkflowConfig> findByProviderBranchIdOrderByCreditTypeIdAsc(BigDecimal providerBranchId);
    Optional<WorkflowConfig> findByProviderBranchIdAndCreditTypeId(BigDecimal providerBranchId, BigDecimal creditType);

    Optional<WorkflowConfig> findByProviderBranchIdAndIsActive(BigDecimal providerBranchId, BigDecimal isActive);


    @Query("SELECT wc FROM WorkflowConfig wc WHERE wc.providerBranchId = :providerBranchId " +
           "AND wc.creditTypeId = :creditTypeId AND wc.isActive = :isActive")
    Optional<WorkflowConfig> findByProviderBranchIdAndCreditTypeIdAndIsActive(
            @Param("providerBranchId") BigDecimal providerBranchId,
            @Param("creditTypeId") BigDecimal creditTypeId,
            @Param("isActive") BigDecimal isActive);

    @Query("SELECT wc FROM WorkflowConfig wc WHERE wc.providerBranchId = :providerBranchId " +
           "AND wc.creditTypeId IS NULL AND wc.isActive = :isActive")
    Optional<WorkflowConfig> findGenericByProviderBranchIdAndIsActive(
            @Param("providerBranchId") BigDecimal providerBranchId,
            @Param("isActive") BigDecimal isActive);
}

