package caspco.ir.scf.dto.system;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettlementInquiryRequest {

    @NotBlank(message = "requestId is required")
    private String requestId;

    @NotBlank(message = "baratCode is required")
    private String baratCode;

    @NotBlank(message = "issuerNationalId is required")
    private String issuerNationalId;

    @NotBlank(message = "branchCode is required")
    @Pattern(regexp = "^\\d{4}$", message = "branchCode must be exactly 4 digits")
    private String branchCode;

    @NotBlank(message = "channel is required")
    @Pattern(regexp = "^LOTUS$", message = "channel must be LOTUS")
    private String channel;

    @NotBlank(message = "purpose is required")
    @Pattern(regexp = "^SETTLEMENT$", message = "purpose must be SETTLEMENT")
    private String purpose;
}
