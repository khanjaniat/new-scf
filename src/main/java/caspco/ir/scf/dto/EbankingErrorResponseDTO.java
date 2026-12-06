package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class EbankingErrorResponseDTO {

    private String timestamp;

    private Integer code;

    private String message;

    private DescriptionDTO description;

    @JsonProperty("errorDetails")
    private Object errorDetails;

    @JsonProperty("exceptionDetail")
    private String exceptionDetail;

    @JsonProperty("errorCode")
    private String errorCode;


    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DescriptionDTO {
        @JsonProperty("en_US")
        private String enUs;

        @JsonProperty("fa_IR")
        private String faIr;
    }
}
