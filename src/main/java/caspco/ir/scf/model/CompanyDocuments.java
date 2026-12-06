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
@Table(name = "COMPANY_DOCUMENTS")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompanyDocuments {

    @Id
    @Column(name = "COMPANY_DOCUMENTS_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "company_documents_seq")
    @SequenceGenerator(name = "company_documents_seq", sequenceName = "COMPANY_DOCUMENTS_SEQ", allocationSize = 1)
    private BigDecimal companyBusinessId;

    @Column(name = "COMPANY_ID", insertable = false, updatable = false)
    private BigDecimal companyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "COMPANY_ID", referencedColumnName = "COMPANY_ID")
    private Company company;

    @Column(name = "COMPANY_DOCUMENTS_TYPE", precision = 1, scale = 0)
    private BigDecimal companyDocumentsType;

    @Lob
    @Column(name = "DOCUMENTS")
    private Blob documents;


    @Column(name = "STATUS", precision = 1, scale = 0)
    private BigDecimal status;

    @Column(name = "CREATE_DATE")
    private LocalDateTime createDate;

    @Column(name = "MODIFY_DATE")
    private LocalDateTime modifyDate;


    @PrePersist
    protected void onCreate() {
        if (createDate == null) {
            createDate = LocalDateTime.now();
        }
        if (status == null) {
            status = BigDecimal.ONE;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        modifyDate = LocalDateTime.now();
    }
}

