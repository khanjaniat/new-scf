package caspco.ir.scf.repository;

import caspco.ir.scf.dto.CompanyType;
import caspco.ir.scf.model.Company;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface CompanyRepository extends JpaRepository<Company, BigDecimal> {
    Optional<Company> findByNationalId(String nationalId);

    boolean existsByNationalId(String nationalId);

    List<Company> findAllByIsProvider(int isProvider);


    @Query("SELECT c FROM Company c WHERE " +
            "(:name IS NULL OR LOWER(c.name) LIKE LOWER(CONCAT('%', :name, '%')) OR LOWER(COALESCE(c.name, '')) LIKE LOWER(CONCAT('%', :name, '%'))) " +
            "AND (:nationalId IS NULL OR c.nationalId LIKE CONCAT('%', :nationalId, '%')) AND (:companyType IS NULL OR c.companyType = :companyType)"

    )
    Page<Company> searchByNameOrNationalId(@Param("name") String name, @Param("nationalId") String nationalId,
                                           @Param("companyType") CompanyType companyType,
                                           Pageable pageable);


    @Query("SELECT c FROM Company c WHERE " +
            "(:name IS NULL OR LOWER(c.name) LIKE LOWER(CONCAT('%', :name, '%')) OR LOWER(COALESCE(c.name, '')) LIKE LOWER(CONCAT('%', :name, '%'))) " +
            "AND (:nationalId IS NULL OR c.nationalId = :nationalId) " +
            "AND (:companyType IS NULL OR c.companyType = :companyType) ")
    Page<Company> searchByNameOrNationalIdOrcompanyType(
            @Param("name") String name,
            @Param("nationalId") String nationalId,
            @Param("companyType") CompanyType companyType,
            Pageable pageable);


}

