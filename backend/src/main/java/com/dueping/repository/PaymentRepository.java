package com.dueping.repository;

import com.dueping.entity.Payment;
import com.dueping.entity.enums.PaymentMethod;
import com.dueping.entity.enums.PaymentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @EntityGraph(attributePaths = {"invoice", "customer"})
    Optional<Payment> findWithDetailsByIdAndBusinessId(Long id, Long businessId);

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0) FROM Payment p
            WHERE p.invoice.id = :invoiceId
              AND p.status = com.dueping.entity.enums.PaymentStatus.COMPLETED
            """)
    BigDecimal sumCompletedByInvoiceId(@Param("invoiceId") Long invoiceId);

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0) FROM Payment p
            WHERE p.business.id = :businessId
              AND p.status = com.dueping.entity.enums.PaymentStatus.COMPLETED
            """)
    BigDecimal sumTotalRevenueByBusinessId(@Param("businessId") Long businessId);

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0) FROM Payment p
            WHERE p.business.id = :businessId
              AND p.status = com.dueping.entity.enums.PaymentStatus.COMPLETED
              AND p.paymentDate BETWEEN :startDate AND :endDate
            """)
    BigDecimal sumRevenueByBusinessIdAndDateRange(
            @Param("businessId") Long businessId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @EntityGraph(attributePaths = {"invoice", "customer"})
    @Query("""
            SELECT p FROM Payment p
            WHERE p.business.id = :businessId
              AND (:invoiceId IS NULL OR p.invoice.id = :invoiceId)
              AND (:customerId IS NULL OR p.customer.id = :customerId)
              AND (:method IS NULL OR p.method = :method)
              AND (:status IS NULL OR p.status = :status)
              AND (:startDate IS NULL OR p.paymentDate >= :startDate)
              AND (:endDate IS NULL OR p.paymentDate <= :endDate)
              AND (
                    :search IS NULL OR :search = ''
                    OR LOWER(p.invoice.invoiceNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(p.customer.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(COALESCE(p.transactionReference, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                  )
            """)
    Page<Payment> searchPayments(
            @Param("businessId") Long businessId,
            @Param("invoiceId") Long invoiceId,
            @Param("customerId") Long customerId,
            @Param("method") PaymentMethod method,
            @Param("status") PaymentStatus status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("search") String search,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"invoice", "customer"})
    @Query("""
            SELECT p FROM Payment p
            WHERE p.business.id = :businessId
              AND p.status = com.dueping.entity.enums.PaymentStatus.COMPLETED
              AND p.paymentDate BETWEEN :startDate AND :endDate
            ORDER BY p.paymentDate ASC, p.id ASC
            """)
    List<Payment> findCompletedInDateRange(
            @Param("businessId") Long businessId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @EntityGraph(attributePaths = {"invoice", "customer"})
    List<Payment> findByBusinessIdAndInvoiceIdOrderByPaymentDateDescIdDesc(Long businessId, Long invoiceId);

    @EntityGraph(attributePaths = {"invoice", "customer"})
    List<Payment> findByBusinessIdAndCustomerIdOrderByPaymentDateDescIdDesc(Long businessId, Long customerId);
}
