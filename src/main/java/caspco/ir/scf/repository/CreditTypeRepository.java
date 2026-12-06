package caspco.ir.scf.repository;

import caspco.ir.scf.model.CreditType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface CreditTypeRepository extends JpaRepository<CreditType, BigDecimal> {

    List<CreditType> findByStatusOrderByCreditTypeId(BigDecimal status);

    List<CreditType> findByBuyerAllowAndStatus(BigDecimal buyerAllow, BigDecimal status);
    

    List<CreditType> findBySellerAllowAndStatusAndCreditTypeParentId(BigDecimal sellerAllow, BigDecimal status, BigDecimal parentId);
}

