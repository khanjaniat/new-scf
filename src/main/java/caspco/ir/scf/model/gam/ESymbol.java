package caspco.ir.scf.model.gam;

import caspco.ir.scf.dto.gam.symbol.type.SymbolStatus;
import caspco.ir.scf.dto.gam.symbol.type.SymbolType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;


@Entity
@Table(name = "SYMBOL",
        uniqueConstraints = {
        @UniqueConstraint(name = "SYMBOL_UQ_TYPE_DATE", columnNames = {"SYMBOL_TYPE","MATURITY_DATE"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ESymbol {

    @Id
    @Column(name = "SYMBOL_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "symbol_seq")
    @SequenceGenerator(name = "symbol_seq", sequenceName = "SYMBOL_SEQ", allocationSize = 1)
    private Long symbolId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CREDIT_ID", referencedColumnName = "CREDIT_ID")
    private ECredit creditId;

    @Enumerated(EnumType.STRING)
    @Column(name = "SYMBOL_TYPE", length = 20, nullable = false)
    private SymbolType symbolType;

    @Column(name = "MATURITY_DATE", length = 8)
    private String maturityDate;

    @Column(name = "SECURITIES_COUNT",  precision = 15)
    private BigDecimal securitiesCount;

    @Column(name = "SECURITIES_USED", length = 15)
    private BigDecimal securitiesUsed;

    @Column(name = "BRANCH_CODE", length = 7)
    private String branchCode;

    @Column(name = "SYMBOL", length = 8)
    private String symbol;

    @Column(name = "PERSON_TYPE", precision = 10)
    private Integer personType;

    @Enumerated(EnumType.STRING)
    @Column(name = "STATUS", length = 20, nullable = false)
    private SymbolStatus symbolStatus;

    @Column(name = "CREATE_DATE")
    private LocalDateTime createDate;

    @Column(name = "MODIFY_DATE")
    private LocalDateTime modifyDate;

    @Column(name = "BY_USER_CODE", length = 255)
    private String byUserCode;

    @Column(name = "VERSION", length = 19)
    @Version
    @Setter(AccessLevel.NONE)
    @Builder.Default
    private Long version = null;

    @Column(name = "ERROR_CODE", precision = 10)
    private Integer errorCode;

    @Column(name = "ERROR_DESC", length = 250)
    private String errorDescription;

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
}