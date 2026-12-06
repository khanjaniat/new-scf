package caspco.ir.scf.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "PROVIDER_BRANCH_ACCOUNT")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProviderBranchAccount {

    @Id
    @Column(name = "PROVIDER_BRANCH_ID")
    private BigDecimal providerBranchId;

    @Column(name = "BRANHC_IBAN", length = 26)
    private String branchIban;

    @Column(name = "CREDIT_TYPE")
    private BigDecimal creditType;

    @Column(name = "STATUS")
    private BigDecimal status;

    @Column(name = "CREATE_DATE")
    private LocalDateTime createDate;

    @Column(name = "MODIFY_DATE")
    private LocalDateTime modifyDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "PROVIDER_BRANCH_ID", referencedColumnName = "PROVIDER_BRANCH_ID", insertable = false, updatable = false)
    private ProviderBranch providerBranch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CREDIT_TYPE", referencedColumnName = "CREDIT_TYPE_ID", insertable = false, updatable = false)
    private CreditType creditTypeEntity;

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
