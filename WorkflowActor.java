package com.virtusa.dispute.workflow;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public record WorkflowActor(String email, Set<String> authorities) {

    public WorkflowActor {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Actor email must not be blank");
        }
        email = email.trim();
        authorities = Set.copyOf(Objects.requireNonNull(authorities, "authorities"));
    }

    public static WorkflowActor from(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalArgumentException("An authenticated actor is required");
        }

        Set<String> authorities = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toUnmodifiableSet());
        return new WorkflowActor(authentication.getName(), authorities);
    }

    public boolean hasAuthority(String authority) {
        return authorities.contains(authority);
    }
}
