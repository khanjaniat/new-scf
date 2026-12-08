package caspco.ir.scf.security;

import caspco.ir.scf.config.CustomAccessDeniedHandler;
import caspco.ir.scf.config.CustomAuthenticationEntryPoint;
import caspco.ir.scf.config.JwtProperties;
import caspco.ir.scf.config.SecurityAuthResponseWriter;
import caspco.ir.scf.config.SecurityConfig;
import caspco.ir.scf.controller.AdminController;
import caspco.ir.scf.controller.BaratController;
import caspco.ir.scf.controller.BranchController;
import caspco.ir.scf.dto.BaratBuyerAllowResponseDTO;
import caspco.ir.scf.dto.CreditRequestResponseDTO;
import caspco.ir.scf.dto.PageResponse;
import caspco.ir.scf.dto.WorkflowStepResponseDTO;
import caspco.ir.scf.filter.JwtAuthenticationFilter;
import caspco.ir.scf.monitor.HttpCallMetricsCollector;
import caspco.ir.scf.service.AdminBranchService;
import caspco.ir.scf.service.AdminBranchUserService;
import caspco.ir.scf.service.AdminProviderBranchAccountService;
import caspco.ir.scf.service.AdminScfParamService;
import caspco.ir.scf.service.AdminWorkflowStepService;
import caspco.ir.scf.service.BaratService;
import caspco.ir.scf.service.BranchService;
import caspco.ir.scf.service.InvoiceService;
import caspco.ir.scf.service.JwtService;
import caspco.ir.scf.service.PendingRequestService;
import caspco.ir.scf.service.WorkflowConfigService;
import caspco.ir.scf.service.WorkflowService;
import caspco.ir.scf.service.api.BaratExternalService;
import caspco.ir.scf.support.DualAuthTestTokens;
import caspco.ir.scf.util.SecurityContextUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.request.RequestContextHolder;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {AdminController.class, BranchController.class, BaratController.class})
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        TokenTypeDetector.class,
        SecurityContextUtil.class,
        JwtService.class,
        CustomAuthenticationEntryPoint.class,
        CustomAccessDeniedHandler.class,
        SecurityAuthResponseWriter.class
})
@EnableConfigurationProperties(JwtProperties.class)
@TestPropertySource(locations = "classpath:application.properties")
class DualAuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockBean
    private KeycloakJwtValidator keycloakJwtValidator;

    @MockBean
    private HttpCallMetricsCollector httpCallMetricsCollector;

    @MockBean
    private BranchContextResolver branchContextResolver;

    @MockBean
    private AdminBranchService adminBranchService;

    @MockBean
    private AdminBranchUserService adminBranchUserService;

    @MockBean
    private AdminProviderBranchAccountService adminProviderBranchAccountService;

    @MockBean
    private WorkflowConfigService workflowConfigService;

    @MockBean
    private AdminWorkflowStepService adminWorkflowStepService;

    @MockBean
    private AdminScfParamService adminScfParamService;

    @MockBean
    private BranchService branchService;

    @MockBean
    private InvoiceService invoiceService;

    @MockBean
    private BaratService baratService;

    @MockBean
    private BaratExternalService baratExternalService;

    @MockBean
    private WorkflowService workflowService;

    @MockBean
    private PendingRequestService pendingRequestService;

    @AfterEach
    void cleanupRequestContext() {
        RequestContextHolder.resetRequestAttributes();
        SecurityContextHolder.clearContext();
    }

    @BeforeEach
    void setUpMocks() {
        when(keycloakJwtValidator.validate(DualAuthTestTokens.KC_ADMIN))
                .thenReturn(KeycloakValidationResult.success(
                        new KeycloakTokenClaims("ahmadnia", "ADMIN", null, null, null, null, null, null)));
        when(keycloakJwtValidator.validate(DualAuthTestTokens.KC_BRANCH))
                .thenReturn(KeycloakValidationResult.success(
                        new KeycloakTokenClaims("branchuser", "BRANCH", null, null, "1001", null, null, null)));
        when(keycloakJwtValidator.validate(DualAuthTestTokens.KC_INVALID))
                .thenReturn(KeycloakValidationResult.failure(KeycloakValidationResult.FailureReason.INVALID_TOKEN));
        when(keycloakJwtValidator.validate(DualAuthTestTokens.KC_WRONG_AZP))
                .thenReturn(KeycloakValidationResult.failure(KeycloakValidationResult.FailureReason.INVALID_TOKEN));
        when(branchContextResolver.resolve("1001")).thenReturn(Optional.of(new BranchContext(42L, null)));

        when(adminWorkflowStepService.getWorkflowStepsByCreditTypeId(any(BigDecimal.class)))
                .thenReturn(List.of(WorkflowStepResponseDTO.builder()
                        .workflowStepId(BigDecimal.ONE)
                        .stepCode("STEP_1")
                        .build()));

        PageResponse<CreditRequestResponseDTO> emptyPage = PageResponse.<CreditRequestResponseDTO>builder()
                .content(Collections.emptyList())
                .pageNumber(0)
                .pageSize(10)
                .totalElements(0)
                .totalPages(0)
                .first(true)
                .last(true)
                .build();
        when(branchService.getCreditRequests(any(), any(), any(), anyInt(), anyInt(), anyString(), anyString(), any()))
                .thenReturn(emptyPage);

        when(baratService.getBaratForSellerService())
                .thenReturn(List.of(BaratBuyerAllowResponseDTO.builder().build()));
    }

    @Test
    void userHs256_canAccessUserOnlyEndpoint() throws Exception {
        mockMvc.perform(get("/api/user/v1/barat/getBaratForSeller")
                        .header("Authorization", "Bearer " + DualAuthTestTokens.internalUser(jwtService)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void keycloakAdmin_canAccessAdminWorkflowStep() throws Exception {
        mockMvc.perform(get("/api/admin/v1/branch/workflowStep")
                        .param("creditTypeId", "1")
                        .header("Authorization", "Bearer " + DualAuthTestTokens.KC_ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void keycloakBranch_canAccessBranchCreditRequest() throws Exception {
        mockMvc.perform(post("/api/branch/v1/credit/getCreditRequest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .header("Authorization", "Bearer " + DualAuthTestTokens.KC_BRANCH))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void transition_branchLoginHs256_canAccessBranchEndpoint() throws Exception {
        mockMvc.perform(post("/api/branch/v1/credit/getCreditRequest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .header("Authorization", "Bearer " + DualAuthTestTokens.internalBranch(jwtService)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void transition_branchLoginAdminHs256_canAccessAdminEndpoint() throws Exception {
        mockMvc.perform(get("/api/admin/v1/branch/workflowStep")
                        .param("creditTypeId", "1")
                        .header("Authorization", "Bearer " + DualAuthTestTokens.internalAdmin(jwtService)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void invalidKeycloakToken_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/admin/v1/branch/workflowStep")
                        .param("creditTypeId", "1")
                        .header("Authorization", "Bearer " + DualAuthTestTokens.KC_INVALID))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void keycloakAdmin_onUserEndpoint_returnsForbidden() throws Exception {
        mockMvc.perform(get("/api/user/v1/barat/getBaratForSeller")
                        .header("Authorization", "Bearer " + DualAuthTestTokens.KC_ADMIN))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void noToken_returnsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/admin/v1/branch/workflowStep")
                        .param("creditTypeId", "1"))
                .andExpect(status().isUnauthorized());
    }
}
