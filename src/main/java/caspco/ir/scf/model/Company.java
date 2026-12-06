package caspco.ir.scf.model;

import caspco.ir.scf.dto.CompanyType;
import caspco.ir.scf.dto.ProviderUserDTO;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "COMPANY")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Company {

    @Id
    @Column(name = "COMPANY_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "company_seq")
    @SequenceGenerator(name = "company_seq", sequenceName = "COMPANY_SEQ", allocationSize = 1)
    private BigDecimal companyId;

    @Column(name = "NAME", length = 255)
    private String name;

    @Column(name = "CUSTOME_NAME", length = 255)
    private String customeName;

    @Column(name = "ENNAME", length = 255)
    private String enName;

    @Column(name = "NATIONAL_ID", length = 14)
    private String nationalId;


    @Column(name = "CREATE_DATE")
    private LocalDateTime createDate;

    @Column(name = "MODIFY_DATE")
    private LocalDateTime modifyDate;

    @Column(name = "COMPANY_TYPE")
    @Convert(converter = CompanyTypeConverter.class)
    private CompanyType companyType;

    @Column(name = "REGISTER_ID", length = 10)
    private String registerId;

    @Column(name = "STATUS", length = 1)
    private int status;

    @Column(name = "PHONE", length = 11)
    private String phone;

    @Column(name = "EMAIL", length = 120)
    private String email;

    @Column(name = "ADDRESS", length = 500)
    private String address;

    @Column(name = "BIRTH_CITY_CODE", length = 4)
    private BigDecimal birthCityCode;


    @Column(name = "BIRTH_DATE", length = 8)
    private String birthdate;

    @Column(name = "REGISTRATION_DATE", length = 8)
    private String registrationDate;

    @Column(name = "REGISTRATION_CITY_CODE", length = 4)
    private BigDecimal registrationCityCode;


    @Column(name = "POSTALCODE", length = 10)
    private String postalCode;

    @Column(name = "GENDER_TYPE", length = 1)
    private String genderType;

    @OneToMany(mappedBy = "company", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @ToString.Exclude
    private List<User> users;


    @Column(name = "IS_PROVIDER", length = 1)
    private int isProvider;

    @Column(name = "WEB_SITE", length = 250)
    private String website;


    @Column(name = "FAX", length = 11)
    private String fax;

    @Column(name = "AREA_ACTIVITY", length = 250)
    private String areaAtivity;





//    @OneToMany(mappedBy = "company", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
//    private List<CompanyBusiness> companyBusinesses;

    @OneToMany(mappedBy = "company", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @ToString.Exclude
    private List<CompanyDocuments> companyDocuments;

    @OneToMany(mappedBy = "company", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @ToString.Exclude
    private List<CompanySignature> companySignatures;

    @OneToMany(mappedBy = "company", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @ToString.Exclude
    private List<CompanyAccounts> companyAccounts;

    @OneToMany(mappedBy = "company", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @ToString.Exclude
    private List<ScfPrograms> scfPrograms;


    @Column(name = "BUSSINESS_ISCOMPLETE", precision = 1, scale = 0)
    private BigDecimal bussinessIsComplete;

    @Column(name = "SIGNATURE_ISCOMPLETE", precision = 1, scale = 0)
    private BigDecimal signatureIsComplete;

    @Column(name = "BANK_ISCOMPLETE", precision = 1, scale = 0)
    private BigDecimal bankIsComplete;

    @Column(name = "IS_BANK_CUSTOMER", precision = 1, scale = 0)
    private BigDecimal isBankCustomer;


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


    public List<ProviderUserDTO> toProviderBranchResponseDTO() {

        List<ProviderUserDTO> providerUserDTO = new ArrayList<>();

        for (User users : this.getUsers()) {
            //remove admin and system from edit user
            if (users.getRoleId().compareTo(BigDecimal.ZERO) == 0 || users.getRoleId().compareTo(BigDecimal.ONE) == 0) {
                continue;
            }
            ProviderUserDTO build = ProviderUserDTO.builder()
                    .userId(users.getUserId())
                    .nationalCode(users.getNationalCode())
                    .roleId(users.getRoleId())
                    .lastLoginDate(users.getLastLoginDate())
                    .name(users.getName())
                    .isActive(users.getIsActive())
                    .isLock(users.getIsLocked())
                    .family(users.getFamily())
                    .companyId(users.getCompanyId())
                    .companyName(users.getCompany().getName())
                    .companyEnName(users.getCompany().getEnName())
                    .companyNationalId(users.getCompany().getNationalId())
                    .companyType(users.getCompany().getCompanyType())
                    .companyTypeId(users.getCompany().getCompanyType().getDbValue())

                    .build();

            providerUserDTO.add(build);

        }

        return providerUserDTO;

    }
}

