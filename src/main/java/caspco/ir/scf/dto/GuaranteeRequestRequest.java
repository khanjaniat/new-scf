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
public class GuaranteeRequestRequest {

    @JsonProperty("guaranteeType")
    private String guaranteeType;

    @JsonProperty("guaranteeNN")
    private String guaranteeNN;

    @JsonProperty("guaranteeSanaCheck")
    private Boolean guaranteeSanaCheck;

    @JsonProperty("guaranteeCellphone")
    private String guaranteeCellphone;

    @JsonProperty("guaranteeAccountNumber")
    private String guaranteeAccountNumber;

    @JsonProperty("guaranteeAddress")
    private String guaranteeAddress;

    @JsonProperty("guaranteeFullName")
    private String guaranteeFullName;

    @JsonProperty("description")
    private String description;

    @JsonProperty("issuerNN")
    private String issuerNN;

    @JsonProperty("paymentPlace")
    private String paymentPlace;

    @JsonProperty("draftId")
    private String draftId;
}

