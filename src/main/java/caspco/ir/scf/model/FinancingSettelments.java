package caspco.ir.scf.model;

import caspco.ir.scf.model.type.IssuerPaidStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "FINANCING_SETTELMENTS")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancingSettelments {

    @Id
    @Column(name = "FINANCING_SETTELMENTS_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "financing_settelments_seq")
    @SequenceGenerator(name = "financing_settelments_seq", sequenceName = "FINANCING_SETTELMENTS_SEQ", allocationSize = 1)
    private BigDecimal financingSettelmentsId;

    @Column(name = "FINANCING_REQUEST_ID", nullable = false)
    private BigDecimal financingRequestId;

    @Column(name = "CREATE_DATE", nullable = false)
    private LocalDateTime createDate;

    @Column(name = "CBI_DATE", nullable = false)
    private LocalDateTime cbiDate;

    @Column(name = "FINALIZE_DATE", nullable = false)
    private LocalDateTime finalizeDate;

    @Column(name = "REQUESTID", length = 40)
    private String requestId;

    @Lob
    @Column(name = "UNSIGNDOC")
    private byte[] unsignDoc;

    @Lob
    @Column(name = "SIGNDOC")
    private byte[] signDoc;

    @Column(name = "SETTLE_DATETIME", length = 20)
    private String settleDatetime;

    @Column(name = "BARAT_STATUS", length = 20)
    private String baratStatus;

    @Column(name = "CODE_GENERATION_DATETIME", length = 20)
    private String codeGenerationDatetime;

    @Column(name = "AMOUNT")
    private BigDecimal amount;

    @Column(name = "ISSUER_PAID_STATUS_ID")
    private IssuerPaidStatus issuerPaidStatus;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createDate == null) {
            createDate = now;
        }
        if (cbiDate == null) {
            cbiDate = now;
        }
        if (finalizeDate == null) {
            finalizeDate = now;
        }
    }
}
