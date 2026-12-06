package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AddressStringByPostCode {

    @JsonProperty("ClientBatchID")
    private int ClientBatchID;
    @JsonProperty("Force")
    private boolean Force;

    @JsonProperty("Postcodes")
    private List<PostcodeList> Postcodes;


    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class PostcodeList {

        @JsonProperty("ClientRowID")
        private int ClientRowID;

        @JsonProperty("PostCode")
        private String PostCode;
    }
}
