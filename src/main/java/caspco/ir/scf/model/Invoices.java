package caspco.ir.scf.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "INVOICES")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Invoices {

    @Id
    @Column(name = "INVOICES_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "invoices_seq")
    @SequenceGenerator(name = "invoices_seq", sequenceName = "INVOICES_SEQ", allocationSize = 1)
    private BigDecimal invoicesId;

    @Column(name = "FINANCING_REQUESTS_ID", insertable = false, updatable = false)
    private BigDecimal financingRequestsId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "FINANCING_REQUESTS_ID", referencedColumnName = "FINANCING_REQUESTS_ID")
    private FinancingRequests financingRequests;

    @Column(name = "TAX_ID", length = 22)
    private String taxId;

    @Column(name = "INVOICE_DATE")
    private LocalDate invoiceDate;

    @Column(name = "INVOICE_AMOUNT", precision = 20, scale = 2)
    private BigDecimal invoiceAmount;

    @Column(name = "INVOICES_TAX_INQUIRY_COUNT", precision = 5, scale = 0)
    private BigDecimal invoicesTaxInquiryCount;


    @Column(name = "INVOICE_NO", length = 20)
    private String invoiceNo;

    @Column(name = "MODIFY_DATE")
    private LocalDateTime modifyDate;

    @Column(name = "CREATE_DATE")
    private LocalDateTime createDate;

    @Lob
    @Column(name = "INVOICE_DOC")
    private byte[] invoiceDoc;

    @Column(name = "INVOICE_DOC_NAME", length = 220)
    private String invoiceDocName;

    @Column(name = "INVOICES_TAX_STATUS", precision = 1, scale = 0)
    private BigDecimal invoicesTaxStatus;

    @Column(name = "INVOICES_TAX_STATUS_DESCRIPTION", length = 520)
    private String invoicesTaxStatusName;

    @Column(name = "INVOICE_PDATE", length = 20)
    private String invoicePdate;

    @PrePersist
    protected void onCreate() {
        if (createDate == null) {
            createDate = LocalDateTime.now();
        }
        if (modifyDate == null) {
            modifyDate = LocalDateTime.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        modifyDate = LocalDateTime.now();
    }
}

