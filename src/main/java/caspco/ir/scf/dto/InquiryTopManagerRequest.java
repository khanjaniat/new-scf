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
public class InquiryTopManagerRequest {

    @JsonProperty("UserName")
    private String userName;

    @JsonProperty("PassWord")
    private String passWord;

    @JsonProperty("TheCCompany")
    private TheCCompany theCCompany;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class TheCCompany {

        @JsonProperty("NationalCode")
        private String nationalCode;
    }
}
