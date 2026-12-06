package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;


@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class SendOtpResponse {

    @JsonProperty("serviceStatus")
    private int serviceStatus;

    @JsonProperty("serviceStatusDescription")
    private String serviceStatusDescription;


    @JsonProperty("challengeKey")
    private String challengeKey;
}
