package caspco.ir.scf.dto;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class PutPDFSignatureForMultiSignRequest {

    private String pdfData;
    private String signerCertificate;
    private int certificationLevel;
    private String dateTime;
    private String reason;
    private String location;
    private String imageDataUrl;
    private int page;
    private int lowerLeftX;
    private int lowerLeftY;
    private int upperRightX;
    private int upperRightY;
    private String signatureFieldName;
    private int hashAlgorithm;
    private String signature;
}
