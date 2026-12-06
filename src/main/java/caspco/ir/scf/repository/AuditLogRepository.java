package caspco.ir.scf.repository;

import caspco.ir.scf.model.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, BigDecimal> {
    
    List<AuditLog> findByUserId(BigDecimal userId);
    
    List<AuditLog> findByUsername(String username);
    
    List<AuditLog> findByActionType(String actionType);
    
    List<AuditLog> findByStatus(String status);
    
    @Query("SELECT a FROM AuditLog a WHERE a.createDate >= :startDate AND a.createDate <= :endDate ORDER BY a.createDate DESC")
    List<AuditLog> findByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);
    
    @Query("SELECT a FROM AuditLog a WHERE a.userId = :userId AND a.createDate >= :startDate AND a.createDate <= :endDate ORDER BY a.createDate DESC")
    List<AuditLog> findByUserIdAndDateRange(@Param("userId") BigDecimal userId, 
                                            @Param("startDate") LocalDateTime startDate, 
                                            @Param("endDate") LocalDateTime endDate);
}

