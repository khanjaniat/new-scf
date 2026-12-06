package caspco.ir.scf.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "NOTIFICATION")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {

    @Id
    @Column(name = "NOTIFICATION_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "notification_seq")
    @SequenceGenerator(name = "notification_seq", sequenceName = "NOTIFICATION_SEQ", allocationSize = 1)
    private BigDecimal notificationId;

    @Column(name = "TYPE")
    private BigDecimal type;

    @Column(name = "MESSAGE", length = 1024)
    private String message;

    @Column(name = "TITLE", length = 150)
    private String title;

    @Column(name = "MOBILE", length = 11)
    private String mobile;

    @Column(name = "IS_SEND", precision = 1, scale = 0)
    private BigDecimal isSend;

    @Column(name = "EXPIRE_TIME")
    private LocalDateTime expireTime;

    @Column(name = "CREATE_DATE")
    private LocalDateTime createDate;

    @Column(name = "IS_ENABLE", precision = 1, scale = 0)
    private BigDecimal isEnable;

    @Column(name = "COMPANY_ID", insertable = false, updatable = false)
    private BigDecimal companyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "COMPANY_ID", referencedColumnName = "COMPANY_ID")
    private Company company;

    @Column(name = "USER_ID", insertable = false, updatable = false)
    private BigDecimal userId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "USER_ID", referencedColumnName = "USER_ID")
    private User user;


}
