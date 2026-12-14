package com.virtusa.dispute.workflow;

import com.virtusa.dispute.auth.AuthException;
import com.virtusa.dispute.auth.entity.Customer;
import com.virtusa.dispute.auth.repository.CustomerRepository;
import com.virtusa.dispute.dto.DisputeRequest;
import com.virtusa.dispute.entity.Dispute;
import com.virtusa.dispute.entity.DisputeStatus;
import com.virtusa.dispute.exception.DisputeNotFoundException;
import com.virtusa.dispute.exception.DuplicateReferenceException;
import com.virtusa.dispute.repository.DisputeRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.Objects;

/**
 * Workflow orchestration scaffold. It is deliberately not a Spring component;
 * runtime registration waits for approved policy and integration implementations.
 */
@Transactional
public class DisputeWorkflowService {

    private final DisputeRepository disputeRepository;
    private final CustomerRepository customerRepository;
    private final DisputeTransitionPolicy transitionPolicy;
    private final TransactionEligibility transactionEligibility;
    private final DisputeStatusHistory statusHistory;

    public DisputeWorkflowService(
            DisputeRepository disputeRepository,
            CustomerRepository customerRepository,
            DisputeTransitionPolicy transitionPolicy,
            TransactionEligibility transactionEligibility,
            DisputeStatusHistory statusHistory) {
        this.disputeRepository = Objects.requireNonNull(disputeRepository, "disputeRepository");
        this.customerRepository = Objects.requireNonNull(customerRepository, "customerRepository");
        this.transitionPolicy = Objects.requireNonNull(transitionPolicy, "transitionPolicy");
        this.transactionEligibility = Objects.requireNonNull(
                transactionEligibility, "transactionEligibility");
        this.statusHistory = Objects.requireNonNull(statusHistory, "statusHistory");
    }

    public Dispute createDispute(DisputeRequest request, WorkflowActor actor) {
        Objects.requireNonNull(request, "request");
        Objects.requireNonNull(actor, "actor");

        if (disputeRepository.existsByReferenceNo(request.referenceNo())) {
            throw new DuplicateReferenceException();
        }

        Customer customer = customerRepository.findByAppUser_EmailIgnoreCase(actor.email())
                .orElseThrow(() -> new AuthException(
                        "Customer profile is not linked to this account",
                        HttpStatus.FORBIDDEN));
        transactionEligibility.validate(request, actor);

        Dispute dispute = new Dispute(
                request.referenceNo(),
                customer.getFullName(),
                request.transactionId(),
                request.amount(),
                request.reason(),
                customer);

        Dispute saved;
        try {
            saved = disputeRepository.saveAndFlush(dispute);
        } catch (DataIntegrityViolationException exception) {
            if (isUniqueConstraintViolation(exception)) {
                throw new DuplicateReferenceException();
            }
            throw exception;
        }
        statusHistory.recordCreated(saved, actor);
        return saved;
    }

    public Dispute transitionStatus(
            Long disputeId,
            DisputeStatus requestedStatus,
            WorkflowActor actor) {
        Objects.requireNonNull(disputeId, "disputeId");
        Objects.requireNonNull(requestedStatus, "requestedStatus");
        Objects.requireNonNull(actor, "actor");

        Dispute dispute = disputeRepository.findById(disputeId)
                .orElseThrow(() -> new DisputeNotFoundException(disputeId.toString()));
        DisputeStatus previousStatus = dispute.getStatus();

        transitionPolicy.validateTransition(previousStatus, requestedStatus, actor);
        dispute.updateStatus(requestedStatus);
        Dispute saved = disputeRepository.saveAndFlush(dispute);
        statusHistory.recordStatusChange(saved, previousStatus, requestedStatus, actor);
        return saved;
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
