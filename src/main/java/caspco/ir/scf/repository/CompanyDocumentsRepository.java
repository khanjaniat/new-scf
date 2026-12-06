package caspco.ir.scf.repository;

import caspco.ir.scf.model.CompanyDocuments;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface CompanyDocumentsRepository extends JpaRepository<CompanyDocuments, BigDecimal> {
    List<CompanyDocuments> findByCompanyId(BigDecimal companyId);

    Optional<CompanyDocuments> findByCompanyIdAndCompanyDocumentsType(
            BigDecimal companyId, BigDecimal companyDocumentsType);
}
