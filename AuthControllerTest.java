package com.virtusa.dispute.auth;

import com.virtusa.dispute.auth.dto.CustomerResponse;
import com.virtusa.dispute.auth.dto.LoginResult;
import com.virtusa.dispute.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {
    @Mock
    private AuthService authService;
    @Mock
    private SecurityContextRepository securityContextRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new AuthController(authService, securityContextRepository))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void registersCustomer() throws Exception {
        when(authService.register(any())).thenReturn(
                new CustomerResponse(1L, "CUST-1", "Alex Morgan", "alex@example.test"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegistration()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customer.email").value("alex@example.test"))
                .andExpect(jsonPath("$.message").value("Account created successfully"));
    }

    @Test
    void rejectsInvalidEmailAndWeakPassword() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRegistration()
                                .replace("alex@example.test", "invalid-email")
                                .replace("Password123", "weak")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Request validation failed"));
    }

    @Test
    void rejectsInvalidLoginEmail() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"password\":\"Password123\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejectsInvalidLoginCredentialsWithUnauthorizedProblemDetail() throws Exception {
        when(authService.login(any())).thenThrow(
                new AuthException("Invalid email or password", HttpStatus.UNAUTHORIZED));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alex@example.test\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Invalid email or password"));

        verify(authService).login(any());
        verifyNoInteractions(securityContextRepository);
    }

    @Test
    void createsServerSessionOnLogin() throws Exception {
        when(authService.login(any())).thenReturn(new LoginResult(
                new CustomerResponse(1L, "CUST-1", "Alex Morgan", "alex@example.test"),
                List.of("CUSTOMER")));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alex@example.test\",\"password\":\"Password123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alex@example.test"))
                .andExpect(jsonPath("$.accessToken").doesNotExist());

        verify(securityContextRepository).saveContext(any(), any(), any());
    }

    private String validRegistration() {
        return """
                {"fullName":"Alex Morgan","email":"alex@example.test",
                 "password":"Password123","confirmPassword":"Password123"}
                """;
    }
}
