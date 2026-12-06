package caspco.ir.scf.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "CREDIT_REQUEST_STATUS")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditRequestStatus {

    @Id
    @Column(name = "CREDIT_ACCOUNTS_STATUS_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "credit_request_status_seq")
    @SequenceGenerator(name = "credit_request_status_seq", sequenceName = "CREDIT_REQUEST_STATUS_SEQ", allocationSize = 1)
    private BigDecimal creditAccountsStatusId;

    @Column(name = "CREDIT_ACCOUNTS_STATUS_NAME", length = 120)
    private String creditAccountsStatusName;

    @Column(name = "CREDIT_ACCOUNTS_STATUS_ENAME", length = 120)
    private String creditAccountsStatusEname;

    @Column(name = "NEXT_STATUS_IS_SUCCESS", precision = 1, scale = 0)
    private BigDecimal nextStatusIsSuccess;

    @Column(name = "NEXT_STATUS_IS_FAIL", precision = 1, scale = 0)
    private BigDecimal nextStatusIsFail;

    @Column(name = "CREDIT_ACCOUNTS_STATUS_BNAME", length = 120)
    private String creditAccountsStatusBname;
}

