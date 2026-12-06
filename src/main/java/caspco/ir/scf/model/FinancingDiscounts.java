package caspco.ir.scf.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "FINANCING_DISCOUNTS")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancingDiscounts {

    @Id
    @Column(name = "FINANCING_DISCOUNTS_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "financing_discounts_seq")
    @SequenceGenerator(name = "financing_discounts_seq", sequenceName = "FINANCING_DISCOUNTS_SEQ", allocationSize = 1)
    private BigDecimal financingDiscountsId;

    @Column(name = "FINANCING_REQUEST_ID", nullable = false)
    private BigDecimal financingRequestId;

    @Column(name = "ALLOCATION_ID", nullable = false)
    private BigDecimal allocationId;

    @Column(name = "PROVIDER_ID", nullable = false)
    private BigDecimal providerId;

    @Column(name = "DISCOUNT_AMOUNT", nullable = false)
    private BigDecimal discountAmount;

    @Column(name = "DISCOUNT_RATE", nullable = false)
    private BigDecimal discountRate;

    @Column(name = "NET_PAID_AMOUNT", nullable = false)
    private BigDecimal netPaidAmount;

    @Column(name = "DISCOUNT_DATE", nullable = false)
    private LocalDateTime discountDate;
}
