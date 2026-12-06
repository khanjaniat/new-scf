package caspco.ir.scf.repository;

import caspco.ir.scf.model.FinancingTransfers;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface FinancingTransfersRepository extends JpaRepository<FinancingTransfers, BigDecimal> {

    long countByFinancingRequestId(BigDecimal financingRequestId);
    List<FinancingTransfers> findByFinancingRequestIdOrderByTransferDateDesc(BigDecimal financingRequestId);
}
