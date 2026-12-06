package caspco.ir.scf.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "CREDIT_ACCOUNTS_STATUS")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditAccountsStatus {

    @Id
    @Column(name = "CREDIT_ACCOUNTS_STATUS_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "credit_accounts_status_seq")
    @SequenceGenerator(name = "credit_accounts_status_seq", sequenceName = "CREDIT_ACCOUNTS_STATUS_SEQ", allocationSize = 1)
    private BigDecimal creditAccountsStatusId;

    @Column(name = "CREDIT_ACCOUNTS_STATUS_NAME", length = 120)
    private String creditAccountsStatusName;

    @Column(name = "CREDIT_ACCOUNTS_STATUS_ENAME", length = 120)
    private String creditAccountsStatusEname;
}

