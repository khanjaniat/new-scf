package caspco.ir.scf.controller;

import caspco.ir.scf.dto.InvoiceDTO;
import caspco.ir.scf.dto.PageResponse;
import caspco.ir.scf.exception.ErrorCode;
import caspco.ir.scf.service.FinancingRequestSignatureStatusService;
import caspco.ir.scf.service.InvoiceService;
import caspco.ir.scf.util.SecurityContextUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class InvoiceUserControllerFinancingRequestTest {

    private static final BigDecimal FINANCING_REQUEST_ID = BigDecimal.valueOf(100);

    @Mock
    private InvoiceService invoiceService;

    @Mock
    private FinancingRequestSignatureStatusService financingRequestSignatureStatusService;

    @Mock
    private SecurityContextUtil securityContextUtil;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new InvoiceUserController(
                                invoiceService,
                                financingRequestSignatureStatusService,
                                securityContextUtil))
                .build();
    }

    @Test
    void getInvoicesByFinancingRequest_keycloakAdmin_usesStaffService() throws Exception {
        when(securityContextUtil.getCurrentUserRole(any(HttpServletRequest.class))).thenReturn("ADMIN");
        when(securityContextUtil.hasValidStaffContext(any(HttpServletRequest.class))).thenReturn(true);
        when(securityContextUtil.getCurrentUsername(any(HttpServletRequest.class))).thenReturn("admin.user");
        when(securityContextUtil.getCurrentBranchId(any(HttpServletRequest.class))).thenReturn(null);
        when(invoiceService.getInvoicesByFinancingRequestId(FINANCING_REQUEST_ID))
                .thenReturn(List.of(sampleInvoice()));

        mockMvc.perform(get("/api/user/v1/invoice/financingRequest/{id}", FINANCING_REQUEST_ID)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].invoicesId").value(1));

        verify(invoiceService).getInvoicesByFinancingRequestId(FINANCING_REQUEST_ID);
        verify(invoiceService, never()).getInvoicesByFinancingRequestIdAndCompanyId(any(), any());
        verify(securityContextUtil, never()).getCurrentUserId(any(HttpServletRequest.class));
    }

    @Test
    void getInvoicesByFinancingRequest_internalUser_usesCompanyFilteredService() throws Exception {
        when(securityContextUtil.getCurrentUserRole(any(HttpServletRequest.class))).thenReturn("USER");
        when(securityContextUtil.getCurrentUserId(any(HttpServletRequest.class))).thenReturn(42L);
        when(securityContextUtil.getCurrentCompanyId(any(HttpServletRequest.class))).thenReturn(7L);
        when(invoiceService.getInvoicesByFinancingRequestIdAndCompanyId(
                eq(FINANCING_REQUEST_ID), eq(BigDecimal.valueOf(7))))
                .thenReturn(List.of(sampleInvoice()));

        mockMvc.perform(get("/api/user/v1/invoice/financingRequest/{id}", FINANCING_REQUEST_ID)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].invoicesId").value(1));

        verify(invoiceService).getInvoicesByFinancingRequestIdAndCompanyId(
                FINANCING_REQUEST_ID, BigDecimal.valueOf(7));
        verify(invoiceService, never()).getInvoicesByFinancingRequestId(any());
    }

    @Test
    void getInvoicesByFinancingRequest_invalidContext_returns400() throws Exception {
        when(securityContextUtil.getCurrentUserRole(any(HttpServletRequest.class))).thenReturn("USER");
        when(securityContextUtil.getCurrentUserId(any(HttpServletRequest.class))).thenReturn(null);
        when(securityContextUtil.getCurrentCompanyId(any(HttpServletRequest.class))).thenReturn(null);

        mockMvc.perform(get("/api/user/v1/invoice/financingRequest/{id}", FINANCING_REQUEST_ID)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.INVALID_TOKEN.getCode()));

        verify(invoiceService, never()).getInvoicesByFinancingRequestId(any());
        verify(invoiceService, never()).getInvoicesByFinancingRequestIdAndCompanyId(any(), any());
    }

    @Test
    void getInvoicesByFinancingRequestByPage_keycloakAdmin_usesStaffPaginatedService() throws Exception {
        when(securityContextUtil.getCurrentUserRole(any(HttpServletRequest.class))).thenReturn("ADMIN");
        when(securityContextUtil.hasValidStaffContext(any(HttpServletRequest.class))).thenReturn(true);
        when(securityContextUtil.getCurrentUsername(any(HttpServletRequest.class))).thenReturn("admin.user");
        when(securityContextUtil.getCurrentBranchId(any(HttpServletRequest.class))).thenReturn(null);
        when(invoiceService.getInvoicesByFinancingRequestIdByPage(eq(FINANCING_REQUEST_ID), any(Pageable.class)))
                .thenReturn(samplePageResponse());

        mockMvc.perform(get("/api/user/v1/invoice/financingRequestByPage/{id}", FINANCING_REQUEST_ID)
                        .param("page", "0")
                        .param("size", "10")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].invoicesId").value(1));

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(invoiceService).getInvoicesByFinancingRequestIdByPage(eq(FINANCING_REQUEST_ID), pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getPageNumber()).isZero();
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(10);

        verify(invoiceService, never()).getInvoicesByFinancingRequestIdAndCompanyIdByPage(any(), any(), any());
        verify(securityContextUtil, never()).getCurrentUserId(any(HttpServletRequest.class));
    }

    @Test
    void getInvoicesByFinancingRequestByPage_internalUser_usesCompanyFilteredPaginatedService() throws Exception {
        when(securityContextUtil.getCurrentUserRole(any(HttpServletRequest.class))).thenReturn("USER");
        when(securityContextUtil.getCurrentUserId(any(HttpServletRequest.class))).thenReturn(42L);
        when(securityContextUtil.getCurrentCompanyId(any(HttpServletRequest.class))).thenReturn(7L);
        when(invoiceService.getInvoicesByFinancingRequestIdAndCompanyIdByPage(
                eq(FINANCING_REQUEST_ID), eq(BigDecimal.valueOf(7)), any(Pageable.class)))
                .thenReturn(samplePageResponse());

        mockMvc.perform(get("/api/user/v1/invoice/financingRequestByPage/{id}", FINANCING_REQUEST_ID)
                        .param("page", "1")
                        .param("size", "20")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].invoicesId").value(1));

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(invoiceService).getInvoicesByFinancingRequestIdAndCompanyIdByPage(
                eq(FINANCING_REQUEST_ID), eq(BigDecimal.valueOf(7)), pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getPageNumber()).isEqualTo(1);
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(20);

        verify(invoiceService, never()).getInvoicesByFinancingRequestIdByPage(any(), any());
    }

    @Test
    void getInvoicesByFinancingRequestByPage_invalidContext_returns400() throws Exception {
        when(securityContextUtil.getCurrentUserRole(any(HttpServletRequest.class))).thenReturn("USER");
        when(securityContextUtil.getCurrentUserId(any(HttpServletRequest.class))).thenReturn(null);
        when(securityContextUtil.getCurrentCompanyId(any(HttpServletRequest.class))).thenReturn(null);

        mockMvc.perform(get("/api/user/v1/invoice/financingRequestByPage/{id}", FINANCING_REQUEST_ID)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.errorCode").value(ErrorCode.INVALID_TOKEN.getCode()));

        verify(invoiceService, never()).getInvoicesByFinancingRequestIdByPage(any(), any());
        verify(invoiceService, never()).getInvoicesByFinancingRequestIdAndCompanyIdByPage(any(), any(), any());
    }

    private static InvoiceDTO sampleInvoice() {
        return InvoiceDTO.builder()
                .invoicesId(BigDecimal.ONE)
                .financingRequestsId(FINANCING_REQUEST_ID)
                .build();
    }

    private static PageResponse<InvoiceDTO> samplePageResponse() {
        return PageResponse.<InvoiceDTO>builder()
                .content(List.of(sampleInvoice()))
                .pageNumber(0)
                .pageSize(10)
                .totalElements(1)
                .totalPages(1)
                .first(true)
                .last(true)
                .build();
    }
}
