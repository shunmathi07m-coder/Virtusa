package com.virtusa.dispute.service;

import com.virtusa.dispute.auth.AuthException;
import com.virtusa.dispute.auth.entity.AppUser;
import com.virtusa.dispute.auth.entity.Customer;
import com.virtusa.dispute.auth.repository.CustomerRepository;
import com.virtusa.dispute.dto.DisputeRequest;
import com.virtusa.dispute.entity.Dispute;
import com.virtusa.dispute.entity.DisputeStatus;
import com.virtusa.dispute.exception.DuplicateReferenceException;
import com.virtusa.dispute.exception.DisputeNotFoundException;
import com.virtusa.dispute.repository.DisputeRepository;
import com.virtusa.dispute.workflow.WorkflowActor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DisputeServiceTest {

    @Mock
    private DisputeRepository disputeRepository;

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private DisputeService disputeService;

    @Test
    void createDisputeSavesNewDispute() {
        DisputeRequest request = new DisputeRequest(
                "REF-101", "Untrusted name", "TX-101", new BigDecimal("25.00"), "Duplicate charge");
        Customer customer = customer();
        when(customerRepository.findByAppUser_EmailIgnoreCase("customer@example.test"))
                .thenReturn(Optional.of(customer));
        when(disputeRepository.existsByReferenceNo("REF-101")).thenReturn(false);
        when(disputeRepository.saveAndFlush(any(Dispute.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Dispute created = disputeService.createDispute(request, "customer@example.test");

        assertEquals("REF-101", created.getReferenceNo());
        assertEquals(DisputeStatus.OPEN, created.getStatus());
        assertEquals("Verified Customer", created.getCustomerName());
        assertSame(customer, created.getCustomer());
        verify(disputeRepository).saveAndFlush(any(Dispute.class));
    }

    @Test
    void createDisputeRejectsExistingReferenceBeforeSaving() {
        DisputeRequest request = new DisputeRequest(
                "REF-100", "Customer", "TX-101", new BigDecimal("25.00"), "Duplicate charge");
        when(disputeRepository.existsByReferenceNo("REF-100")).thenReturn(true);

        assertThrows(DuplicateReferenceException.class,
                () -> disputeService.createDispute(request, "customer@example.test"));

        verify(disputeRepository, never()).saveAndFlush(any(Dispute.class));
    }

    @Test
    void createDisputeTranslatesDatabaseUniqueViolation() {
        DisputeRequest request = new DisputeRequest(
                "REF-100", "Customer", "TX-101", new BigDecimal("25.00"), "Duplicate charge");
        when(customerRepository.findByAppUser_EmailIgnoreCase("customer@example.test"))
                .thenReturn(Optional.of(customer()));
        when(disputeRepository.existsByReferenceNo("REF-100")).thenReturn(false);
        when(disputeRepository.saveAndFlush(any(Dispute.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "database detail", new SQLException("database detail", "23505")));

        assertThrows(DuplicateReferenceException.class,
                () -> disputeService.createDispute(request, "customer@example.test"));
    }

    @Test
    void createDisputeRethrowsNonUniqueDatabaseConstraintViolation() {
        DisputeRequest request = new DisputeRequest(
                "REF-100", "Customer", "TX-101", new BigDecimal("25.00"), "Duplicate charge");
        DataIntegrityViolationException violation = new DataIntegrityViolationException(
                "database detail", new SQLException("database detail", "23502"));
        when(customerRepository.findByAppUser_EmailIgnoreCase("customer@example.test"))
                .thenReturn(Optional.of(customer()));
        when(disputeRepository.existsByReferenceNo("REF-100")).thenReturn(false);
        when(disputeRepository.saveAndFlush(any(Dispute.class))).thenThrow(violation);

        assertSame(violation, assertThrows(
                DataIntegrityViolationException.class,
                () -> disputeService.createDispute(request, "customer@example.test")));
    }

    @Test
    void createDisputeRejectsAnAccountWithoutLinkedCustomer() {
        DisputeRequest request = new DisputeRequest(
                "REF-101", "Customer", "TX-101", new BigDecimal("25.00"), "Reason");
        when(disputeRepository.existsByReferenceNo("REF-101")).thenReturn(false);
        when(customerRepository.findByAppUser_EmailIgnoreCase("customer@example.test"))
                .thenReturn(Optional.empty());

        assertThrows(com.virtusa.dispute.auth.AuthException.class,
                () -> disputeService.createDispute(request, "customer@example.test"));

        verify(disputeRepository, never()).saveAndFlush(any(Dispute.class));
    }

    @Test
    void updateStatusChangesAndSavesDispute() {
        Dispute dispute = new Dispute(
                "REF-100", "Customer", "TX-100", new BigDecimal("25.00"), "Duplicate charge");
        when(disputeRepository.findById(1L)).thenReturn(Optional.of(dispute));
        when(disputeRepository.save(dispute)).thenReturn(dispute);

        Dispute updated = disputeService.updateStatus(
                1L, DisputeStatus.UNDER_REVIEW, analystActor());

        assertEquals(DisputeStatus.UNDER_REVIEW, updated.getStatus());
        verify(disputeRepository).save(dispute);
    }

    @Test
    void updateStatusThrowsWhenDisputeIsMissing() {
        when(disputeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(DisputeNotFoundException.class,
                () -> disputeService.updateStatus(99L, DisputeStatus.RESOLVED, analystActor()));

        verify(disputeRepository, never()).save(any(Dispute.class));
    }

    @Test
    void updateStatusRejectsCustomerBeforeLoadingDispute() {
        AuthException exception = assertThrows(
                AuthException.class,
                () -> disputeService.updateStatus(
                        1L,
                        DisputeStatus.UNDER_REVIEW,
                        new WorkflowActor("customer@example.test", Set.of("ROLE_CUSTOMER"))));

        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verify(disputeRepository, never()).findById(1L);
        verify(disputeRepository, never()).save(any(Dispute.class));
    }

    @Test
    void updateStatusAllowsAdministratorActor() {
        Dispute dispute = new Dispute(
                "REF-100", "Customer", "TX-100", new BigDecimal("25.00"), "Duplicate charge");
        WorkflowActor admin = new WorkflowActor(
                "admin@example.test", Set.of("ROLE_ADMIN"));
        when(disputeRepository.findById(1L)).thenReturn(Optional.of(dispute));
        when(disputeRepository.save(dispute)).thenReturn(dispute);

        Dispute updated = disputeService.updateStatus(1L, DisputeStatus.RESOLVED, admin);

        assertEquals(DisputeStatus.RESOLVED, updated.getStatus());
        verify(disputeRepository).save(dispute);
    }

    @Test
    void getAllDisputesReturnsRepositoryResults() {
        List<Dispute> disputes = List.of(new Dispute(
                "REF-100", "Customer", "TX-100", new BigDecimal("25.00"), "Reason"));
        when(disputeRepository.findAll()).thenReturn(disputes);

        assertEquals(disputes, disputeService.getAllDisputes());
    }

    @Test
    void getsOnlyDisputesBelongingToCustomer() {
        List<Dispute> disputes = List.of(new Dispute(
                "REF-100", "Customer", "TX-100", new BigDecimal("25.00"), "Reason"));
        when(disputeRepository.findAllByCustomer_AppUser_EmailIgnoreCase("customer@example.test"))
                .thenReturn(disputes);

        assertEquals(disputes, disputeService.getDisputesForCustomer("customer@example.test"));
    }

    @Test
    void getDisputeByIdReturnsExistingDispute() {
        Dispute dispute = new Dispute(
                "REF-100", "Customer", "TX-100", new BigDecimal("25.00"), "Reason");
        when(disputeRepository.findById(1L)).thenReturn(Optional.of(dispute));

        assertEquals(dispute, disputeService.getDisputeById(1L));
    }

    @Test
    void getDisputeByIdThrowsWhenMissing() {
        when(disputeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(DisputeNotFoundException.class, () -> disputeService.getDisputeById(99L));
    }

    @Test
    void getDisputeByIdForCustomerDoesNotReturnAnotherCustomersDispute() {
        when(disputeRepository.findByIdAndCustomer_AppUser_EmailIgnoreCase(
                1L, "other@example.test")).thenReturn(Optional.empty());

        assertThrows(
                DisputeNotFoundException.class,
                () -> disputeService.getDisputeByIdForCustomer(1L, "other@example.test"));

        verify(disputeRepository).findByIdAndCustomer_AppUser_EmailIgnoreCase(
                1L, "other@example.test");
    }

    @Test
    void deleteDisputeDeletesExistingDispute() {
        Dispute dispute = new Dispute(
                "REF-100", "Customer", "TX-100", new BigDecimal("25.00"), "Reason");
        when(disputeRepository.findById(1L)).thenReturn(Optional.of(dispute));

        disputeService.deleteDispute(1L);

        verify(disputeRepository).delete(dispute);
    }

    @Test
    void deleteDisputeThrowsWhenMissing() {
        when(disputeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(DisputeNotFoundException.class, () -> disputeService.deleteDispute(99L));

        verify(disputeRepository, never()).delete(any(Dispute.class));
    }

    @Test
    void findByReferenceNoReturnsExistingDispute() {
        Dispute dispute = new Dispute(
                "REF-100", "Customer", "TX-100", new BigDecimal("25.00"), "Reason");
        when(disputeRepository.findByReferenceNo("REF-100")).thenReturn(Optional.of(dispute));

        assertEquals(dispute, disputeService.findByReferenceNo("REF-100"));
    }

    @Test
    void findByReferenceNoThrowsWhenMissing() {
        when(disputeRepository.findByReferenceNo("REF-404")).thenReturn(Optional.empty());

        assertThrows(DisputeNotFoundException.class,
                () -> disputeService.findByReferenceNo("REF-404"));
    }

    @Test
    void findByReferenceNoForCustomerDoesNotReturnAnotherCustomersDispute() {
        when(disputeRepository.findByReferenceNoAndCustomer_AppUser_EmailIgnoreCase(
                "REF-100", "other@example.test")).thenReturn(Optional.empty());

        assertThrows(
                DisputeNotFoundException.class,
                () -> disputeService.findByReferenceNoForCustomer(
                        "REF-100", "other@example.test"));

        verify(disputeRepository).findByReferenceNoAndCustomer_AppUser_EmailIgnoreCase(
                "REF-100", "other@example.test");
    }

    private static Customer customer() {
        AppUser user = new AppUser("customer", "customer@example.test", "bcrypt-hash");
        return new Customer("CUST-1", "Verified Customer", "customer@example.test",
                null, null, null, user);
    }

    private static WorkflowActor analystActor() {
        return new WorkflowActor("analyst@example.test", Set.of("ROLE_ANALYST"));
    }
}
