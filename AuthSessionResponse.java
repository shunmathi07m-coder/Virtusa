
package com.virtusa.dispute.auth.dto;

import java.util.List;

public record AuthSessionResponse(
        Long id,
        String customerNumber,
        String fullName,
        String email,
        List<String> authorities
) {
    public static AuthSessionResponse from(LoginResult result) {
        CustomerResponse customer = result.customer();

        return new AuthSessionResponse(
                customer.id(),
                customer.customerNumber(),
                customer.fullName(),
                customer.email(),
                result.authorities()
        );
    }
}
