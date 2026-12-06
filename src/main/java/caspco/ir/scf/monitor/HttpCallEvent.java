package caspco.ir.scf.monitor;

import java.time.Instant;

public record HttpCallEvent(
        Instant timestamp,
        HttpCallDirection direction,
        String service,
        String method,
        String target,
        int httpStatus,
        long durationMs,
        boolean success,
        String errorMessage,
        Integer errorCode,
        String requestId
) {
}
