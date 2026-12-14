package com.virtusa.dispute.controller;

import com.virtusa.dispute.dto.DisputeRequest;
import com.virtusa.dispute.dto.DisputeStatusRequest;
import com.virtusa.dispute.entity.Dispute;
import com.virtusa.dispute.service.DisputeService;
import com.virtusa.dispute.workflow.WorkflowActor;
import jakarta.validation.Valid;
import java.util.Collection;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/disputes")
public class DisputeController {

    private final DisputeService disputeService;

    public DisputeController(DisputeService disputeService) {
        this.disputeService = disputeService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Dispute createDispute(
            @Valid @RequestBody DisputeRequest request,
            Authentication authentication) {
        return disputeService.createDispute(request, authentication.getName());
    }

    @GetMapping
    public List<Dispute> getAllDisputes(Authentication authentication) {
        return hasStaffAccess(authentication)
                ? disputeService.getAllDisputes()
                : disputeService.getDisputesForCustomer(authentication.getName());
    }

    @GetMapping("/{id}")
    public Dispute getDisputeById(@PathVariable Long id, Authentication authentication) {
        return hasStaffAccess(authentication)
                ? disputeService.getDisputeById(id)
                : disputeService.getDisputeByIdForCustomer(id, authentication.getName());
    }

    @PutMapping("/{id}/status")
    public Dispute replaceStatus(
            @PathVariable Long id,
            @Valid @RequestBody DisputeStatusRequest request,
            Authentication authentication) {
        return disputeService.updateStatus(id, request.status(), WorkflowActor.from(authentication));
    }

    @PatchMapping("/{id}/status")
    public Dispute patchStatus(
            @PathVariable Long id,
            @Valid @RequestBody DisputeStatusRequest request,
            Authentication authentication) {
        return disputeService.updateStatus(id, request.status(), WorkflowActor.from(authentication));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDispute(@PathVariable Long id) {
        disputeService.deleteDispute(id);
    }

    @GetMapping("/search")
    public Dispute searchByReferenceNo(
            @RequestParam String referenceNo,
            Authentication authentication) {
        return findByReferenceNo(referenceNo, authentication);
    }

    @GetMapping("/reference/{referenceNo}")
    public Dispute findByReferenceNo(
            @PathVariable String referenceNo,
            Authentication authentication) {
        return hasStaffAccess(authentication)
                ? disputeService.findByReferenceNo(referenceNo)
                : disputeService.findByReferenceNoForCustomer(referenceNo, authentication.getName());
    }

    private boolean hasStaffAccess(Authentication authentication) {
        Collection<? extends GrantedAuthority> authorities = authentication.getAuthorities();
        return authorities.stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(role -> role.equals("ROLE_ANALYST") || role.equals("ROLE_ADMIN"));
    }
}
