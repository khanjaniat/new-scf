package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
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
public class GetBaratCodeResponse {

    @JsonProperty("DateTime")
    @JsonAlias("dateTime")
    private String dateTime;

    @JsonProperty("RetCode")
    @JsonAlias("retCode")
    private String retCode;

    @JsonProperty("RetDesc")
    @JsonAlias("retDesc")
    private String retDesc;

    @JsonProperty("HttpStatus")
    @JsonAlias("httpStatus")
    private String httpStatus;

    @JsonProperty("SepamBaratNumber")
    @JsonAlias("sepamBaratNumber")
    private String sepamBaratNumber;

    @JsonProperty("SepamTrackId")
    @JsonAlias("sepamTrackId")
    private String sepamTrackId;

    @JsonProperty("CodeGenerateBaratResponseDto")
    @JsonAlias("codeGenerateBaratResponseDto")
    private CodeGenerateBaratResponseDto codeGenerateBaratResponseDto;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CodeGenerateBaratResponseDto {
        @JsonProperty("SepamBaratNumber")
        @JsonAlias("sepamBaratNumber")
        private String sepamBaratNumber;

        @JsonProperty("IssuerNationalIdNumber")
        @JsonAlias("issuerNationalIdNumber")
        private String issuerNationalIdNumber;

        @JsonProperty("IssuerCustomerType")
        @JsonAlias("issuerCustomerType")
        private String issuerCustomerType;

        @JsonProperty("IssuerNameAndFamily")
        @JsonAlias("issuerNameAndFamily")
        private String issuerNameAndFamily;

        @JsonProperty("BeneficiaryNationalIdNumber")
        @JsonAlias("beneficiaryNationalIdNumber")
        private String beneficiaryNationalIdNumber;

        @JsonProperty("BeneficiaryCustomerType")
        @JsonAlias("beneficiaryCustomerType")
        private String beneficiaryCustomerType;

        @JsonProperty("BeneficiaryNameAndFamily")
        @JsonAlias("beneficiaryNameAndFamily")
        private String beneficiaryNameAndFamily;

        @JsonProperty("Amount")
        @JsonAlias("amount")
        private Long amount;

        @JsonProperty("BaratDueDate")
        @JsonAlias("baratDueDate")
        private String baratDueDate;

        @JsonProperty("BaratStatus")
        @JsonAlias("baratStatus")
        private String baratStatus;

        @JsonProperty("CodeGenerationDateTime")
        @JsonAlias("codeGenerationDateTime")
        private String codeGenerationDateTime;

        @JsonProperty("CodeGenerationReferenceId")
        @JsonAlias("codeGenerationReferenceId")
        private String codeGenerationReferenceId;
    }
}
