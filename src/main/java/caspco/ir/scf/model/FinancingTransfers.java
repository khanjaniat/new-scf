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
@Table(name = "FINANCING_TRANSFERS")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancingTransfers {

    @Id
    @Column(name = "FINANCING_TRANSFERS_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "financing_transfers_seq")
    @SequenceGenerator(name = "financing_transfers_seq", sequenceName = "FINANCING_TRANSFERS_SEQ", allocationSize = 1)
    private BigDecimal financingTransfersId;

    @Column(name = "FINANCING_REQUEST_ID")
    private BigDecimal financingRequestId;

    @Column(name = "FROM_ALLOCATION_ID")
    private BigDecimal fromAllocationId;

    @Column(name = "TO_SELLER_ID")
    private BigDecimal toSellerId;

    @Column(name = "TRANSFER_AMOUNT")
    private BigDecimal transferAmount;

    @Column(name = "TRANSFER_DATE")
    private LocalDateTime transferDate;
}
