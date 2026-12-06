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
public class CancelBaratCodeResponse {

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

    @JsonProperty("cancelBaratNumberResponseDto")
    private CancelBaratNumberResponseDto cancelBaratNumberResponseDto;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CancelBaratNumberResponseDto {
        @JsonProperty("baratNumber")
        private String baratNumber;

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

        @JsonProperty("baratDueDate")
        private String baratDueDate;

        @JsonProperty("baratStatus")
        private String baratStatus;

        @JsonProperty("codeGenerationDateTime")
        private String codeGenerationDateTime;

        @JsonProperty("codeCanceledDateTime")
        private String codeCanceledDateTime;

        @JsonProperty("codeCancelReferenceId")
        private String codeCancelReferenceId;
    }
}

