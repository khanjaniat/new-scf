package caspco.ir.scf.dto.monitor;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MonitorSummaryDTO {
    private OffsetDateTime generatedAt;
    private MonitorWindowDTO last1Minute;
    private MonitorWindowDTO last10Minutes;
}
