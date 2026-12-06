package caspco.ir.scf.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.sql.Blob;
import java.time.LocalDateTime;

@Entity
@Table(name = "COMPANY_BUSSINESS")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompanyBusiness {

    @Id
    @Column(name = "COMPANY_BUSSINESS_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "company_business_seq")
    @SequenceGenerator(name = "company_business_seq", sequenceName = "COMPANY_BUSSINESS_SEQ", allocationSize = 1)
    private BigDecimal companyBusinessId;

    @Column(name = "COMPANY_ID", insertable = false, updatable = false)
    private BigDecimal companyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "COMPANY_ID", referencedColumnName = "COMPANY_ID")
    private Company company;

    @Column(name = "BUSSINESS_NAME", length = 400)
    private String businessName;

    @Column(name = "IS_ENABLE", precision = 1, scale = 0)
    private BigDecimal isEnable;

    @Column(name = "CREATE_DATE")
    private LocalDateTime createDate;

    @Column(name = "MODIFY_DATE")
    private LocalDateTime modifyDate;

    @Column(name = "AREA_ACTIVITY", length = 400)
    private String areaActivity;

    @Column(name = "PHONE", length = 11)
    private String phone;

    @Column(name = "EMAIL", length = 120)
    private String email;

    @Column(name = "ADDRESS", length = 250)
    private String address;

    @Column(name = "POSTAL_CODE", length = 10)
    private String postalCode;

    @Column(name = "MOBILE", length = 11)
    private String mobile;

    @Column(name = "WEBSITE", length = 150)
    private String website;

    @Column(name = "FAX", length = 11)
    private String fax;

    @Lob
    @Column(name = "BUSINESS_LICENSE")
    private Blob businessLicense;

    @PrePersist
    protected void onCreate() {
        if (createDate == null) {
            createDate = LocalDateTime.now();
        }
        if (isEnable == null) {
            isEnable = BigDecimal.ONE;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        modifyDate = LocalDateTime.now();
    }
}

