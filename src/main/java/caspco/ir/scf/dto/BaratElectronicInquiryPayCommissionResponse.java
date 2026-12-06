package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BaratElectronicInquiryPayCommissionResponse {

    @JsonProperty("requestTrackingDTOList")
    private List<RequestTrackingDTO> requestTrackingDTOList;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RequestTrackingDTO {

        @JsonProperty("channel")
        private String channel;

        @JsonProperty("messageName")
        private String messageName;

        @JsonProperty("businessRefNo")
        private String businessRefNo;

        @JsonProperty("clientTrackingCode")
        private String clientTrackingCode;

        @JsonProperty("serverTrackingCode")
        private String serverTrackingCode;

        @JsonProperty("checkUniqueTrackingCode")
        private Boolean checkUniqueTrackingCode;

        @JsonProperty("businessDate")
        private String businessDate;
    }
}
