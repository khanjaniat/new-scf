package caspco.ir.scf.repository;

import caspco.ir.scf.model.CompanyBusiness;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface CompanyBusinessRepository extends JpaRepository<CompanyBusiness, BigDecimal> {
    List<CompanyBusiness> findByCompanyId(BigDecimal companyId);
    Optional<CompanyBusiness> findByCompanyBusinessIdAndCompanyId(BigDecimal companyBusinessId, BigDecimal companyId);
    boolean existsByCompanyId(BigDecimal companyId);
}

