package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class SsoLoginResponse {
    private int useid;
    private String eccoCode;
    private String branchCode;
    private String name;
    private String family;
    private String username;
    private String userRole;
}

