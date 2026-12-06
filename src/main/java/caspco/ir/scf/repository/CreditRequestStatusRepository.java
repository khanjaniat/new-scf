package caspco.ir.scf.repository;

import caspco.ir.scf.model.CreditRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface CreditRequestStatusRepository extends JpaRepository<CreditRequestStatus, BigDecimal> {


    Optional<CreditRequestStatus> findByCreditAccountsStatusId(BigDecimal creditAccountsStatusId);


    Optional<CreditRequestStatus> findByCreditAccountsStatusName(String name);


    List<CreditRequestStatus> findByNextStatusIsSuccess(BigDecimal nextStatusIsSuccess);


    List<CreditRequestStatus> findByNextStatusIsFail(BigDecimal nextStatusIsFail);
}

