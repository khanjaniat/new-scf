package caspco.ir.scf.service.schedule;

import caspco.ir.scf.config.ParsianProperties;
import caspco.ir.scf.dto.ApiResponse;
import caspco.ir.scf.dto.GetToken;
import caspco.ir.scf.service.api.ExternalApiCallService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ScheduledFuture;


@Slf4j
@Service
@RequiredArgsConstructor
public class OAuth2TokenService {

    private final ExternalApiCallService externalApiCallService;
    private final ParsianProperties parsianProperties;
    private final TaskScheduler taskScheduler;

    // Thread-safe token storage
    private volatile String accessToken;
    private volatile String refreshToken;
    private volatile Long expiresIn; // Expiration time in seconds
    private volatile ScheduledFuture<?> scheduledTask;
    
    // Buffer time before expiration to refresh token (in seconds)
    private static final long REFRESH_BUFFER_SECONDS = 100; // Refresh 100 seconds before expiration


    public String getAccessToken() {
        return accessToken;
    }


    public String getRefreshToken() {
        return refreshToken;
    }


    @PostConstruct
    private void init() {
        try {
            log.info("OAuth2TokenService: Initializing token on startup...");
            getToken();
            log.info("OAuth2TokenService: Token initialized successfully");
        } catch (Exception e) {
            log.error("OAuth2TokenService: Failed to initialize token Error: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to initialize OAuth2 token: " + e.getMessage(), e);
        }
    }


    private void scheduleTokenRefresh() {
        // Cancel existing scheduled task if any
        if (scheduledTask != null && !scheduledTask.isCancelled()) {
            scheduledTask.cancel(false);
            log.debug("OAuth2TokenService: Cancelled existing scheduled task");
        }

        if (expiresIn == null || expiresIn <= 0) {
            log.warn("OAuth2TokenService: Invalid expiration time, using default 3500 seconds");
            expiresIn = 3500L; // Default to 58.33 minutes
        }

        // Calculate delay: refresh before expiration (with buffer)
        long refreshDelaySeconds = Math.max(expiresIn - REFRESH_BUFFER_SECONDS, 60); // At least 60 seconds
        long refreshDelayMillis = refreshDelaySeconds * 1000;

        log.info("OAuth2TokenService: Scheduling token refresh  Expires in: {} seconds Refresh in: {} seconds ({} ms)",
                expiresIn, refreshDelaySeconds, refreshDelayMillis);

        // Schedule the refresh task
        scheduledTask = taskScheduler.schedule(() -> {
            try {
                log.info("OAuth2TokenService: Scheduled token refresh triggered");
                if (refreshToken != null && !refreshToken.isEmpty()) {
                    refreshTokenInternal();
                } else {
                    log.warn("OAuth2TokenService: No refresh token available, getting new token");
                    getToken();
                }
                log.info("OAuth2TokenService: Token refreshed successfully");
            } catch (Exception e) {
                log.error("OAuth2TokenService: Scheduled token refresh failed Error: {}", e.getMessage(), e);
                // Try to get new token if refresh fails
                try {
                    log.info("OAuth2TokenService: Attempting to get new token after refresh failure");
                    getToken();
                } catch (Exception ex) {
                    log.error("OAuth2TokenService: Failed to get new token after refresh failure Error: {}", ex.getMessage(), ex);
                }
            }
        }, Instant.now().plusMillis(refreshDelayMillis));
    }


    private void getToken() throws Exception {
        log.info("OAuth2TokenService: Getting OAuth2 token using client credentials...");
        
        String tokenUrl = parsianProperties.getTokenurl() + "/oauth2/token";
        
        // Prepare form data for OAuth2 client credentials grant
        Map<String, String> formData = new HashMap<>();
        formData.put("grant_type", "client_credentials");
        formData.put("client_id", parsianProperties.getClientid());
        formData.put("client_secret", parsianProperties.getClientsecret());

        // Make blocking call (required for @PostConstruct)
        ApiResponse apiResponse = externalApiCallService.postFormUrlEncodedBlocking(tokenUrl, formData);

        log.debug("OAuth2TokenService: Token response Status: {} Body: {}",
                apiResponse.getHttpcode(), 
                apiResponse.getBody());

        if (apiResponse.getHttpcode() == 200) {
            // Parse token response
            GetToken getToken = externalApiCallService.castToDto(apiResponse, GetToken.class);
            
            // Store tokens (thread-safe)
            this.accessToken = getToken.getAccesstoken();
            this.refreshToken = getToken.getRefreshtoken();
            this.expiresIn = getToken.getExpiresIn();
            
            log.info("OAuth2TokenService: Token obtained successfully Token type: {} Expires in: {} seconds",
                    getToken.getTokenType(), 
                    getToken.getExpiresIn());
            
            // Schedule next refresh based on expiration time
            scheduleTokenRefresh();
        } else {
            log.error("OAuth2TokenService: Failed to get token HTTP Status: {} Response: {}",
                    apiResponse.getHttpcode(), 
                    apiResponse.getBody());
            
            // Retry after delay
            Thread.sleep(1000);
            getToken();
        }
    }


    private void refreshTokenInternal() throws Exception {
        log.info("OAuth2TokenService: Refreshing OAuth2 token...");
        
        if (refreshToken == null || refreshToken.isEmpty()) {
            log.warn("OAuth2TokenService: No refresh token available, getting new token");
            getToken();
            return;
        }

        String tokenUrl = parsianProperties.getTokenurl() + "/oauth2/token";
        
        // Prepare form data for OAuth2 refresh token grant
        Map<String, String> formData = new HashMap<>();
        formData.put("grant_type", "refresh_token");
        formData.put("refresh_token", refreshToken);

        // Make blocking call
        ApiResponse apiResponse = externalApiCallService.postFormUrlEncodedBlocking(tokenUrl, formData);

        log.debug("OAuth2TokenService: Refresh token response Status: {} Body: {}",
                apiResponse.getHttpcode(), 
                apiResponse.getBody());

        if (apiResponse.getHttpcode() == 200) {
            // Parse token response
            GetToken getToken = externalApiCallService.castToDto(apiResponse, GetToken.class);
            
            // Store tokens (thread-safe)
            this.accessToken = getToken.getAccesstoken();
            this.refreshToken = getToken.getRefreshtoken();
            this.expiresIn = getToken.getExpiresIn();
            
            log.info("OAuth2TokenService: Token refreshed successfully Token type: {} Expires in: {} seconds",
                    getToken.getTokenType(), 
                    getToken.getExpiresIn());
            
            // Schedule next refresh based on expiration time
            scheduleTokenRefresh();
        } else {
            log.error("OAuth2TokenService: Failed to refresh token HTTP Status: {} Response: {}",
                    apiResponse.getHttpcode(), 
                    apiResponse.getBody());
            
            // If refresh fails, try to get new token
            log.info("OAuth2TokenService: Refresh failed, attempting to get new token");
            Thread.sleep(1000);
            getToken();
        }
    }


    public void refreshTokenManually() throws Exception {
        log.info("OAuth2TokenService: Manual token refresh requested");
        if (refreshToken != null && !refreshToken.isEmpty()) {
            refreshTokenInternal();
        } else {
            getToken();
        }
    }
}

