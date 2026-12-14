package com.virtusa.dispute.service;

import com.virtusa.dispute.auth.AuthException;
import com.virtusa.dispute.auth.entity.Customer;
import com.virtusa.dispute.auth.repository.CustomerRepository;
import com.virtusa.dispute.dto.DisputeRequest;
import com.virtusa.dispute.entity.Dispute;
import com.virtusa.dispute.entity.DisputeStatus;
import com.virtusa.dispute.exception.DuplicateReferenceException;
import com.virtusa.dispute.exception.DisputeNotFoundException;
import com.virtusa.dispute.repository.DisputeRepository;
import com.virtusa.dispute.workflow.WorkflowActor;
import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.List;

@Service
@Transactional
public class DisputeService {

    private final DisputeRepository disputeRepository;
    private final CustomerRepository customerRepository;

    public DisputeService(
            DisputeRepository disputeRepository,
            CustomerRepository customerRepository) {
        this.disputeRepository = disputeRepository;
        this.customerRepository = customerRepository;
    }

    public Dispute createDispute(DisputeRequest request, String customerEmail) {
        if (disputeRepository.existsByReferenceNo(request.referenceNo())) {
            throw new DuplicateReferenceException();
        }

        Customer customer = customerRepository.findByAppUser_EmailIgnoreCase(customerEmail)
                .orElseThrow(() -> new AuthException(
                        "Customer profile is not linked to this account",
                        HttpStatus.FORBIDDEN));
        Dispute dispute = new Dispute(
                request.referenceNo(), customer.getFullName(),
                request.transactionId(),
                request.amount(),
                request.reason(),
                customer);
        try {
            return disputeRepository.saveAndFlush(dispute);
        } catch (DataIntegrityViolationException exception) {
            if (isUniqueConstraintViolation(exception)) {
                throw new DuplicateReferenceException();
            }
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<Dispute> getAllDisputes() {
        return disputeRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Dispute> getDisputesForCustomer(String email) {
        return disputeRepository.findAllByCustomer_AppUser_EmailIgnoreCase(email);
    }

    @Transactional(readOnly = true)
    public Dispute getDisputeById(Long id) {
        return disputeRepository.findById(id)
                .orElseThrow(() -> new DisputeNotFoundException(id.toString()));
    }

    @Transactional(readOnly = true)
    public Dispute getDisputeByIdForCustomer(Long id, String email) {
        return disputeRepository.findByIdAndCustomer_AppUser_EmailIgnoreCase(id, email)
                .orElseThrow(() -> new DisputeNotFoundException(id.toString()));
    }

    public Dispute updateStatus(Long id, DisputeStatus status, WorkflowActor actor) {
        if (actor == null
                || (!actor.hasAuthority("ROLE_ANALYST") && !actor.hasAuthority("ROLE_ADMIN"))) {
            throw new AuthException(
                    "Only analysts or administrators may update dispute status",
                    HttpStatus.FORBIDDEN);
        }

        Dispute dispute = getDisputeById(id);
        dispute.updateStatus(status);
        return disputeRepository.save(dispute);
    }

    public void deleteDispute(Long id) {
        Dispute dispute = getDisputeById(id);
        disputeRepository.delete(dispute);
    }

    @Transactional(readOnly = true)
    public Dispute findByReferenceNo(String referenceNo) {
        return disputeRepository.findByReferenceNo(referenceNo)
                .orElseThrow(() -> new DisputeNotFoundException(referenceNo));
    }

    @Transactional(readOnly = true)
    public Dispute findByReferenceNoForCustomer(String referenceNo, String email) {
        return disputeRepository.findByReferenceNoAndCustomer_AppUser_EmailIgnoreCase(
                        referenceNo, email)
                .orElseThrow(() -> new DisputeNotFoundException(referenceNo));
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
