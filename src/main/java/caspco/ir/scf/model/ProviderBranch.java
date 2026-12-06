package caspco.ir.scf.model;

import caspco.ir.scf.dto.ProviderBranchResponseDTO;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "PROVIDER_BRANCH")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProviderBranch {

    @Id
    @Column(name = "PROVIDER_BRANCH_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "provider_branch_seq")
    @SequenceGenerator(name = "provider_branch_seq", sequenceName = "PROVIDER_BRANCH_SEQ", allocationSize = 1)
    private BigDecimal providerBranchId;

    @Column(name = "BRANCH_Code", length = 6)
    private String branchCode;

    @Column(name = "BRANCH_NAME", length = 250)
    private String branchName;

    @Column(name = "BRANCH_SWIFT_CODE", length = 20)
    private String branchSwiftCode;

    @Column(name = "CREATE_DATE")
    private LocalDateTime createDate;

    @Column(name = "MODIFY_DATE")
    private LocalDateTime modifyDate;

    @Column(name = "ADDRESS", length = 1024)
    private String address;

    @Column(name = "POSTAL_CODE", length = 10)
    private String postalCode;

    @Column(name = "STATUS")
    private BigDecimal status;

    @Column(name = "COMPANY_ID", insertable = false, updatable = false)
    private BigDecimal companyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "COMPANY_ID", referencedColumnName = "COMPANY_ID")
    private Company company;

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

    public ProviderBranchResponseDTO toProviderBranchResponseDTO() {
        return ProviderBranchResponseDTO.builder()
                .providerBranchId(this.providerBranchId != null ? this.providerBranchId.intValue() : 0)
                .branchCode(this.branchCode)
                .branchName(this.branchName)
                .branchSwiftCode(this.branchSwiftCode)
                .address(this.address)
                .postalCode(this.postalCode)
                .build();
    }
}

