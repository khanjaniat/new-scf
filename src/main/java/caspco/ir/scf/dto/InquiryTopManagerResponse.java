package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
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
@JsonIgnoreProperties(ignoreUnknown = true)
public class InquiryTopManagerResponse {

    @JsonProperty("result")
    private Result result;

    @JsonProperty("status")
    private Status status;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Result {

        @JsonProperty("data")
        private ResultData data;

        @JsonProperty("status")
        private Status status;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ResultData {

        @JsonProperty("Result")
        private OperationResult result;

        @JsonProperty("TheCCompany")
        private TheCCompany theCCompany;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class OperationResult {

        @JsonProperty("Successful")
        private Boolean successful;

        @JsonProperty("Message")
        private String message;

        @JsonProperty("No")
        private String no;

        @JsonProperty("Description")
        private String description;

        @JsonProperty("Code")
        private String code;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TheCCompany {

        @JsonProperty("Name")
        private String name;

        @JsonProperty("NationalCode")
        private String nationalCode;

        @JsonProperty("SignatureAuthorityDesc")
        private String signatureAuthorityDesc;

        @JsonProperty("TheCCompanyTagList")
        private List<Object> theCCompanyTagList;

        @JsonProperty("TheCCompanyPersonList")
        private List<TheCCompanyPerson> theCCompanyPersonList;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TheCCompanyPerson {

        @JsonProperty("BirthDateSH")
        private String birthDateSH;

        @JsonProperty("FatherNameFA")
        private String fatherNameFA;

        @JsonProperty("FirstNameFA")
        private String firstNameFA;

        @JsonProperty("LastNameFA")
        private String lastNameFA;

        @JsonProperty("NationalityCode")
        private String nationalityCode;

        @JsonProperty("TheCCompanyPersonPostList")
        private List<TheCCompanyPersonPost> theCCompanyPersonPostList;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TheCCompanyPersonPost {

        @JsonProperty("SignatureState")
        private Integer signatureState;

        @JsonProperty("IsTopManager")
        private Integer isTopManager;

        @JsonProperty("TheCIPostType")
        private TheCIPostType theCIPostType;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TheCIPostType {

        @JsonProperty("Code")
        private String code;

        @JsonProperty("Title")
        private String title;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Status {

        @JsonProperty("statusCode")
        private Integer statusCode;

        @JsonProperty("message")
        private String message;
    }
}
