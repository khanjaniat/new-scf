package caspco.ir.scf.model;

import caspco.ir.scf.dto.BaratBuyerAllowResponseDTO;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "CREDIT_TYPE")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditType {

    @Id
    @Column(name = "CREDIT_TYPE_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "credit_type_seq")
    @SequenceGenerator(name = "credit_type_seq", sequenceName = "CREDIT_TYPE_SEQ", allocationSize = 1)
    private BigDecimal creditTypeId;

    @Column(name = "NAME", length = 120)
    private String name;

    @Column(name = "SELLER_ALLOW", precision = 1, scale = 0)
    private BigDecimal sellerAllow;

    @Column(name = "BUYER_ALLOW", precision = 1, scale = 0)
    private BigDecimal buyerAllow;

    @Column(name = "STATUS", precision = 1, scale = 0)
    private BigDecimal status;

    @Column(name = "CREATE_DATE")
    private LocalDateTime createDate;

    @Column(name = "MODIFY_DATE")
    private LocalDateTime modifyDate;

    @Column(name = "CREATE_BY", length = 120)
    private String createBy;

    @Column(name = "MODIFY_BY", length = 120)
    private String modifyBy;

    @Column(name = "ENAME", length = 120)
    private String ename;


    @Column(name = "CREDIT_TYPE_PARENT_ID")
    private BigDecimal creditTypeParentId;


    @Column(name = "MIN_AMOUNT")
    private BigDecimal minAmount;



    @Column(name = "MAX_AMOUNT")
    private BigDecimal maxAmount;


    @Column(name = "AMOUNT_PER_ASSET")
    private BigDecimal amountPerAsset;


    @Column(name = "NEED_IBAN", precision = 1, scale = 0)
    private BigDecimal needIban;


    @PrePersist
    protected void onCreate() {
        if (createDate == null) {
            createDate = LocalDateTime.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        modifyDate = LocalDateTime.now();
    }


    public BaratBuyerAllowResponseDTO toBaratBuyerAllowResponseDTO() {
        return BaratBuyerAllowResponseDTO.builder()
                .creditTypeId(this.creditTypeId != null ? this.creditTypeId.intValue() : 0)
                .name(this.name)
                .sellerAllow(this.sellerAllow != null ? this.sellerAllow.intValue() : 0)
                .buyerAllow(this.buyerAllow != null ? this.buyerAllow.intValue() : 0)
                .ename(this.ename)
                .status(this.status != null ? this.status.intValue() : 0)
                .parentId(this.creditTypeParentId != null ? this.creditTypeParentId.intValue() : 0)
                .minAmount(this.minAmount != null ? this.minAmount : BigDecimal.ZERO)
                .maxAmount(this.maxAmount != null ? this.maxAmount : BigDecimal.ZERO)
                .build();
    }
}

