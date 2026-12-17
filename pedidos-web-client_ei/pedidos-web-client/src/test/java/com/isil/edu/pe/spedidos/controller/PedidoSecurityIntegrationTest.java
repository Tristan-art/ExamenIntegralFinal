package com.isil.edu.pe.spedidos.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.isil.edu.pe.spedidos.client.reportes.PedidoReporteClient;
import com.isil.edu.pe.spedidos.client.reportes.dto.ResumenPedidosResponse;
import com.isil.edu.pe.spedidos.client.revision.PedidoRevisionClient;
import com.isil.edu.pe.spedidos.client.revision.dto.RevisionPedidoResponse;
import com.isil.edu.pe.spedidos.client.revision.dto.RevisionPedidoRegistradaResponse;
import com.isil.edu.pe.spedidos.client.revision.dto.ResumenRevisionesResponse;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("test")
class PedidoSecurityIntegrationTest {

    private MockMvc mockMvc;

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private PedidoReporteClient pedidoReporteClient;

    @MockitoBean
    private PedidoRevisionClient pedidoRevisionClient;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
        org.mockito.Mockito.when(pedidoReporteClient.obtenerResumen())
                .thenReturn(new ResumenPedidosResponse(0, 0, BigDecimal.ZERO, BigDecimal.ZERO));
    }

    @Test
    @DisplayName("Redirect anonymous user to login when accessing orders page")
    void redirectAnonymousUserToLoginWhenAccessingOrdersPage() throws Exception {
        // Arrange / Act
        ResultActions response = mockMvc.perform(get("/pedidos"));
        // Assert: no se llama inventario porque seguridad intercepta primero.
        response.andExpect(status().is3xxRedirection());
    }

    @Test
    @DisplayName("Reject PedidoController POST when CONSULTA role submits valid CSRF")
    void rejectPedidoControllerPostWhenConsultaRoleSubmitsValidCsrf() throws Exception {
        // Arrange / Act
        ResultActions response = mockMvc.perform(post("/pedidos")
                .with(user("consulta").roles("CONSULTA"))
                .with(csrf())
                .param("cliente", "Ana")
                .param("productoCodigo", "P001")
                .param("cantidad", "1"));
        // Assert: no se llega al servicio ni a inventario.
        response.andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Reject PedidoController POST when OPERADOR role omits CSRF token")
    void rejectPedidoControllerPostWhenOperadorRoleOmitsCsrfToken() throws Exception {
        // Arrange / Act
        ResultActions response = mockMvc.perform(post("/pedidos")
                .with(user("operador").roles("OPERADOR"))
                .param("cliente", "Ana")
                .param("productoCodigo", "P001")
                .param("cantidad", "1"));
        // Assert: la validación CSRF ocurre antes del negocio.
        response.andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Allow CONSULTA role to open the protected report JSP")
    void allowConsultaRoleToOpenReportPage() throws Exception {
        mockMvc.perform(get("/reportes/pedidos")
                        .with(user("consulta").roles("CONSULTA")))
                .andExpect(status().isOk())
                .andExpect(view().name("reportes-pedidos"));
    }

    @Test
    @DisplayName("Allow both roles to view the supervision page")
    void allowConsultaRoleToOpenSupervisionPage() throws Exception {
        when(pedidoRevisionClient.listarRevisiones("TODOS")).thenReturn(List.of());
        when(pedidoRevisionClient.obtenerResumen()).thenReturn(
                new ResumenRevisionesResponse(0, 0, 0, BigDecimal.ZERO));

        mockMvc.perform(get("/supervision/pedidos")
                        .with(user("consulta").roles("CONSULTA")))
                .andExpect(status().isOk())
                .andExpect(view().name("supervision-pedidos"));
    }

    @Test
    @DisplayName("Restrict review submission to OPERADOR and require CSRF")
    void restrictReviewSubmissionToOperadorWithCsrf() throws Exception {
        mockMvc.perform(post("/supervision/pedidos/42/revisar")
                        .with(user("consulta").roles("CONSULTA"))
                        .with(csrf())
                        .param("observacion", "Revisión de prueba"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/supervision/pedidos/42/revisar")
                        .with(user("operador").roles("OPERADOR"))
                        .param("observacion", "Revisión de prueba"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Redirect after an authorized review submission")
    void redirectAfterAuthorizedReviewSubmission() throws Exception {
        when(pedidoRevisionClient.registrarRevision(42, "Revisión de prueba"))
                .thenReturn(new RevisionPedidoRegistradaResponse(
                        42, true, "Revisión de prueba", LocalDateTime.now()));

        mockMvc.perform(post("/supervision/pedidos/42/revisar")
                        .with(user("operador").roles("OPERADOR"))
                        .with(csrf())
                        .param("observacion", "Revisión de prueba"))
                .andExpect(status().is3xxRedirection())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .redirectedUrl("/supervision/pedidos"));

        verify(pedidoRevisionClient).registrarRevision(42, "Revisión de prueba");
    }

}
