package com.virtusa.dispute.auth;

import com.virtusa.dispute.auth.dto.LoginRequest;
import com.virtusa.dispute.auth.dto.RegisterRequest;
import com.virtusa.dispute.auth.entity.AppUser;
import com.virtusa.dispute.auth.entity.Customer;
import com.virtusa.dispute.auth.entity.Role;
import com.virtusa.dispute.auth.repository.AppUserRepository;
import com.virtusa.dispute.auth.repository.CustomerRepository;
import com.virtusa.dispute.auth.repository.RoleRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;

class AuthServiceTest {
    private AppUserRepository appUserRepository;
    private CustomerRepository customerRepository;
    private RoleRepository roleRepository;
    private BCryptPasswordEncoder passwordEncoder;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        appUserRepository = mock(AppUserRepository.class);
        customerRepository = mock(CustomerRepository.class);
        roleRepository = mock(RoleRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        authService = new AuthService(
                appUserRepository, customerRepository, roleRepository, passwordEncoder);
    }

    @Test
    void registersCustomerWithBcryptHashAndCustomerRecord() {
        when(appUserRepository.existsByEmailIgnoreCase("alex@example.test")).thenReturn(false);
        when(roleRepository.findByName("CUSTOMER")).thenReturn(Optional.of(new Role("CUSTOMER")));
        when(appUserRepository.saveAndFlush(any(AppUser.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(customerRepository.saveAndFlush(any(Customer.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = authService.register(new RegisterRequest(
                "Alex Morgan", "Alex@Example.Test", "Password123", "Password123"));

        var userCaptor = org.mockito.ArgumentCaptor.forClass(AppUser.class);
        verify(appUserRepository).saveAndFlush(userCaptor.capture());
        assertTrue(userCaptor.getValue().getUsername().length() <= 100);
        assertEquals("alex@example.test", userCaptor.getValue().getEmail());
        String storedHash = userCaptor.getValue().getPasswordHash();
        assertNotEquals("Password123", storedHash);
        assertTrue(passwordEncoder.matches("Password123", storedHash));
        assertEquals("alex@example.test", response.email());
        verify(customerRepository).saveAndFlush(any(Customer.class));
    }

    @Test
    void rejectsDuplicateEmailWithoutWriting() {
        when(appUserRepository.existsByEmailIgnoreCase("alex@example.test")).thenReturn(true);

        AuthException exception = assertThrows(AuthException.class, () -> authService.register(
                new RegisterRequest("Alex Morgan", "alex@example.test", "Password123", "Password123")));

        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
        verify(appUserRepository, never()).saveAndFlush(any());
        verify(customerRepository, never()).saveAndFlush(any());
    }

    @Test
    void authenticatesCorrectDatabasePassword() {
        AppUser user = new AppUser("alex@example.test", "alex@example.test",
                passwordEncoder.encode("Password123"));
        user.getRoles().add(new Role("CUSTOMER"));
        when(appUserRepository.findByEmailIgnoreCase("alex@example.test")).thenReturn(Optional.of(user));
        when(customerRepository.findByAppUserId(null)).thenReturn(Optional.of(
                new Customer("CUST-1", "Alex Morgan", "alex@example.test",
                        null, null, null, user)));

        var result = authService.login(new LoginRequest("alex@example.test", "Password123"));

        assertEquals("alex@example.test", result.customer().email());
        assertTrue(result.authorities().contains("CUSTOMER"));
    }

    @Test
    void rejectsIncorrectDatabasePasswordWithGenericError() {
        AppUser user = new AppUser("alex@example.test", "alex@example.test",
                passwordEncoder.encode("Password123"));
        when(appUserRepository.findByEmailIgnoreCase("alex@example.test")).thenReturn(Optional.of(user));

        AuthException exception = assertThrows(AuthException.class, () ->
                authService.login(new LoginRequest("alex@example.test", "wrong")));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatus());
        assertEquals("Invalid email or password", exception.getMessage());
        verify(customerRepository, never()).findByAppUserId(any());
    }

    @Test
    void rejectsPasswordExceedingBcryptByteLimitAsInvalidCredentials() {
        AppUser user = new AppUser("user-id", "alex@example.test",
                passwordEncoder.encode("Password123"));
        when(appUserRepository.findByEmailIgnoreCase("alex@example.test")).thenReturn(Optional.of(user));

        AuthException exception = assertThrows(AuthException.class, () ->
                authService.login(new LoginRequest(
                        "alex@example.test", "é".repeat(37))));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatus());
        assertEquals("Invalid email or password", exception.getMessage());
    }
}
