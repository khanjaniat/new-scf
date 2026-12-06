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
public class NotIssuedBaratCodesResponse {

    @JsonProperty("dateTime")
    private String dateTime;

    @JsonProperty("retCode")
    private String retCode;

    @JsonProperty("retDesc")
    private String retDesc;

    @JsonProperty("httpStatus")
    private String httpStatus;

    @JsonProperty("sepamTrackId")
    private String sepamTrackId;

    @JsonProperty("retrieveBaratResponseDtos")
    private List<RetrieveBaratResponseDto> retrieveBaratResponseDtos;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RetrieveBaratResponseDto {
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

        @JsonProperty("codeGenerationDateTime")
        private String codeGenerationDateTime;

        @JsonProperty("baratDueDate")
        private String baratDueDate;

        @JsonProperty("baratStatus")
        private String baratStatus;
    }
}

