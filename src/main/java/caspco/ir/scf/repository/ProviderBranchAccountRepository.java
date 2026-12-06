package caspco.ir.scf.repository;

import caspco.ir.scf.model.ProviderBranchAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;

@Repository
public interface ProviderBranchAccountRepository extends JpaRepository<ProviderBranchAccount, BigDecimal> {
}
