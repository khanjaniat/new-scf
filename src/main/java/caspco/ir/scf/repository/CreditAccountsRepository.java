package caspco.ir.scf.repository;

import caspco.ir.scf.model.CreditAccounts;
import caspco.ir.scf.dto.CreditAccountsStatusCreditTypeCountDTO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CreditAccountsRepository extends JpaRepository<CreditAccounts, BigDecimal> {

    @Query(""" 
            SELECT new caspco.ir.scf.dto.CreditAccountsStatusCreditTypeCountDTO(
            ca.status, st.creditAccountsStatusName, ca.creditType, ct.name, COUNT(ca.creditAccountsId),
            SUM(ca.totalLimit),SUM(ca.utilizedAmount), SUM(ca.availableAmount))
            FROM CreditAccounts ca 
            LEFT JOIN CreditAccountsStatus st ON st.creditAccountsStatusId = ca.status
            LEFT JOIN ca.creditTypeEntity ct 
            WHERE (:branchId IS NULL OR ca.branchId = :branchId)
            GROUP BY ca.status, st.creditAccountsStatusName, ca.creditType, ct.name
            ORDER BY ca.status, ca.creditType""")
    List<CreditAccountsStatusCreditTypeCountDTO> countAllGroupedByStatusAndCreditType(@Param("branchId") BigDecimal branchId);


    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"scfProgram", "scfProgram.company", "creditTypeEntity", "creditAccountsStatus"})
    List<CreditAccounts> findByCompanyIdOrderByCreateDateDesc(BigDecimal companyId);

    @org.springframework.data.jpa.repository.EntityGraph(attributePaths = {"scfProgram", "scfProgram.company", "creditTypeEntity", "creditAccountsStatus"})
    List<CreditAccounts> findByCompanyIdAndBranchIdOrderByCreateDateDesc(BigDecimal companyId, BigDecimal branchId);

    List<CreditAccounts> findByScfProgramId(BigDecimal scfProgramId);


    List<CreditAccounts> findByCompanyId(BigDecimal companyId);

    @Query("SELECT DISTINCT ca FROM CreditAccounts ca "
            + "LEFT JOIN FETCH ca.scfProgram sp "
            + "LEFT JOIN FETCH sp.company "
            + "WHERE ca.companyId = :companyId and ca.creditType= :creditTypeId")
    List<CreditAccounts> findByCompanyIdWithScfProgram(@Param("companyId") BigDecimal companyId, @Param("creditTypeId") BigDecimal creditTypeId);

    List<CreditAccounts> findByCompanyIdAndCreditType(BigDecimal companyId, BigDecimal creditType);


    CreditAccounts findByCompanyIdAndCreditTypeAndScfProgramId(BigDecimal companyId, BigDecimal creditType, BigDecimal scf);

    @Query("SELECT COALESCE(SUM(ca.totalLimit), 0) FROM CreditAccounts ca WHERE ca.scfProgramId = :scfProgramId")
    BigDecimal sumTotalLimitByScfProgramId(@Param("scfProgramId") BigDecimal scfProgramId);


    @Query("SELECT COALESCE(SUM(ca.utilizedAmount), 0) FROM CreditAccounts ca WHERE ca.scfProgramId = :scfProgramId")
    BigDecimal sumUtilizedAmountByScfProgramId(@Param("scfProgramId") BigDecimal scfProgramId);


    @Query(value = "SELECT COALESCE(SUM(" +
           "CASE " +
           "  WHEN REGEXP_LIKE(available_amount, '^[0-9]+(\\.[0-9]+)?$') THEN TO_NUMBER(available_amount) " +
           "  ELSE 0 " +
           "END), 0) " +
           "FROM CREDIT_ACCOUNTS WHERE SCF_PROGRAM_ID = :scfProgramId AND available_amount IS NOT NULL",
           nativeQuery = true)
    BigDecimal sumAvailableAmountByScfProgramId(@Param("scfProgramId") BigDecimal scfProgramId);


    long countByScfProgramId(BigDecimal scfProgramId);


    @Query(value = "SELECT TO_CHAR(create_date, 'YYYY/MM/DD', 'NLS_CALENDAR=Persian') " +
           "FROM CREDIT_ACCOUNTS WHERE CREDIT_ACCOUNTS_ID = :creditAccountsId", 
           nativeQuery = true)
    String getShamsiCreateDateById(@Param("creditAccountsId") BigDecimal creditAccountsId);


    @Query(value = "SELECT CREDIT_TYPE, COALESCE(SUM(TOTAL_LIMIT), 0) as TOTAL_LIMIT " +
            "FROM CREDIT_ACCOUNTS " +
            "WHERE SCF_PROGRAM_ID = :scfProgramId " +
            "GROUP BY CREDIT_TYPE " +
            "ORDER BY CREDIT_TYPE",
            nativeQuery = true)
    List<Object[]> sumTotalLimitByScfProgramIdGroupByCreditType(@Param("scfProgramId") BigDecimal scfProgramId);


    @Query(value = "SELECT CREDIT_TYPE, COALESCE(SUM(UTILIZED_AMOUNT), 0) as UTILIZED_AMOUNT " +
            "FROM CREDIT_ACCOUNTS " +
            "WHERE SCF_PROGRAM_ID = :scfProgramId " +
            "GROUP BY CREDIT_TYPE " +
            "ORDER BY CREDIT_TYPE",
            nativeQuery = true)
    List<Object[]> sumUtilizedAmountByScfProgramIdGroupByCreditType(@Param("scfProgramId") BigDecimal scfProgramId);


    @Query(value = "SELECT CREDIT_TYPE, COALESCE(SUM(" +
            "CASE " +
            "  WHEN REGEXP_LIKE(available_amount, '^[0-9]+(\\.[0-9]+)?$') THEN TO_NUMBER(available_amount) " +
            "  ELSE 0 " +
            "END), 0) as AVAILABLE_AMOUNT " +
            "FROM CREDIT_ACCOUNTS " +
            "WHERE SCF_PROGRAM_ID = :scfProgramId AND available_amount IS NOT NULL " +
            "GROUP BY CREDIT_TYPE " +
            "ORDER BY CREDIT_TYPE",
            nativeQuery = true)
    List<Object[]> sumAvailableAmountByScfProgramIdGroupByCreditType(@Param("scfProgramId") BigDecimal scfProgramId);


    @Query(value = "SELECT CREDIT_TYPE, " +
            "COALESCE(SUM(TOTAL_LIMIT), 0) as TOTAL_LIMIT, " +
            "COALESCE(SUM(UTILIZED_AMOUNT), 0) as UTILIZED_AMOUNT, " +
            "COALESCE(SUM(" +
            "  CASE " +
            "    WHEN REGEXP_LIKE(available_amount, '^[0-9]+(\\.[0-9]+)?$') THEN TO_NUMBER(available_amount) " +
            "    ELSE 0 " +
            "  END), 0) as AVAILABLE_AMOUNT " +
            "FROM CREDIT_ACCOUNTS " +
            "WHERE SCF_PROGRAM_ID = :scfProgramId " +
            "GROUP BY CREDIT_TYPE " +
            "ORDER BY CREDIT_TYPE",
            nativeQuery = true)
    List<Object[]> sumAllAmountsByScfProgramIdGroupByCreditType(@Param("scfProgramId") BigDecimal scfProgramId);



    @Query("SELECT COALESCE(SUM(ca.totalLimit), 0) FROM CreditAccounts ca WHERE ca.scfProgramId = :scfProgramId and ca.creditType = :creditType")
    BigDecimal sumTotalLimitByScfProgramIdAndCreditType(@Param("scfProgramId") BigDecimal scfProgramId, @Param("creditType") BigDecimal creditType);


    @Query("SELECT COALESCE(SUM(ca.utilizedAmount), 0) FROM CreditAccounts ca WHERE ca.scfProgramId = :scfProgramId and ca.creditType = :creditType")
    BigDecimal sumUtilizedAmountByScfProgramId(@Param("scfProgramId") BigDecimal scfProgramId, @Param("creditType") BigDecimal creditType);


    @Query(value = "SELECT COALESCE(SUM(" +
            "CASE " +
            "  WHEN REGEXP_LIKE(available_amount, '^[0-9]+(\\.[0-9]+)?$') THEN TO_NUMBER(available_amount) " +
            "  ELSE 0 " +
            "END), 0) " +
            "FROM CREDIT_ACCOUNTS WHERE SCF_PROGRAM_ID = :scfProgramId AND available_amount IS NOT NULL and ca.creditType = :creditType",
            nativeQuery = true)
    BigDecimal sumAvailableAmountByScfProgramId(@Param("scfProgramId") BigDecimal scfProgramId, @Param("creditType") BigDecimal creditType);



    @Query("SELECT ca FROM CreditAccounts ca "
            + "LEFT JOIN FETCH ca.scfProgram sp "
            + "LEFT JOIN FETCH sp.company "
            + "WHERE ca.companyId = :companyId and ca.creditType= :creditType ")
    Optional<CreditAccounts> findByCompanyIdWithScfProgramInBarat(@Param("companyId") BigDecimal companyId, @Param("creditType") BigDecimal creditType);



    @Query(value = "SELECT * FROM CREDIT_ACCOUNTS " +
            "WHERE COMPANY_ID = :companyId AND CREDIT_TYPE = :creditType ", nativeQuery = true)
    Optional<CreditAccounts> findByCompanyIdAndCreditTypeData(
            @Param("companyId") BigDecimal companyId,
            @Param("creditType") BigDecimal creditType);


    @Modifying(flushAutomatically = true)
    @Query("UPDATE CreditAccounts c SET c.utilizedAmount = :utilizedAmount, c.availableAmount = :availableAmount, "
            + "c.modifyDate = :modifyDate WHERE c.creditAccountsId = :creditAccountsId")
    int updateUtilizedAndAvailableById(
            @Param("creditAccountsId") BigDecimal creditAccountsId,
            @Param("utilizedAmount") BigDecimal utilizedAmount,
            @Param("availableAmount") BigDecimal availableAmount,
            @Param("modifyDate") LocalDateTime modifyDate);
}

