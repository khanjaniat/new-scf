package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FinancingRequestDocSignUploadResultDTO {
    private boolean signIsCompleteOnDocument;
    private int requiredSignerCount;
    private int uploadedSignerCount;
    private int pdfEmbeddedSignatureCount;
}
