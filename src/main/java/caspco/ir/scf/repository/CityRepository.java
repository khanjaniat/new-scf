package caspco.ir.scf.repository;

import caspco.ir.scf.model.City;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface CityRepository extends JpaRepository<City, BigDecimal> {
    
    @Query("SELECT c FROM City c WHERE c.isEnable = 1 ORDER BY c.cityName")
    List<City> findByEnabled();
    

}

