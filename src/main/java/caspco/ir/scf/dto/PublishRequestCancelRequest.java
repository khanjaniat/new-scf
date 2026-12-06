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
public class PublishRequestCancelRequest {

    @JsonProperty("requestId")
    private String requestId;

    @JsonProperty("nationalNumber")
    private String nationalNumber;
}

