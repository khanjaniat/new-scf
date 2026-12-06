package caspco.ir.scf.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.PrePersist;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "FINANCING_COMPANY_DOC")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancingCompanyDoc {

    @Id
    @Column(name = "FINANCING_COMPANY_DOC_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "financing_company_doc_seq")
    @SequenceGenerator(name = "financing_company_doc_seq", sequenceName = "FINANCING_COMPANY_DOC_SEQ", allocationSize = 1)
    private BigDecimal financingCompanyDocId;

    @Column(name = "FINANCING_REQUEST_ID", nullable = false)
    private BigDecimal financingRequestId;

    @Lob
    @Column(name = "DCC", nullable = false)
    private String dcc;

    @Column(name = "DOC_NAME", nullable = false, length = 150)
    private String docName;

    @Column(name = "DOC_TYPE", nullable = false, precision = 1, scale = 0)
    private BigDecimal docType;

    @Column(name = "CREATE_DATE", nullable = false)
    private LocalDateTime createDate;

    @PrePersist
    protected void onCreate() {
        if (createDate == null) {
            createDate = LocalDateTime.now();
        }
        if (docType == null) {
            docType = BigDecimal.ONE;
        }
    }
}
