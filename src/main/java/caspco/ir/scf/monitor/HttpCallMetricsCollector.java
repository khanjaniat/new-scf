package caspco.ir.scf.monitor;

import caspco.ir.scf.dto.monitor.MonitorErrorItemDTO;
import caspco.ir.scf.dto.monitor.MonitorServiceStatsDTO;
import caspco.ir.scf.dto.monitor.MonitorSummaryDTO;
import caspco.ir.scf.dto.monitor.MonitorTrafficDTO;
import caspco.ir.scf.dto.monitor.MonitorWindowDTO;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.stream.Collectors;

@Component
public class HttpCallMetricsCollector {

    public static final Duration ONE_MINUTE = Duration.ofMinutes(1);
    public static final Duration TEN_MINUTES = Duration.ofMinutes(10);

    private static final int MAX_EVENTS = 5000;
    private static final Duration RETENTION = TEN_MINUTES;
    private static final int TOP_ERRORS_LIMIT = 10;

    private final ConcurrentLinkedDeque<HttpCallEvent> events = new ConcurrentLinkedDeque<>();

    public void record(HttpCallEvent event) {
        events.addLast(event);
        prune();
    }

    public MonitorWindowDTO buildSummary(Duration window) {
        Instant cutoff = Instant.now().minus(window);
        List<HttpCallEvent> windowEvents = events.stream()
                .filter(event -> !event.timestamp().isBefore(cutoff))
                .toList();

        List<HttpCallEvent> inboundEvents = windowEvents.stream()
                .filter(event -> event.direction() == HttpCallDirection.INBOUND)
                .toList();
        List<HttpCallEvent> outboundEvents = windowEvents.stream()
                .filter(event -> event.direction() == HttpCallDirection.OUTBOUND)
                .toList();

        return MonitorWindowDTO.builder()
                .inbound(aggregateTraffic(inboundEvents, false))
                .outbound(aggregateTraffic(outboundEvents, true))
                .build();
    }

    public MonitorSummaryDTO buildMonitorSummary() {
        return MonitorSummaryDTO.builder()
                .generatedAt(OffsetDateTime.now())
                .last1Minute(buildSummary(ONE_MINUTE))
                .last10Minutes(buildSummary(TEN_MINUTES))
                .build();
    }

    private void prune() {
        Instant cutoff = Instant.now().minus(RETENTION);
        HttpCallEvent oldest;
        while ((oldest = events.peekFirst()) != null && oldest.timestamp().isBefore(cutoff)) {
            events.pollFirst();
        }
        while (events.size() > MAX_EVENTS) {
            events.pollFirst();
        }
    }

    private MonitorTrafficDTO aggregateTraffic(List<HttpCallEvent> windowEvents, boolean includeByService) {
        if (windowEvents.isEmpty()) {
            return emptyTraffic(includeByService);
        }

        int total = windowEvents.size();
        int successCount = 0;
        int failedCount = 0;
        long durationSum = 0;
        long maxDurationMs = 0;
        Map<String, Integer> byHttpStatus = new HashMap<>();
        Map<String, MonitorServiceStatsDTO> byService = includeByService ? new HashMap<>() : null;

        for (HttpCallEvent event : windowEvents) {
            if (event.success()) {
                successCount++;
            } else {
                failedCount++;
            }

            durationSum += event.durationMs();
            maxDurationMs = Math.max(maxDurationMs, event.durationMs());

            String statusKey = String.valueOf(event.httpStatus());
            byHttpStatus.merge(statusKey, 1, Integer::sum);

            if (includeByService) {
                byService.merge(
                        event.service(),
                        MonitorServiceStatsDTO.builder().total(1).failedCount(event.success() ? 0 : 1).build(),
                        (existing, incoming) -> MonitorServiceStatsDTO.builder()
                                .total(existing.getTotal() + incoming.getTotal())
                                .failedCount(existing.getFailedCount() + incoming.getFailedCount())
                                .build()
                );
            }
        }

        return MonitorTrafficDTO.builder()
                .total(total)
                .successCount(successCount)
                .failedCount(failedCount)
                .byHttpStatus(byHttpStatus)
                .avgDurationMs(Math.round((double) durationSum / total))
                .maxDurationMs(maxDurationMs)
                .topErrors(buildTopErrors(windowEvents))
                .byService(byService)
                .build();
    }

    private MonitorTrafficDTO emptyTraffic(boolean includeByService) {
        return MonitorTrafficDTO.builder()
                .total(0)
                .successCount(0)
                .failedCount(0)
                .byHttpStatus(Map.of())
                .avgDurationMs(0L)
                .maxDurationMs(0L)
                .topErrors(List.of())
                .byService(includeByService ? Map.of() : null)
                .build();
    }

    private List<MonitorErrorItemDTO> buildTopErrors(List<HttpCallEvent> windowEvents) {
        Map<HttpCallErrorKey, Integer> errorCounts = new HashMap<>();

        for (HttpCallEvent event : windowEvents) {
            if (event.success()) {
                continue;
            }
            HttpCallErrorKey key = new HttpCallErrorKey(
                    event.target(),
                    event.httpStatus(),
                    event.errorMessage(),
                    event.errorCode()
            );
            errorCounts.merge(key, 1, Integer::sum);
        }

        return errorCounts.entrySet().stream()
                .sorted(Map.Entry.<HttpCallErrorKey, Integer>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(entry -> entry.getKey().target()))
                .limit(TOP_ERRORS_LIMIT)
                .map(entry -> MonitorErrorItemDTO.builder()
                        .target(entry.getKey().target())
                        .httpStatus(entry.getKey().httpStatus())
                        .errorMessage(entry.getKey().errorMessage())
                        .errorCode(entry.getKey().errorCode())
                        .count(entry.getValue())
                        .build())
                .collect(Collectors.toList());
    }
}
