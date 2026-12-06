package caspco.ir.scf.util;

import org.slf4j.MDC;


public class RequestContext {

    private static final String REQUEST_ID_KEY = "requestId";
    private static final String USER_ID_KEY = "userId";
    private static final String ENDPOINT_KEY = "endpoint";


    public static String getRequestId() {
        return MDC.get(REQUEST_ID_KEY);
    }


    public static void setRequestId(String requestId) {
        if (requestId != null) {
            MDC.put(REQUEST_ID_KEY, requestId);
        }
    }


    public static String getUserId() {
        return MDC.get(USER_ID_KEY);
    }


    public static void setUserId(String userId) {
        if (userId != null) {
            MDC.put(USER_ID_KEY, userId);
        }
    }


    public static String getEndpoint() {
        return MDC.get(ENDPOINT_KEY);
    }


    public static void clear() {
        MDC.clear();
    }
}

