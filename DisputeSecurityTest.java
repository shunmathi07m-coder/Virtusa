package com.virtusa.dispute.security;

import com.virtusa.dispute.auth.AuthController;
import com.virtusa.dispute.auth.AuthService;
import com.virtusa.dispute.auth.dto.AuthSessionResponse;
import com.virtusa.dispute.auth.dto.CustomerResponse;
import com.virtusa.dispute.auth.dto.LoginResult;
import com.virtusa.dispute.auth.security.SecurityConfig;
import com.virtusa.dispute.config.CorsConfig;
import com.virtusa.dispute.controller.DisputeController;
import com.virtusa.dispute.dto.DisputeRequest;
import com.virtusa.dispute.entity.Dispute;
import com.virtusa.dispute.entity.DisputeStatus;
import com.virtusa.dispute.service.DisputeService;
import com.virtusa.dispute.workflow.WorkflowActor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = DisputeSecurityTest.TestConfig.class)
@WebAppConfiguration
class DisputeSecurityTest {
    @Autowired
    private WebApplicationContext context;

    @Autowired
    private DisputeService disputeService;

    @Autowired
    private AuthService authService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void requiresAuthenticationToReadDisputes() throws Exception {
        mockMvc.perform(get("/api/disputes").with(anonymous()))
                .andExpect(status().isForbidden());
    }

    @Test
    void sessionLoginAuthorizationAndLogoutUseTheSecurityFilterChain() throws Exception {
        reset(authService);
        when(authService.login(any())).thenReturn(new LoginResult(
                new CustomerResponse(12L, "CUST-12", "Alex Morgan", "alex@example.test"),
                List.of("CUSTOMER")));
        when(authService.currentCustomer("alex@example.test")).thenReturn(
                new AuthSessionResponse(
                        12L, "CUST-12", "Alex Morgan", "alex@example.test", List.of("CUSTOMER")));

        mockMvc.perform(get("/api/auth/session").with(anonymous()))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/auth/logout").with(anonymous()).with(csrf()))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN"))
                .andExpect(jsonPath("$.token").isNotEmpty());

        mockMvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content("{\"email\":\"alex@example.test\",\"password\":\"Password123\"}"))
                .andExpect(status().isForbidden());

        MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"email\":\"alex@example.test\",\"password\":\"Password123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alex@example.test"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertNotNull(session);

        mockMvc.perform(get("/api/auth/session").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alex@example.test"));
        mockMvc.perform(get("/api/disputes").session(session))
                .andExpect(status().isOk());
        mockMvc.perform(put("/api/disputes/1/status")
                        .session(session)
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/auth/logout")
                        .session(session))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/auth/logout")
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged out"));
        assertTrue(session.isInvalid());

        mockMvc.perform(get("/api/auth/session"))
                .andExpect(status().isForbidden());
    }

    @Test
    void allowsCorsPreflightForDisputeCreation() throws Exception {
        mockMvc.perform(options("/api/disputes")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "content-type,x-csrf-token"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }

    @Test
    void customerReadsOnlyTheirDisputes() throws Exception {
        when(disputeService.getDisputesForCustomer("customer@example.test"))
                .thenReturn(List.of(dispute()));

        mockMvc.perform(get("/api/disputes")
                        .with(user("customer@example.test").roles("CUSTOMER")))
                .andExpect(status().isOk());

        verify(disputeService).getDisputesForCustomer("customer@example.test");
    }

    @Test
    void customerCannotUpdateDisputeStatus() throws Exception {
        mockMvc.perform(put("/api/disputes/1/status")
                        .with(user("customer@example.test").roles("CUSTOMER"))
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void anonymousUserCannotUpdateDisputeStatus() throws Exception {
        mockMvc.perform(put("/api/disputes/1/status")
                        .with(anonymous())
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void analystCanReadAndUpdateDisputes() throws Exception {
        reset(disputeService);
        when(disputeService.getAllDisputes()).thenReturn(List.of(dispute()));
        when(disputeService.updateStatus(
                eq(1L), eq(DisputeStatus.RESOLVED), any(WorkflowActor.class)))
                .thenReturn(dispute());

        mockMvc.perform(get("/api/disputes")
                        .with(user("analyst@example.test").roles("ANALYST")))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/disputes/1/status")
                        .with(user("analyst@example.test").roles("ANALYST"))
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isOk());

        verify(disputeService).getAllDisputes();
        var actorCaptor = forClass(WorkflowActor.class);
        verify(disputeService).updateStatus(eq(1L), eq(DisputeStatus.RESOLVED), actorCaptor.capture());
        assertEquals("analyst@example.test", actorCaptor.getValue().email());
        assertTrue(actorCaptor.getValue().hasAuthority("ROLE_ANALYST"));
    }

    @Test
    void adminCanUpdateDisputeStatusAndIsPassedAsTheActor() throws Exception {
        reset(disputeService);
        when(disputeService.updateStatus(
                eq(1L), eq(DisputeStatus.RESOLVED), any(WorkflowActor.class)))
                .thenReturn(dispute());

        mockMvc.perform(put("/api/disputes/1/status")
                        .with(user("admin@example.test").roles("ADMIN"))
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isOk());

        var actorCaptor = forClass(WorkflowActor.class);
        verify(disputeService).updateStatus(eq(1L), eq(DisputeStatus.RESOLVED), actorCaptor.capture());
        assertEquals("admin@example.test", actorCaptor.getValue().email());
        assertTrue(actorCaptor.getValue().hasAuthority("ROLE_ADMIN"));
    }

    @Test
    void authenticatedUnknownRoleCannotReadDisputes() throws Exception {
        mockMvc.perform(get("/api/disputes")
                        .with(user("other@example.test").roles("OTHER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void customerWriteRequiresCsrfAndAuthenticatedCustomerRole() throws Exception {
        String request = """
                {"referenceNo":"REF-100","customerName":"Untrusted Request Name",
                 "transactionId":"TX-100",
                 "amount":25.00,"reason":"Duplicate charge"}
                """;
        when(disputeService.createDispute(any(), eq("customer@example.test"))).thenReturn(dispute());

        mockMvc.perform(post("/api/disputes")
                        .with(user("customer@example.test").roles("CUSTOMER"))
                        .contentType("application/json")
                        .content(request))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/disputes")
                        .with(user("customer@example.test").roles("CUSTOMER"))
                        .with(csrf())
                        .contentType("application/json")
                        .content(request))
                .andExpect(status().isCreated());

        var requestCaptor = forClass(DisputeRequest.class);
        verify(disputeService).createDispute(requestCaptor.capture(), eq("customer@example.test"));
        assertEquals("Untrusted Request Name", requestCaptor.getValue().customerName());
    }

    @Test
    void deleteRequiresAdminRole() throws Exception {
        mockMvc.perform(delete("/api/disputes/11")
                        .with(user("customer@example.test").roles("CUSTOMER"))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/disputes/11")
                        .with(user("analyst@example.test").roles("ANALYST"))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/disputes/11")
                        .with(user("admin@example.test").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        verify(disputeService).deleteDispute(11L);
    }

    @Test
    void statusWritesAndDeleteRequireCsrfTokens() throws Exception {
        when(disputeService.updateStatus(
                eq(4L), eq(DisputeStatus.RESOLVED), any(WorkflowActor.class)))
                .thenReturn(dispute());
        when(disputeService.updateStatus(
                eq(2L), eq(DisputeStatus.RESOLVED), any(WorkflowActor.class)))
                .thenReturn(dispute());

        mockMvc.perform(put("/api/disputes/4/status")
                        .with(user("analyst@example.test").roles("ANALYST"))
                        .contentType("application/json")
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/disputes/4/status")
                        .with(user("analyst@example.test").roles("ANALYST"))
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/disputes/2/status")
                        .with(user("analyst@example.test").roles("ANALYST"))
                        .contentType("application/json")
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/disputes/2/status")
                        .with(user("analyst@example.test").roles("ANALYST"))
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"status\":\"RESOLVED\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/disputes/3")
                        .with(user("admin@example.test").roles("ADMIN")))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/disputes/3")
                        .with(user("admin@example.test").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        verify(disputeService).updateStatus(
                eq(4L), eq(DisputeStatus.RESOLVED), any(WorkflowActor.class));
        verify(disputeService).updateStatus(
                eq(2L), eq(DisputeStatus.RESOLVED), any(WorkflowActor.class));
        verify(disputeService).deleteDispute(3L);
    }

    private static Dispute dispute() {
        return new Dispute(
                "REF-100", "Customer", "TX-100", new BigDecimal("25.00"), "Reason");
    }

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({SecurityConfig.class, CorsConfig.class, DisputeController.class, AuthController.class})
    static class TestConfig {
        @Bean
        DisputeService disputeService() {
            return mock(DisputeService.class);
        }

        @Bean
        AuthService authService() {
            return mock(AuthService.class);
        }
    }
}
