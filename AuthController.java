
package com.virtusa.dispute.auth;

import com.virtusa.dispute.auth.dto.AuthSessionResponse;
import com.virtusa.dispute.auth.dto.CustomerResponse;
import com.virtusa.dispute.auth.dto.LoginRequest;
import com.virtusa.dispute.auth.dto.LoginResult;
import com.virtusa.dispute.auth.dto.RegisterRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final SecurityContextRepository securityContextRepository;

    public AuthController(AuthService authService,
                          SecurityContextRepository securityContextRepository) {
        this.authService = authService;
        this.securityContextRepository = securityContextRepository;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrfToken(
            @RequestAttribute("_csrf") CsrfToken csrfToken) {
        return Map.of(
                "headerName", csrfToken.getHeaderName(),
                "token", csrfToken.getToken()
        );
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(
            @Valid @RequestBody RegisterRequest request) {

        CustomerResponse customer = authService.register(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "message", "Account created successfully",
                "customer", customer
        ));
    }

    @PostMapping("/login")
    public AuthSessionResponse login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest servletRequest,
            HttpServletResponse servletResponse) {

        LoginResult result = authService.login(request);

        List<SimpleGrantedAuthority> authorities = result.authorities().stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList();

        Authentication authentication =
                UsernamePasswordAuthenticationToken.authenticated(
                        result.customer().email(),
                        null,
                        authorities
                );

        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        servletRequest.getSession(true);
        servletRequest.changeSessionId();

        securityContextRepository.saveContext(
                context,
                servletRequest,
                servletResponse
        );

        return AuthSessionResponse.from(result);
    }

    @GetMapping("/session")
    public AuthSessionResponse session(Authentication authentication) {
        return authService.currentCustomer(authentication.getName());
    }

    @PostMapping("/logout")
    public Map<String, String> logout(
            Authentication authentication,
            HttpServletRequest request,
            HttpServletResponse response) {

        new SecurityContextLogoutHandler()
                .logout(request, response, authentication);

        return Map.of("message", "Logged out");
    }
}
