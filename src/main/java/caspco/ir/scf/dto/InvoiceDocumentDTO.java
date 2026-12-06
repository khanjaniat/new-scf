package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceDocumentDTO {
    private String invoiceDocName;
    private String invoiceDocBase64;
    private String contentType;
}

