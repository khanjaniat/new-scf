package caspco.ir.scf.repository;

import caspco.ir.scf.dto.BaratBuyerAllowResponseDTO;
import caspco.ir.scf.dto.ProviderBranchResponseDTO;
import caspco.ir.scf.model.ProviderBranch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProviderBranchRepository extends JpaRepository<ProviderBranch, BigDecimal> {
    

    List<ProviderBranch> findByCompanyId(BigDecimal companyId);
    

    List<ProviderBranch> findByCompanyIdAndStatus(BigDecimal companyId, BigDecimal status);
    

    Optional<ProviderBranch> findByBranchCode(String branchCode);
    

    Optional<List<ProviderBranch>> findByStatus(BigDecimal status);




}

