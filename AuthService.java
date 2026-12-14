package com.virtusa.dispute.auth;

import com.virtusa.dispute.auth.dto.CustomerResponse;
import com.virtusa.dispute.auth.dto.LoginRequest;
import com.virtusa.dispute.auth.dto.LoginResult;
import com.virtusa.dispute.auth.dto.RegisterRequest;
import com.virtusa.dispute.auth.entity.AppUser;
import com.virtusa.dispute.auth.entity.Customer;
import com.virtusa.dispute.auth.entity.Role;
import com.virtusa.dispute.auth.repository.AppUserRepository;
import com.virtusa.dispute.auth.repository.CustomerRepository;
import com.virtusa.dispute.auth.repository.RoleRepository;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.virtusa.dispute.auth.dto.AuthSessionResponse;
@Service
@Transactional
public class AuthService {
    private final AppUserRepository appUserRepository;
    private final CustomerRepository customerRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(AppUserRepository appUserRepository,
                       CustomerRepository customerRepository,
                       RoleRepository roleRepository,
                       PasswordEncoder passwordEncoder) {
        this.appUserRepository = appUserRepository;
        this.customerRepository = customerRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public CustomerResponse register(RegisterRequest request) {
        if (!request.password().equals(request.confirmPassword())) {
            throw new AuthException("Passwords do not match", HttpStatus.BAD_REQUEST);
        }
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new AuthException("Password must not exceed 72 UTF-8 bytes", HttpStatus.BAD_REQUEST);
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (appUserRepository.existsByEmailIgnoreCase(email)) {
            throw duplicateEmail();
        }

        Role customerRole = roleRepository.findByName("CUSTOMER")
                .orElseThrow(() -> new AuthException(
                        "Customer role is not configured; apply the existing database migrations",
                        HttpStatus.INTERNAL_SERVER_ERROR));
        AppUser user = new AppUser(
                UUID.randomUUID().toString(), email, passwordEncoder.encode(request.password()));
        user.getRoles().add(customerRole);

        try {
            AppUser savedUser = appUserRepository.saveAndFlush(user);
            Customer customer = new Customer(
                    "CUST-" + UUID.randomUUID().toString().replace("-", "")
                            .substring(0, 12).toUpperCase(Locale.ROOT),
                    request.fullName().trim(), email, null, null, null, savedUser);
            return toResponse(customerRepository.saveAndFlush(customer));
        } catch (DataIntegrityViolationException exception) {
            if (isUniqueConstraintViolation(exception)) {
                throw duplicateEmail();
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public LoginResult login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        AppUser user = appUserRepository.findByEmailIgnoreCase(email)
                .orElseThrow(AuthService::invalidCredentials);
        if (!user.isEnabled()
                || request.password().getBytes(StandardCharsets.UTF_8).length > 72
                || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw invalidCredentials();
        }

        Customer customer = customerRepository.findByAppUserId(user.getId())
                .orElseThrow(AuthService::invalidCredentials);
        List<String> authorities = user.getRoles().stream()
                .map(Role::getName)
                .toList();
        return new LoginResult(toResponse(customer), authorities);
    }

@Transactional(readOnly = true)
public AuthSessionResponse currentCustomer(String email) {
    AppUser user = appUserRepository.findByEmailIgnoreCase(email)
            .filter(AppUser::isEnabled)
            .orElseThrow(AuthService::invalidCredentials);

    Customer customer = customerRepository.findByAppUserId(user.getId())
            .orElseThrow(AuthService::invalidCredentials);

    List<String> authorities = user.getRoles().stream()
            .map(Role::getName)
            .toList();

    return new AuthSessionResponse(
            customer.getId(),
            customer.getCustomerNumber(),
            customer.getFullName(),
            customer.getEmail(),
            authorities
    );
}

    private CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(
                customer.getId(), customer.getCustomerNumber(),
                customer.getFullName(), customer.getEmail());
    }

    private static AuthException duplicateEmail() {
        return new AuthException("An account with this email already exists", HttpStatus.CONFLICT);
    }

    private static AuthException invalidCredentials() {
        return new AuthException("Invalid email or password", HttpStatus.UNAUTHORIZED);
    }

    private boolean isUniqueConstraintViolation(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException
                    && "23505".equals(sqlException.getSQLState())) {
                return true;
            }
        }
        return false;
    }
}
