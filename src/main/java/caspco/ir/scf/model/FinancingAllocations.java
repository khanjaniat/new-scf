package caspco.ir.scf.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;

@Entity
@Table(name = "FINANCING_ALLOCATIONS")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancingAllocations {

    @Id
    @Column(name = "FINANCING_ALLOCATIONS_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "financing_allocations_seq")
    @SequenceGenerator(name = "financing_allocations_seq", sequenceName = "FINANCING_ALLOCATIONS_SEQ", allocationSize = 1)
    private BigDecimal financingAllocationsId;

    @Column(name = "FINANCING_REQUESTS_ID", insertable = true, updatable = false)
    private BigDecimal financingRequestsId;


    @Column(name = "BENEFICIARY_COMPANY_ID", insertable = true, updatable = false)
    private BigDecimal beneficiaryCompanyId;

    @Column(name = "ORIGINAL_AMOUNT", insertable = true, updatable = false)
    private BigDecimal originalAmount;

    @Column(name = "REMAINING_AMOUNT", insertable = true, updatable = true)
    private BigDecimal remainingAmount;

    @Column(name = "ALLOCATION_STATUS", insertable = true, updatable = true)
    private BigDecimal allocationStatus;

    @Column(name = "PARENT_ALLOCATION_ID", insertable = true, updatable = false)
    private BigDecimal parentAllocationId;

    @Column(name = "ROOT_ALLOCATION_ID", insertable = true, updatable = false)
    private BigDecimal rootAllocationId;

    @Column(name = "LEVEL_NO", insertable = true, updatable = true)
    private BigDecimal levelNo;


    @Column(name = "CREATE_DATE")
    private LocalDateTime createdDate;

    @Column(name = "MODIFY_DATE")
    private LocalDateTime modifyDate;




    @Column(name = "SETTLEMENT_AMOUNT")
    private BigDecimal settlementAmount;


    @Column(name = "SETTLEMENT_DATE")
    private Date settlementDate;


    @PrePersist
    protected void onCreate() {
        if (createdDate == null) {
            createdDate = LocalDateTime.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        if (modifyDate == null) {
        modifyDate = LocalDateTime.now();
        }
    }
}

