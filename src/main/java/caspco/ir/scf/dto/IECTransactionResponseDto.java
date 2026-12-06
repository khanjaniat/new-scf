package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class IECTransactionResponseDto {

    private String rawResponseText;

    @JsonProperty("status")
    private String status;


    private String statusMessage;

    @JsonProperty("transaction_id")
    private String transactionId;

}
