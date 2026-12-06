package caspco.ir.scf.repository;

import caspco.ir.scf.model.Repayments;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Optional;

@Repository
public interface RepaymentsRepository extends JpaRepository<Repayments, BigDecimal> {

    boolean existsByFinancingRequestsId(BigDecimal financingRequestsId);

    Optional<Repayments> findByFinancingRequestsId(BigDecimal financingRequestsId);
}
