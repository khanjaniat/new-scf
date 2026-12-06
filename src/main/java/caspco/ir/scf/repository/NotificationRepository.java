package caspco.ir.scf.repository;

import caspco.ir.scf.model.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, BigDecimal> {


    @Query("SELECT n FROM Notification n WHERE n.companyId = :companyId " +
            "AND (n.userId IS NULL OR n.userId = :userId) " +
            "AND n.isEnable = :enabled AND n.type = 1 " +
            "AND (n.expireTime IS NULL OR n.expireTime > :now)")
    List<Notification> findActiveNotificationsForUser(
            @Param("companyId") BigDecimal companyId,
            @Param("userId") BigDecimal userId,
            @Param("enabled") BigDecimal enabled,
            @Param("now") LocalDateTime now);


    @Query("SELECT n FROM Notification n WHERE n.isEnable = 1 AND n.isSend = 0  AND n.type = 2 " +
            "AND  n.expireTime > :now")
    List<Notification> findActiveNotificationsForSend(
            @Param("now") LocalDateTime now);

    long countByCompanyIdAndTypeAndExpireTimeBetween(
            BigDecimal companyId,
            BigDecimal type,
            LocalDateTime expireTimeFrom,
            LocalDateTime expireTimeTo);


    @Query(value = """
    SELECT COUNT(*)
    FROM NOTIFICATION n
    WHERE n.MOBILE = :mobile
      AND TRUNC(n.CREATE_DATE) = TRUNC(SYSDATE)
    """, nativeQuery = true)
    long countTodayNotificationsByMobile(@Param("mobile") String mobile);
}
