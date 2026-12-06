package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceDTO {
    private BigDecimal invoicesId;
    private BigDecimal financingRequestsId;
    private String taxId;
    private LocalDate invoiceDate;
    private BigDecimal invoiceAmount;
    private String invoiceNo;
    private boolean invoiceTaxInquiryStatus;
    private String invoiceTaxInquiryStatusName;
    private BigDecimal invoicesTaxInquiryCount;
    private String invoiceDocName; // Document name, but not the actual document
}
