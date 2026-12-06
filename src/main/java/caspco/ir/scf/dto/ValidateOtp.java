package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
public class ValidateOtp {

    @JsonProperty("mobileNo")
    private String mobileNo;

    @JsonProperty("challengeKey")
    private String challengeKey;

    @JsonProperty("signedPassword")
    private String signedPassword;


}
