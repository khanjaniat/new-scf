package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@AllArgsConstructor
@NoArgsConstructor
public class ServiceIDMatching {

    @JsonProperty("serviceNumber")
    private String servicenumber;

    @JsonProperty("serviceType")
    private int servicetype;

    @JsonProperty("identificationType")
    private int identificationtype;

    @JsonProperty("identificationNo")
    private String identificationNo;
}

