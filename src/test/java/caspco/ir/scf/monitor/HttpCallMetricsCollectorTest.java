package caspco.ir.scf.monitor;

import caspco.ir.scf.dto.monitor.MonitorErrorItemDTO;
import caspco.ir.scf.dto.monitor.MonitorSummaryDTO;
import caspco.ir.scf.dto.monitor.MonitorTrafficDTO;
import caspco.ir.scf.dto.monitor.MonitorWindowDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class HttpCallMetricsCollectorTest {

    private HttpCallMetricsCollector collector;

    @BeforeEach
    void setUp() {
        collector = new HttpCallMetricsCollector();
    }

    @Test
    void buildSummary_aggregatesInboundAndOutboundForOneMinuteWindow() {
        Instant now = Instant.now();

        collector.record(event(now.minusSeconds(30), HttpCallDirection.INBOUND, "SCF", 200, 100, true, null, null));
        collector.record(event(now.minusSeconds(20), HttpCallDirection.INBOUND, "SCF", 401, 200, false, "توکن نامعتبر", 1203));
        collector.record(event(now.minusSeconds(20), HttpCallDirection.INBOUND, "SCF", 401, 150, false, "توکن نامعتبر", 1203));
        collector.record(event(now.minusSeconds(10), HttpCallDirection.OUTBOUND, "Parsian", 200, 300, true, null, null));
        collector.record(event(now.minusSeconds(5), HttpCallDirection.OUTBOUND, "Keycloak", 502, 500, false, "upstream timeout", null));

        MonitorWindowDTO summary = collector.buildSummary(HttpCallMetricsCollector.ONE_MINUTE);

        MonitorTrafficDTO inbound = summary.getInbound();
        assertThat(inbound.getTotal()).isEqualTo(3);
        assertThat(inbound.getSuccessCount()).isEqualTo(1);
        assertThat(inbound.getFailedCount()).isEqualTo(2);
        assertThat(inbound.getByHttpStatus()).containsEntry("200", 1).containsEntry("401", 2);
        assertThat(inbound.getAvgDurationMs()).isEqualTo(150L);
        assertThat(inbound.getMaxDurationMs()).isEqualTo(200L);
        assertThat(inbound.getByService()).isNull();
        assertThat(inbound.getTopErrors()).hasSize(1);
        assertThat(inbound.getTopErrors().get(0))
                .extracting(MonitorErrorItemDTO::getCount, MonitorErrorItemDTO::getErrorCode)
                .containsExactly(2, 1203);

        MonitorTrafficDTO outbound = summary.getOutbound();
        assertThat(outbound.getTotal()).isEqualTo(2);
        assertThat(outbound.getSuccessCount()).isEqualTo(1);
        assertThat(outbound.getFailedCount()).isEqualTo(1);
        assertThat(outbound.getByService()).containsKeys("Parsian", "Keycloak");
        assertThat(outbound.getByService().get("Parsian").getTotal()).isEqualTo(1);
        assertThat(outbound.getByService().get("Keycloak").getFailedCount()).isEqualTo(1);
    }

    @Test
    void buildSummary_excludesEventsOutsideWindow() {
        Instant now = Instant.now();

        collector.record(event(now.minusSeconds(90), HttpCallDirection.INBOUND, "SCF", 500, 100, false, "old", 1));
        collector.record(event(now.minusSeconds(30), HttpCallDirection.INBOUND, "SCF", 200, 100, true, null, null));

        MonitorWindowDTO oneMinute = collector.buildSummary(HttpCallMetricsCollector.ONE_MINUTE);
        assertThat(oneMinute.getInbound().getTotal()).isEqualTo(1);

        MonitorWindowDTO tenMinutes = collector.buildSummary(HttpCallMetricsCollector.TEN_MINUTES);
        assertThat(tenMinutes.getInbound().getTotal()).isEqualTo(2);
    }

    @Test
    void buildMonitorSummary_includesOneAndTenMinuteWindows() {
        Instant now = Instant.now();

        collector.record(event(now.minusSeconds(30), HttpCallDirection.INBOUND, "SCF", 200, 100, true, null, null));
        collector.record(event(now.minusSeconds(120), HttpCallDirection.OUTBOUND, "Barat", 200, 250, true, null, null));

        MonitorSummaryDTO summary = collector.buildMonitorSummary();

        assertThat(summary.getGeneratedAt()).isNotNull();
        assertThat(summary.getLast1Minute().getInbound().getTotal()).isEqualTo(1);
        assertThat(summary.getLast1Minute().getOutbound().getTotal()).isEqualTo(0);
        assertThat(summary.getLast10Minutes().getInbound().getTotal()).isEqualTo(1);
        assertThat(summary.getLast10Minutes().getOutbound().getTotal()).isEqualTo(1);
    }

    @Test
    void record_prunesEventsOlderThanTenMinutes() {
        Instant now = Instant.now();

        collector.record(event(now.minus(Duration.ofMinutes(11)), HttpCallDirection.INBOUND, "SCF", 500, 100, false, "stale", 1));
        collector.record(event(now.minusSeconds(30), HttpCallDirection.INBOUND, "SCF", 200, 100, true, null, null));

        MonitorWindowDTO summary = collector.buildSummary(HttpCallMetricsCollector.TEN_MINUTES);
        assertThat(summary.getInbound().getTotal()).isEqualTo(1);
    }

    private static HttpCallEvent event(
            Instant timestamp,
            HttpCallDirection direction,
            String service,
            int httpStatus,
            long durationMs,
            boolean success,
            String errorMessage,
            Integer errorCode
    ) {
        return new HttpCallEvent(
                timestamp,
                direction,
                service,
                "POST",
                direction == HttpCallDirection.INBOUND ? "POST /api/test" : "POST https://example.test/api",
                httpStatus,
                durationMs,
                success,
                errorMessage,
                errorCode,
                "req-1"
        );
    }
}
