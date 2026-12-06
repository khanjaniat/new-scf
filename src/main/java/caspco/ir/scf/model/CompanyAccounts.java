package caspco.ir.scf.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "COMPANY_ACCOUNTS")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompanyAccounts {

    @Id
    @Column(name = "BANK_ACCOUNTS_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "company_accounts_seq")
    @SequenceGenerator(name = "company_accounts_seq", sequenceName = "BANK_ACCOUNTS_SEQ", allocationSize = 1)
    private BigDecimal bankAccountsId;

    @Column(name = "COMPANY_ID", insertable = false, updatable = false)
    private BigDecimal companyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "COMPANY_ID", referencedColumnName = "COMPANY_ID")
    private Company company;

    @Column(name = "NAME", length = 255)
    private String name;

    @Column(name = "IBAN", length = 50)
    private String iban;

    @Column(name = "ACCOUNT_NUMBER", length = 50)
    private String accountNumber;

    @Column(name = "IS_PRIMARY", precision = 1, scale = 0)
    private BigDecimal isPrimary;

    @Column(name = "STATUS", precision = 1, scale = 0)
    private BigDecimal status;



    @Column(name = "CIF", length = 20)
    private BigDecimal cif;

    @Column(name = "SHAHABCODE", length = 20)
    private String shahabCode;

}

