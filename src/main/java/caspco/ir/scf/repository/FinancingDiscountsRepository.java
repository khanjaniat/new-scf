package caspco.ir.scf.repository;

import caspco.ir.scf.model.FinancingDiscounts;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface FinancingDiscountsRepository extends JpaRepository<FinancingDiscounts, BigDecimal> {

    List<FinancingDiscounts> findByFinancingRequestIdOrderByDiscountDateDesc(BigDecimal financingRequestId);
}
