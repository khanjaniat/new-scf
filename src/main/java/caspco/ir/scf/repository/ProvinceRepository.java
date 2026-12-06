package caspco.ir.scf.repository;

import caspco.ir.scf.model.Province;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface ProvinceRepository extends JpaRepository<Province, BigDecimal> {
    
    @Query("SELECT p FROM Province p WHERE p.isEnable = 1 ORDER BY p.provinceName")
    List<Province> findAllEnabled();
    
    List<Province> findByIsEnable(BigDecimal isEnable);
}

