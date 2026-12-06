package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScfParamResponseDTO {

    private Long id;
    private String name;
    private String value;
    private Integer isEnable;
    private String description;
}
