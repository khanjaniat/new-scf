package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class SettleBaratResponse {

    @JsonProperty("dateTime")
    private String dateTime;

    @JsonProperty("retCode")
    private String retCode;

    @JsonProperty("retDesc")
    private String retDesc;

    @JsonProperty("httpStatus")
    private String httpStatus;

    @JsonProperty("sepamBaratNumber")
    private String sepamBaratNumber;

    @JsonProperty("sepamTrackId")
    private String sepamTrackId;

    @JsonProperty("settleBaratResponseDto")
    private SettleBaratResponseDto settleBaratResponseDto;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SettleBaratResponseDto {
        @JsonProperty("sepamBaratNumber")
        private String sepamBaratNumber;

        @JsonProperty("issuerNationalIdNumber")
        private String issuerNationalIdNumber;

        @JsonProperty("issuerCustomerType")
        private String issuerCustomerType;

        @JsonProperty("issuerNameAndFamily")
        private String issuerNameAndFamily;

        @JsonProperty("beneficiaryNationalIdNumber")
        private String beneficiaryNationalIdNumber;

        @JsonProperty("beneficiaryCustomerType")
        private String beneficiaryCustomerType;

        @JsonProperty("beneficiaryNameAndFamily")
        private String beneficiaryNameAndFamily;

        @JsonProperty("amount")
        private Long amount;

        @JsonProperty("baratStatus")
        private String baratStatus;

        @JsonProperty("baratDueDate")
        private String baratDueDate;

        @JsonProperty("settleDateTime")
        private String settleDateTime;

        @JsonProperty("settleReferenceId")
        private String settleReferenceId;

        @JsonProperty("codeGenerationDateTime")
        private String codeGenerationDateTime;
    }
}
