package caspco.ir.scf.repository;

import caspco.ir.scf.model.Settelments;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;

@Repository
public interface SettelmentsRepository extends JpaRepository<Settelments, BigDecimal> {
}
