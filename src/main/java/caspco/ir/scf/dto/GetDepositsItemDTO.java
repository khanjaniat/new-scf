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
public class GetDepositsItemDTO {

    @JsonProperty("availableBalance")
    private Long availableBalance;

    @JsonProperty("branchCode")
    private String branchCode;

    @JsonProperty("branchName")
    private String branchName;

    @JsonProperty("depositNumber")
    private String depositNumber;

    @JsonProperty("depositTitle")
    private String depositTitle;

    @JsonProperty("iban")
    private String iban;

    @JsonProperty("depositStatus")
    private String depositStatus;
}
