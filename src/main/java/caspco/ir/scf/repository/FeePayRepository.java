package caspco.ir.scf.repository;

import caspco.ir.scf.model.FeePay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;

@Repository
public interface FeePayRepository extends JpaRepository<FeePay, BigDecimal> {

    /** Oracle: next sequence value without inserting a row. */
    @Query(value = "SELECT FEE_PAY_SEQ.NEXTVAL FROM DUAL", nativeQuery = true)
    BigDecimal selectNextFeePayId();

    FeePay findByFinancingRequestsIdAndStatus(BigDecimal financingReqid, BigDecimal Status);
}
