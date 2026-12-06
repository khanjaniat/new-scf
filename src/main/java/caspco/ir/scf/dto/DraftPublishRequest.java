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
public class DraftPublishRequest {

    @JsonProperty("paymentId")
    private String paymentId;

    @JsonProperty("requestId")
    private String requestId;

    @JsonProperty("issuerSanaCheck")
    private Boolean issuerSanaCheck;

    @JsonProperty("issuerCellphone")
    private String issuerCellphone;

    @JsonProperty("issuerFullName")
    private String issuerFullName;

    @JsonProperty("issuerAccountNumber")
    private String issuerAccountNumber;

    @JsonProperty("issuerAddress")
    private String issuerAddress;

    @JsonProperty("issuerPostalCode")
    private String issuerPostalCode;

    @JsonProperty("issuerDescription")
    private String issuerDescription;

    @JsonProperty("recipientType")
    private String recipientType;

    @JsonProperty("recipientNN")
    private String recipientNN;

    @JsonProperty("recipientFullName")
    private String recipientFullName;

    @JsonProperty("recipientSanaCheck")
    private String recipientSanaCheck;

    @JsonProperty("ownerCellphone")
    private String ownerCellphone;

    @JsonProperty("ownerFullName")
    private String ownerFullName;

    @JsonProperty("dueDate")
    private String dueDate;

    @JsonProperty("transferable")
    private Boolean transferable;
}

