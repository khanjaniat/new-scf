package caspco.ir.scf.dto.monitor;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MonitorTrafficDTO {
    private Integer total;
    private Integer successCount;
    private Integer failedCount;
    private Map<String, Integer> byHttpStatus;
    private Long avgDurationMs;
    private Long maxDurationMs;
    private List<MonitorErrorItemDTO> topErrors;
    private Map<String, MonitorServiceStatsDTO> byService;
}
