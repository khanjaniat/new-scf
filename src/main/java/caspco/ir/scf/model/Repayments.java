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
@Table(name = "REPAYMENTS")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Repayments {

    @Id
    @Column(name = "REPAYMENTS_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "repayments_seq")
    @SequenceGenerator(name = "repayments_seq", sequenceName = "REPAYMENTS_SEQ", allocationSize = 1)
    private BigDecimal repaymentsId;

    @Column(name = "FINANCING_REQUESTS_ID", nullable = false)
    private BigDecimal financingRequestsId;

    @Column(name = "PAYER_COMPANY_ID", nullable = false)
    private BigDecimal payerCompanyId;

    @Column(name = "TOTAL_DUE_AMOUNT", nullable = false)
    private BigDecimal totalDueAmount;

    @Column(name = "PRINCIPAL_AMOUNT", nullable = false)
    private BigDecimal principalAmount;

    @Column(name = "INTEREST_AMOUNT", nullable = false)
    private BigDecimal interestAmount;

    @Column(name = "PENALTY_AMOUNT", nullable = false)
    private BigDecimal penaltyAmount;

    @Column(name = "PAID_AMOUNT", nullable = false)
    private BigDecimal paidAmount;

    @Column(name = "REMAINING_AMOUNT", nullable = false)
    private BigDecimal remainingAmount;

    @Column(name = "DUE_DATE", nullable = false)
    private String dueDate;

    @Column(name = "PAID_DATE", nullable = false, length = 10)
    private String paidDate;

    @Column(name = "CORE_REFERENCE_NO", length = 120, nullable = false)
    private String coreReferenceNo;

    @Column(name = "STATUS", nullable = false)
    private BigDecimal status;

    @Column(name = "CREATE_DATE", nullable = false)
    private LocalDateTime createDate;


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
