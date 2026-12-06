package caspco.ir.scf.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "AUDIT_LOG")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {

    @Id
    @Column(name = "AUDIT_LOG_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "audit_log_seq")
    @SequenceGenerator(name = "audit_log_seq", sequenceName = "AUDIT_LOGS_SEQ", allocationSize = 1)
    private BigDecimal auditLogId;

    @Column(name = "USER_ID")
    private BigDecimal userId;

    @Column(name = "USERNAME", length = 100)
    private String username;

    @Column(name = "ACTION_TYPE", length = 50, nullable = false)
    private String actionType;

    @Column(name = "IP_ADDRESS", length = 45)
    private String ipAddress;

    @Column(name = "USER_AGENT", length = 500)
    private String userAgent;

    @Column(name = "REQUEST_METHOD", length = 10)
    private String requestMethod;

    @Column(name = "REQUEST_URL", length = 500)
    private String requestUrl;

    @Column(name = "STATUS", length = 20, nullable = false)
    private String status; // SUCCESS, FAILED

    @Column(name = "ERROR_MESSAGE", length = 1000)
    private String errorMessage;

    @Column(name = "REQUEST_ID", length = 100)
    private String requestId;

    @Lob
    @Column(name = "REQUEST_BODY", columnDefinition = "CLOB")
    private String requestBody;

    @Column(name = "CREATE_DATE", nullable = false)
    private LocalDateTime createDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "USER_ID", insertable = false, updatable = false)
    private User user;

    @PrePersist
    protected void onCreate() {
        if (createDate == null) {
            createDate = LocalDateTime.now();
        }
    }
}

