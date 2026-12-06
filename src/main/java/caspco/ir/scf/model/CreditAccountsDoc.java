package caspco.ir.scf.model;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.DynamicUpdate;

import java.math.BigDecimal;
import java.sql.Blob;
import java.time.LocalDateTime;
import java.util.Date;

@Entity
@Table(name = "CREDIT_ACCOUNTS_DOC")
@DynamicUpdate
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreditAccountsDoc {
    @Id
    @Column(name = "CREDIT_ACCOUNTS_DOC_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "credit_account_doc_seq")
    @SequenceGenerator(name = "credit_account_doc_seq", sequenceName = "CREDIT_ACCOUNTS_DOC_SEQ", allocationSize = 1)
    private BigDecimal creditAccountsDocId;

    @Column(name = "CREDIT_ACCOUNTS_ID")
    private BigDecimal creditAccountsId;



    @Column(name = "CREATE_DATE")
    private LocalDateTime createDate;


    @Column(name = "APPROVAL_DATE")
    private Date creditApprovalDate;

    @Column(name = "APPROVAL_NO", length = 20)
    private String creditApprovalNo;





    @Lob
    @Column(name = "CREDIT_ACCOUNTS_DOC", precision = 1, scale = 0)
    private Blob creditApprovalDoc;



    @PrePersist
    protected void onCreate() {
        if (createDate == null) {
            createDate = LocalDateTime.now();
        }
    }

}
