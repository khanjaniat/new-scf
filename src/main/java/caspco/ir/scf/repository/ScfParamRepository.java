package caspco.ir.scf.repository;

import caspco.ir.scf.model.ScfParam;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ScfParamRepository extends JpaRepository<ScfParam, Long> {
    List<ScfParam> findByIsEnable(Integer isEnable);

    Optional<ScfParam> findByName(String name);

    List<ScfParam> findByNameIn(Collection<String> names);

    @Query("SELECT p FROM ScfParam p WHERE p.name NOT IN (SELECT w.stepCode FROM WorkflowStep w)")
    List<ScfParam> findAllExcludingWorkflowStepCodes();
}
