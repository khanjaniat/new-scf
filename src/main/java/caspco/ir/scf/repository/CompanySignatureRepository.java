package caspco.ir.scf.repository;

import caspco.ir.scf.model.CompanySignature;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

@Repository
public interface CompanySignatureRepository extends JpaRepository<CompanySignature, BigDecimal> {
    List<CompanySignature> findByCompanyId(BigDecimal companyId);
    

    List<CompanySignature> findAllByCompanyId(BigDecimal companyId);
    
    List<CompanySignature> findByCompanyIdAndConditionId(BigDecimal companyId, BigDecimal conditionId);
    
    CompanySignature findByCompanyIdAndConditionIdAndNationalCode(
            BigDecimal companyId, 
            BigDecimal conditionId, 
            String nationalCode
    );

    List<CompanySignature> findByCompanyIdAndNationalCode(
            BigDecimal companyId,
            String nationalCode
    );

    @Query("SELECT DISTINCT cs.nationalCode FROM CompanySignature cs "
            + "WHERE cs.companyId = :companyId AND cs.nationalCode IS NOT NULL "
            + "ORDER BY cs.nationalCode")
    List<String> findDistinctNationalCodesByCompanyId(@Param("companyId") BigDecimal companyId);

    @Query("SELECT DISTINCT cs.cif FROM CompanySignature cs "
            + "WHERE cs.companyId = :companyId AND cs.conditionId IN :conditionIds AND cs.cif IS NOT NULL")
    List<BigDecimal> findDistinctCifByCompanyIdAndConditionIdIn(
            @Param("companyId") BigDecimal companyId,
            @Param("conditionIds") Collection<BigDecimal> conditionIds);

    @Query("SELECT DISTINCT cs.conditionId FROM CompanySignature cs "
            + "WHERE cs.companyId = :companyId AND cs.cif IN :cifs AND cs.conditionId IS NOT NULL")
    List<BigDecimal> findDistinctConditionIdByCompanyIdAndCifIn(
            @Param("companyId") BigDecimal companyId,
            @Param("cifs") Collection<BigDecimal> cifs);
}

