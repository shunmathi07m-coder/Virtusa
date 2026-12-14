package com.virtusa.dispute.workflow;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkflowActorTest {

    @Test
    void capturesEmailAndAuthoritiesFromAuthenticatedPrincipal() {
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                "analyst@example.test",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_ANALYST")));

        WorkflowActor actor = WorkflowActor.from(authentication);

        assertEquals("analyst@example.test", actor.email());
        assertTrue(actor.hasAuthority("ROLE_ANALYST"));
        assertFalse(actor.hasAuthority("ROLE_ADMIN"));
    }

    @Test
    void rejectsUnauthenticatedPrincipal() {
        var authentication = UsernamePasswordAuthenticationToken.unauthenticated(
                "analyst@example.test", "password");

        assertThrows(IllegalArgumentException.class, () -> WorkflowActor.from(authentication));
    }

    @Test
    void makesAuthoritiesImmutable() {
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                "analyst@example.test",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_ANALYST")));
        WorkflowActor actor = WorkflowActor.from(authentication);

        assertThrows(
                UnsupportedOperationException.class,
                () -> actor.authorities().add("ROLE_ADMIN"));
    }
}
