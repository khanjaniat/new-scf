package caspco.ir.scf.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "SETTELMENTS")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Settelments {

    @Id
    @Column(name = "SETTELMENTS_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "settelments_seq")
    @SequenceGenerator(name = "settelments_seq", sequenceName = "SETTELMENTS_SEQ", allocationSize = 1)
    private BigDecimal settelmentsId;

    @Column(name = "FINANCING_REQUESTS_ID", nullable = false)
    private BigDecimal financingRequestsId;

    @Column(name = "BENEFICIARY_COMPANY_ID", nullable = false)
    private BigDecimal beneficiaryCompanyId;

    @Column(name = "BENEFICIARY_IBAN", length = 26, nullable = false)
    private String beneficiaryIban;

    @Column(name = "FEE_AMOUNT", nullable = false)
    private BigDecimal feeAmount;

    @Column(name = "AMOUNT", nullable = false)
    private BigDecimal amount;

    @Column(name = "NET_AMOUNT", nullable = false)
    private BigDecimal netAmount;

    @Column(name = "CORE_REFERENCE_NO", length = 120, nullable = false)
    private String coreReferenceNo;

    @Column(name = "CREATE_DATE", nullable = false)
    private LocalDateTime createDate;

    @Column(name = "STATUS", nullable = false)
    private BigDecimal status;

    @Column(name = "CORE_DATE", nullable = false)
    private String coreDate;

    @PrePersist
    protected void onCreate() {
        if (createDate == null) {
            createDate = LocalDateTime.now();
        }
        if (status == null) {
            status = BigDecimal.ONE;
        }
    }
}
