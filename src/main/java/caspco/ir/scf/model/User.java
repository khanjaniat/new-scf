package caspco.ir.scf.model;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "USERS", uniqueConstraints = {
        @UniqueConstraint(name = "UK_USERS_USERNAME_COMPANY", columnNames = {"USERNAME", "COMPANY_ID"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @Column(name = "USER_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "user_seq")
    @SequenceGenerator(name = "user_seq", sequenceName = "USER_SEQ", allocationSize = 1)
    private BigDecimal userId;

    @Column(name = "USERNAME", length = 100, nullable = false)
    private String username;

    @Column(name = "PASSWORD_HASH", length = 255)
    private String passwordHash;

    @Column(name = "PASSWORD_ALGO", length = 50)
    private String passwordAlgo;

    @Column(name = "IS_ACTIVE", precision = 1, scale = 0)
    private BigDecimal isActive;

    @Column(name = "IS_LOCKED", precision = 1, scale = 0)
    private BigDecimal isLocked;

    @Column(name = "LAST_LOGIN_DATE")
    private LocalDateTime lastLoginDate;

    @Column(name = "FAILED_ATTEMPTS")
    private BigDecimal failedAttempts;

    @Column(name = "CREAT_DATE")
    private LocalDateTime creatDate;

    @Column(name = "COMPANY_ID", insertable = false, updatable = false)
    private BigDecimal companyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "COMPANY_ID", referencedColumnName = "COMPANY_ID")
    @ToString.Exclude
    @JsonIgnore
    private Company company;

    @Column(name = "ROLE_ID")
    private BigDecimal roleId;




    @Column(name = "MOBILE", length = 20)
    private String mobile;


    @Column(name = "IS_SIGNATURE", precision = 1, scale = 0)
    private BigDecimal isSignature;

    @Column(name = "NATIONAL_CODE", length = 10)
    private String nationalCode;

    @Column(name = "MODIFY_DATE")
    private LocalDateTime modifyDate;

    @Column(name = "NAME", length = 150)
    private String name;

    @Column(name = "FAMILY", length = 150)
    private String family;

    @Column(name = "BIRTH_DATE", length = 8)
    private String birthDate;

    @Column(name = "SHENASNAMESERI", length = 3)
    private String shenasnameSeri;

    @Column(name = "SHENASNAMENO", length = 20)
    private String shenasnameNo;


    @Column(name = "FATHER_NAME", length = 120)
    private String fatherName;



    @Column(name = "SHENASNAMESERIAL", length = 6)
    private String shenasnameSerial;

    @Column(name = "GENDER", precision = 1, scale = 0)
    private BigDecimal gender;

    @Column(name = "ISCOMPLETE", precision = 1, scale = 0)
    private BigDecimal isComplete;

    @Column(name = "ACTIVEMENU", precision = 1, scale = 0)
    private BigDecimal activeMenu;

    @Column(name = "FORCE_CHANGE_PASSWORD", precision = 1, scale = 0)
    private BigDecimal forceChangePassword;

    @Column(name = "BRANCH_ID")
    private BigDecimal branchId;


    @PrePersist
    protected void onCreate() {
        if (creatDate == null) {
            creatDate = LocalDateTime.now();
        }
        if (isActive == null) {
            isActive = BigDecimal.ONE;
        }
        if (isLocked == null) {
            isLocked = BigDecimal.ZERO;
        }
        if (failedAttempts == null) {
            failedAttempts = BigDecimal.ZERO;
        }
    }
}

