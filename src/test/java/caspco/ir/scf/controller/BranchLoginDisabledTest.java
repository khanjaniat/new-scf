package caspco.ir.scf.controller;

import caspco.ir.scf.service.AuthenticationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class BranchLoginDisabledTest {

    @Mock
    private AuthenticationService authenticationService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authenticationService)).build();
    }

    @Test
    void branchLoginRequestOtp_returnsGone() throws Exception {
        mockMvc.perform(post("/api/authoriz/v1/branchLogin/requestOtp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "branch1",
                                  "password": "secret",
                                  "captchaId": "1",
                                  "captchaAnswer": "1234"
                                }
                                """))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value(1342));
    }

    @Test
    void branchLoginVerifyOtp_returnsGone() throws Exception {
        mockMvc.perform(post("/api/authoriz/v1/branchLogin/verifyOtp")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "username": "branch1",
                                  "otp": "12345",
                                  "challengeKey": "challenge",
                                  "userId": 1
                                }
                                """))
                .andExpect(status().isGone())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value(1342));
    }
}
