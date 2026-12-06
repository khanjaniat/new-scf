package caspco.ir.scf.repository;

import caspco.ir.scf.model.WorkflowStep;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface WorkflowStepRepository extends JpaRepository<WorkflowStep, BigDecimal> {
    Optional<WorkflowStep> findByStepCode(String stepCode);


    @Query("SELECT ws FROM WorkflowStep ws WHERE ws.stepCode = :stepCode " +
           "AND (ws.creditTypeId = :creditTypeId OR ws.creditTypeId IS NULL) " +
           "AND ws.isActive = 1")
    Optional<WorkflowStep> findByStepCodeAndCreditType(@Param("stepCode") String stepCode,
                                                        @Param("creditTypeId") BigDecimal creditTypeId);

    @Query("SELECT ws FROM WorkflowStep ws WHERE ws.stepCode IN :statuses " +
            "AND (ws.creditTypeId = :creditTypeId OR ws.creditTypeId IS NULL) " +
            "AND ws.isActive = 1")
    Optional<WorkflowStep> findByStepCodeAndCreditType( @Param("statuses") List<String> statuses,
                                                        @Param("creditTypeId") BigDecimal creditTypeId);


    @Query("SELECT ws FROM WorkflowStep ws WHERE (ws.creditTypeId = :creditTypeId OR ws.creditTypeId IS NULL) " +
           "AND ws.isActive = 1 ORDER BY ws.stepOrder")
    List<WorkflowStep> findByCreditTypeId(@Param("creditTypeId") BigDecimal creditTypeId);

    List<WorkflowStep> findAllByCreditTypeIdOrderByStepOrderAsc(BigDecimal creditTypeId);

    List<WorkflowStep> findAllByCreditTypeIdAndActorTypeInOrderByStepOrderAsc(
            BigDecimal creditTypeId, List<String> actorTypes);
}

