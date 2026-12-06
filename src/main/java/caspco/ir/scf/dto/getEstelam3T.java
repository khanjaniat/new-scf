package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class getEstelam3T {

    @JsonProperty("info")
    private getEstelam3TInfo info;



    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class getEstelam3TInfo {
        @JsonProperty("birthDate")
        private String birthDate;

        @JsonProperty("nin")
        private String nin;


    }

}
