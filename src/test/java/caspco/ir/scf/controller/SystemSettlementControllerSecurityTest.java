package caspco.ir.scf.controller;

import caspco.ir.scf.config.SystemProperties;
import caspco.ir.scf.config.SystemSecurityConfig;
import caspco.ir.scf.dto.system.SettlementInquiryRequest;
import caspco.ir.scf.dto.system.SettlementInquiryResponse;
import caspco.ir.scf.service.SettlementInquiryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@SpringBootTest(classes = {
        SystemSettlementController.class,
        SystemSecurityConfig.class,
        SystemSettlementControllerSecurityTest.TestBeans.class
})
@EnableConfigurationProperties(SystemProperties.class)
@TestPropertySource(properties = {
        "system.auth.username=system",
        "system.auth.password=secret"
})
class SystemSettlementControllerSecurityTest {

    private static final String INQUIRY_URL = "/api/system/v1/settlement/inquiry";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private SettlementInquiryService settlementInquiryService;

    @Test
    void inquiry_withoutAuth_returns401() throws Exception {
        mockMvc.perform(post(INQUIRY_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestJson()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void inquiry_withBearerJwtOnly_returns401() throws Exception {
        mockMvc.perform(post(INQUIRY_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestJson())
                        .header("Authorization", "Bearer fake-jwt-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void inquiry_withWrongPassword_returns401() throws Exception {
        mockMvc.perform(post(INQUIRY_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestJson())
                        .header("Authorization", basicAuth("system", "wrong-password")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void inquiry_withValidBasicAuth_returns200() throws Exception {
        when(settlementInquiryService.inquiry(any(SettlementInquiryRequest.class)))
                .thenReturn(SettlementInquiryResponse.builder()
                        .requestId("req-1")
                        .generatedAt(OffsetDateTime.now())
                        .eligibleForSettlement(true)
                        .build());

        mockMvc.perform(post(INQUIRY_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequestJson())
                        .header("Authorization", basicAuth("system", "secret")))
                .andExpect(status().isOk());
    }

    private String validRequestJson() throws Exception {
        return objectMapper.writeValueAsString(SettlementInquiryRequest.builder()
                .requestId("req-1")
                .baratCode("12345678901234567890")
                .issuerNationalId("10100000000")
                .branchCode("1234")
                .channel("LOTUS")
                .purpose("SETTLEMENT")
                .build());
    }

    private static String basicAuth(String username, String password) {
        String credentials = username + ":" + password;
        String encoded = Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
        return "Basic " + encoded;
    }

    @Configuration
    @EnableWebMvc
    static class TestBeans implements WebMvcConfigurer {
        @Bean
        PasswordEncoder passwordEncoder() {
            return new BCryptPasswordEncoder();
        }

        @Bean
        ObjectMapper objectMapper() {
            return new ObjectMapper().findAndRegisterModules();
        }

        @Override
        public void configureMessageConverters(
                List<org.springframework.http.converter.HttpMessageConverter<?>> converters) {
            converters.add(new MappingJackson2HttpMessageConverter(objectMapper()));
        }
    }
}
