package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CaptchaResponseDTO {
    private String captchaId;
    private String imageBase64; // Base64 encoded PNG image with data URI prefix
}

