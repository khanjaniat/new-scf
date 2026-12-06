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
public class DigitalSignatureCheckUserResponse {

    private Boolean success;

    private String errors;

    private CheckUserData data;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class CheckUserData {

        private Customer customer;

        private String token;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Customer {

        @JsonProperty("mobileno")
        private String mobileNo;

        @JsonProperty("nationalcode")
        private String nationalCode;

        @JsonProperty("birthdate")
        private String birthDate;

        @JsonProperty("postalcode")
        private String postalCode;

        @JsonProperty("nationalcodeserial")
        private String nationalCodeSerial;

        @JsonProperty("postalcodeaddress")
        private String postalCodeAddress;

        private String name;

        private String family;

        @JsonProperty("customerid")
        private Integer customerId;

        @JsonProperty("csrissue")
        private Integer csrIssue;

        private String cn;

        @JsonProperty("validfrom")
        private String validFrom;

        @JsonProperty("validto")
        private String validTo;

        private String pcn;

        @JsonProperty("profilename")
        private String profileName;

        @JsonProperty("pkeyid")
        private Integer pkeyId;

        @JsonProperty("pcertid")
        private Integer pcertId;

        @JsonProperty("ptrackingcode")
        private String ptrackingCode;
    }
}
