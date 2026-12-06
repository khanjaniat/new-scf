package caspco.ir.scf.dto.monitor;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MonitorErrorItemDTO {
    private String target;
    private Integer httpStatus;
    private String errorMessage;
    private Integer errorCode;
    private Integer count;
}
