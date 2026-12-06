package caspco.ir.scf.repository;

import caspco.ir.scf.model.ScfPrograms;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface ScfProgramsRepository extends JpaRepository<ScfPrograms, BigDecimal> {
    

    Optional<ScfPrograms> findByCompanyId(BigDecimal companyId);
    

    List<ScfPrograms> findByCompanyIdAndStatus(BigDecimal companyId, BigDecimal status);
}

