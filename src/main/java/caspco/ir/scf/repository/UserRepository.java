package caspco.ir.scf.repository;

import caspco.ir.scf.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, BigDecimal> {
    Optional<User> findByUsername(String username);
//    List<User> findAllByUsername(String username);
    boolean existsByUsername(String username);
    Optional<User> findByMobile(String mobile);
    List<User> findAllByCompanyId(BigDecimal companyId);
    Optional<User> findAllByCompanyIdAndUserId(BigDecimal companyId, BigDecimal userId);


    @Query("SELECT u FROM User u WHERE u.username = :username and u.roleId in (1,2)")
    List<User> findAllByUsername(@Param("username") String username);

    @Query("SELECT u FROM User u WHERE u.mobile = :mobile AND u.nationalCode = :nationalCode and u.roleId=3")
    List<User> findAllByMobileAndNationalCode(@Param("mobile") String mobile, @Param("nationalCode") String nationalCode);

    Optional<User> findByCompanyIdAndNationalCode(BigDecimal companyId, String nationalCode);

    boolean existsByCompanyIdAndNationalCode(BigDecimal companyId, String nationalCode);

    boolean existsByMobile(String mobile);

    @Query("SELECT CASE WHEN COUNT(u) > 0 THEN true ELSE false END FROM User u WHERE u.username = :username AND u.company.companyId = :companyId")
    boolean existsByUsernameAndCompanyId(@Param("username") String username, @Param("companyId") BigDecimal companyId);

    @Query("SELECT CASE WHEN COUNT(u) > 0 THEN true ELSE false END FROM User u WHERE u.mobile = :mobile AND u.company.companyId = :companyId")
    boolean existsByMobileAndCompanyId(@Param("mobile") String mobile, @Param("companyId") BigDecimal companyId);

   //TODO add new field to user table for primary role
    Optional<User> findFirstByCompanyIdOrderByUserIdAsc(BigDecimal companyId);

}

