package caspco.ir.scf.model;

import caspco.ir.scf.dto.GetAllWithdrawalConditionCustomersResponse;
import caspco.ir.scf.dto.GetAllWithdrawalConditionCustomersResponse.CreditConditionCustomerDTO;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "COMPANY_SIGNATURE")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompanySignature {

    @Id
    @Column(name = "SIGNATURE_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "company_signature_seq")
    @SequenceGenerator(name = "company_signature_seq", sequenceName = "COMPANY_SIGNATURE_SEQ", allocationSize = 1)
    private BigDecimal companySignatureId;

    @Column(name = "COMPANY_ID", insertable = false, updatable = false)
    private BigDecimal companyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "COMPANY_ID", referencedColumnName = "COMPANY_ID")
    private Company company;

    @Column(name = "CONDITION_ID", nullable = false)
    private BigDecimal conditionId;

    @Column(name = "CIF", nullable = false)
    private BigDecimal cif;

    @Column(name = "NATIONAL_CODE", length = 11, nullable = false)
    private String nationalCode;

    @Column(name = "CLIENT_NAME", length = 250, nullable = false)
    private String clientName;

    @Column(name = "STATUS", nullable = false)
    private BigDecimal status;

    @Column(name = "PLACE")
    private BigDecimal place;

    @Column(name = "SIGN_NEED_NO", precision = 1, scale = 0, nullable = false)
    private BigDecimal signNeedNo;

    @Column(name = "STAMP", precision = 1, scale = 0)
    private BigDecimal stamp;


    @Column(name = "MOBILE", length = 11, nullable = true)
    private String mobile;

    @Column(name = "POSTALCODE", length = 10, nullable = true)
    private String postalcode;

    @Column(name = "NATIONAL_CODE_SERIAL", length = 10, nullable = true)
    private String nationalCodeSerial;

    @Column(name = "BIRTH_DATE", length = 8, nullable = true)
    private String birthDate;

    @Column(name = "NAME", length = 120, nullable = true)
    private String name;

    @Column(name = "FAMILY", length = 180, nullable = true)
    private String family;

    @Column(name = "ISCOMPLETE", length = 1, nullable = true)
    private int iscomplete;

    @Column(name = "ISSTART_SIGN", length = 1, nullable = true)
    private int isStartSign;


    @Column(name = "CREATE_DATE")
    private LocalDateTime createDate;

    @Column(name = "MODIFY_DATE")
    private LocalDateTime modifyDate;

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


    public CreditConditionCustomerDTO toCreditConditionCustomerDTO() {
        return CreditConditionCustomerDTO.builder()
                .clientId(this.cif != null ? this.cif.longValue() : null)
                .nationalCode(this.nationalCode)
                .clientTitle(this.clientName)
                .place(this.place != null ? this.place.intValue() : null)
                .signNeedNo(this.signNeedNo != null ? this.signNeedNo.intValue() : null)
                .stamp(this.stamp != null ? (this.stamp.intValue() == 1) : null)
                .isActive(this.status.intValue() == 1 ? true : false)

                .build();


    }
}

