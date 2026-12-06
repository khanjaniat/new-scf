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
public class PublishRecipientDescriptionRequest {

    @JsonProperty("requestId")
    private String requestId;

    @JsonProperty("recipientNN")
    private String recipientNN;

    @JsonProperty("recipientCellphone")
    private String recipientCellphone;

    @JsonProperty("recipientAddress")
    private String recipientAddress;

    @JsonProperty("recipientPostalCode")
    private String recipientPostalCode;

    @JsonProperty("recipientComment")
    private String recipientComment;

    @JsonProperty("recipientAccountNumber")
    private String recipientAccountNumber;

    @JsonProperty("paymentPlace")
    private String paymentPlace;
}

