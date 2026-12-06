package caspco.ir.scf.repository;

import caspco.ir.scf.model.WorkflowHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface WorkflowHistoryRepository extends JpaRepository<WorkflowHistory, BigDecimal> {
    @Query("SELECT wh FROM WorkflowHistory wh WHERE wh.financingRequestsId = :financingRequestsId ORDER BY wh.actionDate DESC")
    List<WorkflowHistory> findByFinancingRequestsIdOrderByActionDateDesc(@Param("financingRequestsId") BigDecimal financingRequestsId);

    @Query("SELECT wh FROM WorkflowHistory wh WHERE wh.financingRequestsId = :financingRequestsId ORDER BY wh.actionDate ASC")
    List<WorkflowHistory> findByFinancingRequestsIdOrderByActionDateAsc(@Param("financingRequestsId") BigDecimal financingRequestsId);
}

