package caspco.ir.scf.controller;

import caspco.ir.scf.config.MonitoringProperties;
import caspco.ir.scf.config.MonitoringSecurityConfig;
import caspco.ir.scf.dto.monitor.MonitorSummaryDTO;
import caspco.ir.scf.dto.monitor.MonitorTrafficDTO;
import caspco.ir.scf.dto.monitor.MonitorWindowDTO;
import caspco.ir.scf.monitor.HttpCallMetricsCollector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.OffsetDateTime;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class MonitoringControllerTest {

    @Mock
    private HttpCallMetricsCollector metricsCollector;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new MonitoringController(metricsCollector))
                .build();
    }

    @Test
    void getSummary_returnsSummaryPayload() throws Exception {
        when(metricsCollector.buildMonitorSummary()).thenReturn(sampleSummary());

        mockMvc.perform(get("/api/monitoring/summary").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.errorCode").value(0))
                .andExpect(jsonPath("$.data.generatedAt").exists())
                .andExpect(jsonPath("$.data.last1Minute.inbound.total").value(0))
                .andExpect(jsonPath("$.data.last1Minute.outbound.total").value(0))
                .andExpect(jsonPath("$.data.last10Minutes.inbound.total").value(0))
                .andExpect(jsonPath("$.data.last10Minutes.outbound.total").value(0));
    }

    private static MonitorSummaryDTO sampleSummary() {
        MonitorTrafficDTO emptyTraffic = MonitorTrafficDTO.builder()
                .total(0)
                .successCount(0)
                .failedCount(0)
                .byHttpStatus(Map.of())
                .avgDurationMs(0L)
                .maxDurationMs(0L)
                .topErrors(java.util.List.of())
                .build();

        MonitorWindowDTO emptyWindow = MonitorWindowDTO.builder()
                .inbound(emptyTraffic)
                .outbound(emptyTraffic)
                .build();

        return MonitorSummaryDTO.builder()
                .generatedAt(OffsetDateTime.now())
                .last1Minute(emptyWindow)
                .last10Minutes(emptyWindow)
                .build();
    }
}
