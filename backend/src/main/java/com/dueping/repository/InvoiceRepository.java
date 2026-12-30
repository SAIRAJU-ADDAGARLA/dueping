package com.dueping.repository;

import com.dueping.entity.Invoice;
import com.dueping.entity.enums.InvoiceStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    @EntityGraph(attributePaths = {"customer", "items"})
    Optional<Invoice> findWithDetailsByIdAndBusinessId(Long id, Long businessId);

    Optional<Invoice> findByIdAndBusinessId(Long id, Long businessId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Invoice i WHERE i.id = :id AND i.business.id = :businessId")
    Optional<Invoice> findByIdAndBusinessIdForUpdate(@Param("id") Long id, @Param("businessId") Long businessId);

    boolean existsByBusinessIdAndInvoiceNumberIgnoreCase(Long businessId, String invoiceNumber);

    boolean existsByBusinessIdAndInvoiceNumberIgnoreCaseAndIdNot(Long businessId, String invoiceNumber, Long id);

    @Query("SELECT COUNT(i) FROM Invoice i WHERE i.business.id = :businessId AND i.status <> com.dueping.entity.enums.InvoiceStatus.CANCELLED")
    long countActiveByBusinessId(@Param("businessId") Long businessId);

    @Query("SELECT COUNT(i) FROM Invoice i WHERE i.business.id = :businessId AND i.status = :status")
    long countByBusinessIdAndStatus(@Param("businessId") Long businessId, @Param("status") InvoiceStatus status);

    @Query("""
            SELECT COUNT(i) FROM Invoice i
            WHERE i.business.id = :businessId
              AND i.status <> com.dueping.entity.enums.InvoiceStatus.CANCELLED
              AND i.createdAt >= :start
              AND i.createdAt < :end
            """)
    long countCreatedInPeriod(
            @Param("businessId") Long businessId,
            @Param("start") Instant start,
            @Param("end") Instant end
    );

    @Query("""
            SELECT COALESCE(SUM(i.outstandingAmount), 0) FROM Invoice i
            WHERE i.business.id = :businessId
              AND i.status IN (
                  com.dueping.entity.enums.InvoiceStatus.UNPAID,
                  com.dueping.entity.enums.InvoiceStatus.PARTIALLY_PAID,
                  com.dueping.entity.enums.InvoiceStatus.OVERDUE
              )
            """)
    BigDecimal sumPendingAmountByBusinessId(@Param("businessId") Long businessId);

    @Query("""
            SELECT COUNT(i) FROM Invoice i
            WHERE i.business.id = :businessId
              AND i.status IN (
                  com.dueping.entity.enums.InvoiceStatus.UNPAID,
                  com.dueping.entity.enums.InvoiceStatus.PARTIALLY_PAID,
                  com.dueping.entity.enums.InvoiceStatus.OVERDUE
              )
              AND i.dueDate < :today
              AND i.outstandingAmount > 0
            """)
    long countOverdueByBusinessId(@Param("businessId") Long businessId, @Param("today") LocalDate today);

    @Query("""
            SELECT COALESCE(SUM(i.totalAmount), 0) FROM Invoice i
            WHERE i.business.id = :businessId
              AND i.customer.id = :customerId
              AND i.status NOT IN (
                  com.dueping.entity.enums.InvoiceStatus.DRAFT,
                  com.dueping.entity.enums.InvoiceStatus.CANCELLED
              )
            """)
    BigDecimal sumBilledByCustomer(@Param("businessId") Long businessId, @Param("customerId") Long customerId);

    @Query("""
            SELECT COALESCE(SUM(i.amountPaid), 0) FROM Invoice i
            WHERE i.business.id = :businessId
              AND i.customer.id = :customerId
              AND i.status NOT IN (
                  com.dueping.entity.enums.InvoiceStatus.DRAFT,
                  com.dueping.entity.enums.InvoiceStatus.CANCELLED
              )
            """)
    BigDecimal sumPaidByCustomer(@Param("businessId") Long businessId, @Param("customerId") Long customerId);

    @Query("""
            SELECT COALESCE(SUM(i.outstandingAmount), 0) FROM Invoice i
            WHERE i.business.id = :businessId
              AND i.customer.id = :customerId
              AND i.status IN (
                  com.dueping.entity.enums.InvoiceStatus.UNPAID,
                  com.dueping.entity.enums.InvoiceStatus.PARTIALLY_PAID,
                  com.dueping.entity.enums.InvoiceStatus.OVERDUE
              )
            """)
    BigDecimal sumOutstandingByCustomer(@Param("businessId") Long businessId, @Param("customerId") Long customerId);

    long countByBusinessIdAndCustomerIdAndStatusNot(Long businessId, Long customerId, InvoiceStatus excludedStatus);

    @EntityGraph(attributePaths = {"customer"})
    @Query("""
            SELECT i FROM Invoice i
            WHERE i.business.id = :businessId
              AND (:customerId IS NULL OR i.customer.id = :customerId)
              AND (:status IS NULL OR i.status = :status)
              AND (:startDate IS NULL OR i.invoiceDate >= :startDate)
              AND (:endDate IS NULL OR i.invoiceDate <= :endDate)
              AND (
                    :search IS NULL OR :search = ''
                    OR LOWER(i.invoiceNumber) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(i.customer.fullName) LIKE LOWER(CONCAT('%', :search, '%'))
                    OR LOWER(COALESCE(i.customer.companyName, '')) LIKE LOWER(CONCAT('%', :search, '%'))
                  )
            """)
    Page<Invoice> searchInvoices(
            @Param("businessId") Long businessId,
            @Param("customerId") Long customerId,
            @Param("status") InvoiceStatus status,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate,
            @Param("search") String search,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"customer"})
    List<Invoice> findTop10ByBusinessIdOrderByCreatedAtDesc(Long businessId);

    @EntityGraph(attributePaths = {"customer"})
    @Query("""
            SELECT i FROM Invoice i
            WHERE i.business.id = :businessId
              AND i.status IN :statuses
              AND i.outstandingAmount > 0
            ORDER BY i.dueDate ASC, i.id ASC
            """)
    List<Invoice> findPendingInvoices(
            @Param("businessId") Long businessId,
            @Param("statuses") Collection<InvoiceStatus> statuses,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"customer"})
    @Query("""
            SELECT i FROM Invoice i
            WHERE i.business.id = :businessId
              AND i.status IN (
                  com.dueping.entity.enums.InvoiceStatus.UNPAID,
                  com.dueping.entity.enums.InvoiceStatus.PARTIALLY_PAID,
                  com.dueping.entity.enums.InvoiceStatus.OVERDUE
              )
              AND i.outstandingAmount > 0
              AND i.dueDate < :today
            ORDER BY i.dueDate ASC
            """)
    List<Invoice> findOverdueInvoices(@Param("businessId") Long businessId, @Param("today") LocalDate today);

    @EntityGraph(attributePaths = {"customer"})
    @Query("""
            SELECT i FROM Invoice i
            WHERE i.business.id = :businessId
              AND i.invoiceDate BETWEEN :startDate AND :endDate
            ORDER BY i.invoiceDate DESC, i.id DESC
            """)
    List<Invoice> findByBusinessIdAndDateRange(
            @Param("businessId") Long businessId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );

    @EntityGraph(attributePaths = {"customer"})
    List<Invoice> findByBusinessIdAndCustomerIdOrderByInvoiceDateDescIdDesc(Long businessId, Long customerId);

    @Query("""
            SELECT i FROM Invoice i
            WHERE i.business.id = :businessId
              AND i.status IN (
                  com.dueping.entity.enums.InvoiceStatus.UNPAID,
                  com.dueping.entity.enums.InvoiceStatus.PARTIALLY_PAID
              )
              AND i.dueDate < :today
              AND i.outstandingAmount > 0
            """)
    List<Invoice> findNewlyOverdueByBusinessId(@Param("businessId") Long businessId, @Param("today") LocalDate today);
}
