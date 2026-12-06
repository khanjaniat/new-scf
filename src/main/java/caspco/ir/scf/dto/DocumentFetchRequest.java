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
public class DocumentFetchRequest {

    @JsonProperty("docType")
    private String docType;

    @JsonProperty("nationalNumber")
    private String nationalNumber;

    @JsonProperty("number")
    private String number;

    @JsonProperty("draftId")
    private String draftId;

    @JsonProperty("endorsementSerialnumber")
    private String endorsementSerialnumber;


}

