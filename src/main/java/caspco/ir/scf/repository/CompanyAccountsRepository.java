package caspco.ir.scf.repository;

import caspco.ir.scf.model.CompanyAccounts;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface CompanyAccountsRepository extends JpaRepository<CompanyAccounts, BigDecimal> {
    List<CompanyAccounts> findByCompanyId(BigDecimal companyId);

    CompanyAccounts findByCompanyIdAndStatusAndIsPrimary(BigDecimal companyId, BigDecimal status, BigDecimal isPrimary);


}
