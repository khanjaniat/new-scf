package caspco.ir.scf.repository;

import caspco.ir.scf.dto.FinancialRequestAllocationIbanDTO;
import caspco.ir.scf.model.FinancingAllocations;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;


@Repository
public interface FinancingAllocationsRepository extends JpaRepository<FinancingAllocations, BigDecimal> {

    FinancingAllocations findByFinancingRequestsIdAndBeneficiaryCompanyId(
            BigDecimal financingRequestsId, BigDecimal companyId);

    List<FinancingAllocations> findByParentAllocationIdAndBeneficiaryCompanyId(
            BigDecimal parentAllocationId, BigDecimal companyId);

    List<FinancingAllocations> findByRootAllocationIdAndBeneficiaryCompanyId(
            BigDecimal rootAllocationId, BigDecimal companyId);

    FinancingAllocations findByFinancingRequestsId(BigDecimal financingRequestsId);
    List<FinancingAllocations> findByFinancingRequestsIdOrderByCreatedDateDesc(BigDecimal financingRequestsId);

    List<FinancingAllocations> findByParentAllocationId(BigDecimal parentAllocationId);

    List<FinancingAllocations> findByRootAllocationId(BigDecimal rootAllocationId);

    @Query("SELECT new caspco.ir.scf.dto.FinancialRequestAllocationIbanDTO(" +
            "fa.financingAllocationsId, fa.financingRequestsId, fa.beneficiaryCompanyId, " +
            "c.name, ca.iban, fa.originalAmount, fa.remainingAmount, fa.allocationStatus, fa.createdDate, fa.modifyDate) " +
            "FROM FinancingAllocations fa " +
            "LEFT JOIN Company c ON c.companyId = fa.beneficiaryCompanyId " +
            "LEFT JOIN CompanyAccounts ca ON ca.companyId = fa.beneficiaryCompanyId AND ca.status = 1 AND ca.isPrimary = 1 " +
            "WHERE fa.financingRequestsId = :financingRequestsId " +
            "AND c.isProvider = 0 " +
            "AND fa.remainingAmount IS NOT NULL AND fa.remainingAmount > 0 " +
            "ORDER BY fa.createdDate DESC")
    List<FinancialRequestAllocationIbanDTO> findAllocationIbanRowsByFinancingRequestId(
            @Param("financingRequestsId") BigDecimal financingRequestsId);

    @Query("SELECT new caspco.ir.scf.dto.FinancialRequestAllocationIbanDTO(" +
            "fa.financingAllocationsId, fa.financingRequestsId, fa.beneficiaryCompanyId, " +
            "c.name, ca.iban, fa.originalAmount, fa.remainingAmount, fa.allocationStatus, fa.createdDate, fa.modifyDate) " +
            "FROM FinancingAllocations fa " +
            "LEFT JOIN Company c ON c.companyId = fa.beneficiaryCompanyId " +
            "LEFT JOIN CompanyAccounts ca ON ca.companyId = fa.beneficiaryCompanyId AND ca.status = 1 AND ca.isPrimary = 1 " +
            "WHERE fa.financingRequestsId = :financingRequestsId " +
            "AND fa.remainingAmount IS NOT NULL AND fa.remainingAmount > 0 " +
            "ORDER BY fa.createdDate DESC")
    List<FinancialRequestAllocationIbanDTO> findAllocationIbanRowsByFinancingRequestIdAll(
            @Param("financingRequestsId") BigDecimal financingRequestsId);

    @Query("""
            SELECT fa FROM FinancingAllocations fa
            WHERE (fa.financingRequestsId = :rootId OR fa.rootAllocationId = :rootId)
              AND fa.allocationStatus = 1
              AND fa.remainingAmount IS NOT NULL
              AND fa.remainingAmount <> 0
            """)
    List<FinancingAllocations> findActiveByRootFinancingRequestId(@Param("rootId") BigDecimal rootId);

    @Query("SELECT new caspco.ir.scf.dto.FinancialRequestAllocationIbanDTO(" +
            "fa.financingAllocationsId, fa.financingRequestsId, fa.beneficiaryCompanyId, " +
            "c.name, ca.iban, fa.originalAmount, fa.remainingAmount, fa.allocationStatus, fa.createdDate, fa.modifyDate) " +
            "FROM FinancingAllocations fa " +
            "LEFT JOIN Company c ON c.companyId = fa.beneficiaryCompanyId " +
            "LEFT JOIN CompanyAccounts ca ON ca.companyId = fa.beneficiaryCompanyId AND ca.status = 1 AND ca.isPrimary = 1 " +
            "WHERE (fa.financingRequestsId = :rootId OR fa.rootAllocationId = :rootId) " +
            "AND fa.allocationStatus = 1 " +
            "AND fa.remainingAmount IS NOT NULL AND fa.remainingAmount <> 0 " +
            "ORDER BY fa.createdDate DESC")
    List<FinancialRequestAllocationIbanDTO> findActiveAllocationIbanRowsByRootFinancingRequestId(
            @Param("rootId") BigDecimal rootId);

    @Query("""
            SELECT COUNT(fa)
            FROM FinancingAllocations fa
            JOIN FinancingRequests fr ON fr.financingRequestsId = fa.financingRequestsId
            WHERE fr.creditType = 4
              AND fr.rootParentFinancingRequestsId = :parentId
            """)
    long countTransferAllocationsByParentFinancingRequestsId(@Param("parentId") BigDecimal parentId);

}
