package com.virtusa.dispute.repository;

import com.virtusa.dispute.entity.Dispute;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DisputeRepository extends JpaRepository<Dispute, Long> {

    Optional<Dispute> findByReferenceNo(String referenceNo);

    Optional<Dispute> findByReferenceNoAndCustomer_AppUser_EmailIgnoreCase(
            String referenceNo, String email);

    List<Dispute> findAllByCustomer_AppUser_EmailIgnoreCase(String email);

    Optional<Dispute> findByIdAndCustomer_AppUser_EmailIgnoreCase(Long id, String email);

    boolean existsByReferenceNo(String referenceNo);
}
