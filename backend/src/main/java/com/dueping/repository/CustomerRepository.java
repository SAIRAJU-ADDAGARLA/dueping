package com.dueping.repository;

import com.dueping.entity.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByIdAndBusinessId(Long id, Long businessId);

    long countByBusinessIdAndArchivedFalse(Long businessId);

    @Query("""
            SELECT c FROM Customer c
            WHERE c.business.id = :businessId
              AND (:archived IS NULL OR c.archived = :archived)
              AND (
                    :search IS NULL OR :search = ''
                    OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(COALESCE(c.phone, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(COALESCE(c.email, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(COALESCE(c.companyName, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                  )
            """)
    Page<Customer> searchCustomers(
            @Param("businessId") Long businessId,
            @Param("archived") Boolean archived,
            @Param("search") String search,
            Pageable pageable
    );
}
