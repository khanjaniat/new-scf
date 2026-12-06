package caspco.ir.scf.controller;

import caspco.ir.scf.config.MonitoringProperties;
import caspco.ir.scf.config.MonitoringSecurityConfig;
import caspco.ir.scf.dto.monitor.MonitorSummaryDTO;
import caspco.ir.scf.dto.monitor.MonitorTrafficDTO;
import caspco.ir.scf.dto.monitor.MonitorWindowDTO;
import caspco.ir.scf.monitor.HttpCallMetricsCollector;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@SpringBootTest(classes = {
        MonitoringController.class,
        MonitoringSecurityConfig.class,
        MonitoringControllerSecurityTest.TestBeans.class
})
@EnableConfigurationProperties(MonitoringProperties.class)
@TestPropertySource(properties = {
        "monitoring.auth.username=monitor",
        "monitoring.auth.password=secret"
})
class MonitoringControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private HttpCallMetricsCollector metricsCollector;

    @Test
    void getSummary_withoutAuth_returns401() throws Exception {
        mockMvc.perform(get("/api/monitoring/summary"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getSummary_withBearerJwtOnly_returns401() throws Exception {
        mockMvc.perform(get("/api/monitoring/summary")
                        .header("Authorization", "Bearer fake-jwt-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getSummary_withWrongPassword_returns401() throws Exception {
        mockMvc.perform(get("/api/monitoring/summary")
                        .header("Authorization", basicAuth("monitor", "wrong-password")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getSummary_withValidBasicAuth_isAuthenticated() throws Exception {
        when(metricsCollector.buildMonitorSummary()).thenReturn(emptySummary());

        mockMvc.perform(get("/api/monitoring/summary")
                        .header("Authorization", basicAuth("monitor", "secret")))
                .andExpect(result -> {
                    int status = result.getResponse().getStatus();
                    assertThat(status).isNotEqualTo(401);
                    assertThat(status).isNotEqualTo(403);
                });
    }

    private static MonitorSummaryDTO emptySummary() {
        MonitorTrafficDTO emptyTraffic = MonitorTrafficDTO.builder()
                .total(0)
                .successCount(0)
                .failedCount(0)
                .byHttpStatus(Map.of())
                .avgDurationMs(0L)
                .maxDurationMs(0L)
                .topErrors(List.of())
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

    private static String basicAuth(String username, String password) {
        String credentials = username + ":" + password;
        String encoded = Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
        return "Basic " + encoded;
    }

    @Configuration
    static class TestBeans {
        @Bean
        PasswordEncoder passwordEncoder() {
            return new BCryptPasswordEncoder();
        }
    }
}
