package caspco.ir.scf.repository;

import caspco.ir.scf.model.WorkflowTransition;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface WorkflowTransitionRepository extends JpaRepository<WorkflowTransition, BigDecimal> {
    @Query("SELECT wt FROM WorkflowTransition wt WHERE wt.fromStepId = :fromStepId AND wt.isActive = 1 ORDER BY wt.workflowTransitionId ASC")
    List<WorkflowTransition> findActiveTransitionsFromStep(@Param("fromStepId") BigDecimal fromStepId);

    
    @Query("SELECT wt FROM WorkflowTransition wt WHERE wt.fromStepId = :fromStepId AND wt.toStepId = :toStepId AND wt.isActive = 1")
    Optional<WorkflowTransition> findActiveTransition(@Param("fromStepId") BigDecimal fromStepId, @Param("toStepId") BigDecimal toStepId);
}

