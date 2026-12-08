package caspco.ir.scf.repository;

import caspco.ir.scf.dto.CreditAccountsStatusCreditTypeCountDTO;
import caspco.ir.scf.dto.CreditRequestNotCompleteCreditTypeCountDTO;
import caspco.ir.scf.model.Company;
import caspco.ir.scf.model.CreditRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

@Repository
public interface CreditRequestRepository extends JpaRepository<CreditRequest, BigDecimal> {


    List<CreditRequest> findByCompanyId(BigDecimal companyId);


    List<CreditRequest> findByCompanyIdAndStatus(BigDecimal companyId, BigDecimal status);


    List<CreditRequest> findByScfProgramId(BigDecimal scfProgramId);


    @EntityGraph(attributePaths = {"scfProgram", "scfProgram.company"})
    Page<CreditRequest> findByCompanyIdAndCreditType(BigDecimal companyId, BigDecimal creditType, Pageable pageable);


    @EntityGraph(attributePaths = {"scfProgram", "scfProgram.company"})
    Page<CreditRequest> findByCompanyIdAndStatus(BigDecimal companyId, BigDecimal status, Pageable pageable);


    Page<CreditRequest> findByScfProgramId(BigDecimal scfProgramId, Pageable pageable);


    @EntityGraph(attributePaths = {"scfProgram", "scfProgram.company"})
    Page<CreditRequest> findByStatus(BigDecimal status, Pageable pageable);


    @EntityGraph(attributePaths = {"scfProgram", "scfProgram.company"})
    Page<CreditRequest> findAll(Pageable pageable);


    @EntityGraph(attributePaths = {"scfProgram", "scfProgram.company"})
    Page<CreditRequest> findByStatusIn(List<BigDecimal> statuses, Pageable pageable);


    @EntityGraph(attributePaths = {"scfProgram", "scfProgram.company"})
    Page<CreditRequest> findByCompanyIdAndStatusIn(BigDecimal companyId, List<BigDecimal> statuses, Pageable pageable);


    @EntityGraph(attributePaths = {"scfProgram", "scfProgram.company", "creditRequestStatus", "creditTypeEntity"})
    List<CreditRequest> findByCompanyIdOrderByCreateDateDesc(BigDecimal companyId);

    @EntityGraph(attributePaths = {"scfProgram", "scfProgram.company", "creditRequestStatus", "creditTypeEntity"})
    List<CreditRequest> findByCompanyIdAndBranchIdOrderByCreateDateDesc(BigDecimal companyId, BigDecimal branchId);

    /**
     * Credit requests joined with PROVIDER_BRANCH (CREDIT_REQUEST.BRANCH_ID = PROVIDER_BRANCH.PROVIDER_BRANCH_ID).
     * Every filter is optional: pass null to skip it (ADMIN passes null branchCode/branchId to see everything).
     */
    @EntityGraph(attributePaths = {"scfProgram", "scfProgram.company"})
    @Query(value = """
                SELECT cr
                FROM CreditRequest cr
                LEFT JOIN ProviderBranch pb ON pb.providerBranchId = cr.branchId
                WHERE (:status IS NULL OR cr.status = :status)
                  AND (:branchCode IS NULL OR pb.branchCode = :branchCode)
                  AND (:branchId IS NULL OR cr.branchId = :branchId)
            """,
            countQuery = """
                SELECT COUNT(cr)
                FROM CreditRequest cr
                LEFT JOIN ProviderBranch pb ON pb.providerBranchId = cr.branchId
                WHERE (:status IS NULL OR cr.status = :status)
                  AND (:branchCode IS NULL OR pb.branchCode = :branchCode)
                  AND (:branchId IS NULL OR cr.branchId = :branchId)
            """)
    Page<CreditRequest> findForBranch(
            @Param("status") BigDecimal status,
            @Param("branchCode") String branchCode,
            @Param("branchId") BigDecimal branchId,
            Pageable pageable);

    @Query(value = "SELECT CREDIT_REQUEST_SEQ.NEXTVAL FROM DUAL", nativeQuery = true)
    BigDecimal selectNextCreditRequestId();


    @Query(""" 
            SELECT new caspco.ir.scf.dto.CreditRequestNotCompleteCreditTypeCountDTO(
             ca.status,case when  ca.status =0 THEN 'رد شده' ELSE 'در حال بررسی' END  creditAccountsStatusName, ca.creditType, ct.name, COUNT(ca.creditRequestId))
            FROM CreditRequest ca 
            LEFT JOIN CreditAccountsStatus st ON st.creditAccountsStatusId = ca.status
            LEFT JOIN ca.creditTypeEntity ct 
            WHERE (:branchId IS NULL OR ca.branchId = :branchId) AND ca.status in (0,2)
            GROUP BY ca.status, st.creditAccountsStatusName, ca.creditType, ct.name
            ORDER BY ca.status, ca.creditType""")
    List<CreditRequestNotCompleteCreditTypeCountDTO> countAllGroupedByStatusAndCreditType(@Param("branchId") BigDecimal branchId);


    @Query("""
                SELECT cr
                FROM CreditRequest cr
                JOIN Company c ON c.companyId = cr.companyId
                WHERE (:status IS NULL OR cr.status = :status)
                  AND (:nationalId IS NULL OR c.nationalId = :nationalId)
                  AND (:companyName IS NULL OR LOWER(c.name) LIKE LOWER(CONCAT('%', :companyName, '%')))
                  AND (:startDate IS NULL OR cr.startDate >= :startDate)
                  AND (:endDate IS NULL OR cr.endDate <= :endDate)
                  AND (:branchId IS NULL OR cr.branchId = :branchId)
            """)
    Page<CreditRequest> searchCredit(
            @Param("status") BigDecimal status,
            @Param("nationalId") String nationalId,
            @Param("companyName") String companyName,
            @Param("startDate") Date startDate,
            @Param("endDate") Date endDate,
            @Param("branchId") BigDecimal branchId,
            Pageable pageable
    );



}


