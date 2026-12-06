package caspco.ir.scf.model.gam;


import caspco.ir.scf.dto.gam.product.type.GamCreditStatus;
import caspco.ir.scf.dto.gam.symbol.type.SymbolType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "GAM_CREDIT", uniqueConstraints = {
        @UniqueConstraint(name = "GAM_CREDIT_UQ_TYPE", columnNames = {"TYPE"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ECredit {

    @Id
    @Column(name = "CREDIT_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "credit_seq")
    @SequenceGenerator(name = "credit_seq", sequenceName = "GAM_CREDIT_SEQ", allocationSize = 1)
    private Integer creditId;

    @Column(name = "CREDIT_LIMIT")
    private BigDecimal creditLimit;

    @Column(name = "AVAILABLE_CREDIT")
    private BigDecimal availableCredit;

    @Enumerated(EnumType.STRING)
    @Column(name = "TYPE", length = 20, nullable = false)
    private SymbolType symbolType;

    @Column(name = "STATUS")
    private Integer status;

    @Column(name = "USER_CODE")
    private String userCode;

    @Column(name = "CREATE_DATE", length = 11)
    private LocalDateTime createDate;

    @Column(name = "MODIFY_DATE", length = 11)
    private LocalDateTime modifyDate;

    @Column(name = "VERSION", length = 19)
    @Version
    @Setter(AccessLevel.NONE)
    @Builder.Default
    private Long version = null;

    @PrePersist
    protected void onCreate() {
        if (createDate == null) {
            createDate = LocalDateTime.now();
        }
        if(status == null) {
            status = GamCreditStatus.ACTIVE.getValue();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        modifyDate = LocalDateTime.now();
    }
}