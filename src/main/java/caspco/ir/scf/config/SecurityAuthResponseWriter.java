package caspco.ir.scf.config;

import caspco.ir.scf.dto.BaseResponse;
import caspco.ir.scf.exception.ErrorCode;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class SecurityAuthResponseWriter {

    public static final String FORCE_LOGOUT_HEADER = "X-Force-Logout";

    private final ObjectMapper objectMapper;

    public void writeUnauthorized(HttpServletResponse response, ErrorCode errorCode, boolean forceLogout)
            throws IOException {
        writeUnauthorized(response, errorCode, forceLogout, null);
    }

    public void writeUnauthorized(HttpServletResponse response, ErrorCode errorCode, boolean forceLogout,
                                  String messageOverride) throws IOException {
        BaseResponse<Object> errorResponse = BaseResponse.<Object>builder()
                .success(false)
                .message(resolveMessage(errorCode, messageOverride))
                .errorCode(errorCode.getCode())
                .data(null)
                .build();

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        if (forceLogout) {
            response.setHeader(FORCE_LOGOUT_HEADER, "true");
        }

        ObjectMapper writer = objectMapper.copy();
        writer.setSerializationInclusion(JsonInclude.Include.ALWAYS);
        writer.writeValue(response.getWriter(), errorResponse);
    }

    public void writeBadRequest(HttpServletResponse response, ErrorCode errorCode, boolean forceLogout)
            throws IOException {
        writeBadRequest(response, errorCode, forceLogout, null);
    }

    public void writeBadRequest(HttpServletResponse response, ErrorCode errorCode, boolean forceLogout,
                                String messageOverride) throws IOException {
        BaseResponse<Object> errorResponse = BaseResponse.<Object>builder()
                .success(false)
                .message(resolveMessage(errorCode, messageOverride))
                .errorCode(errorCode.getCode())
                .data(null)
                .build();
        response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        if (forceLogout) {
            response.setHeader(FORCE_LOGOUT_HEADER, "true");
        }
        ObjectMapper writer = objectMapper.copy();
        writer.setSerializationInclusion(JsonInclude.Include.ALWAYS);
        writer.writeValue(response.getWriter(), errorResponse);
    }

    private static String resolveMessage(ErrorCode errorCode, String messageOverride) {
        return messageOverride != null ? messageOverride : errorCode.getMessage();
    }
}
