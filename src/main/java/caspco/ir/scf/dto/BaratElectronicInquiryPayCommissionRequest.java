package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BaratElectronicInquiryPayCommissionRequest {

    @JsonProperty("clientTrackingCode")
    private String clientTrackingCode;
}
