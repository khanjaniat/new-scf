package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParsedInvoiceFileDTO {

    private List<FinancialRequestWithoutFilesDTO.InvoiceItem> invoices;
    private BigDecimal invoiceTotalAmount;
}
