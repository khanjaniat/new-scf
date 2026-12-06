package caspco.ir.scf.dto;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class PdfVerifyAndValidateCertificateResponse {

    private String error;
    private int statusCode;
    private List<VerificationResult> result;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class VerificationResult {
        private byte[] certificate;
        private int status;
        private int revision;
        private boolean result;

    }
}
