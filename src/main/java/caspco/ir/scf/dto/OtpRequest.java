package caspco.ir.scf.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class OtpRequest {
    @NotBlank(message = "Mobile is required")
    private String mobile;

    @NotBlank(message = "National code is required")
    private String nationalCode;
}

