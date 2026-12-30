package com.dueping.service;

import com.dueping.dto.common.PageResponse;
import com.dueping.dto.customer.CustomerDetailResponse;
import com.dueping.dto.customer.CustomerRequest;
import com.dueping.dto.customer.CustomerResponse;
import com.dueping.dto.invoice.InvoiceSummaryResponse;
import com.dueping.dto.payment.PaymentResponse;
import com.dueping.entity.Business;
import com.dueping.entity.Customer;
import com.dueping.entity.Invoice;
import com.dueping.entity.Payment;
import com.dueping.entity.enums.ActivityEventType;
import com.dueping.entity.enums.InvoiceStatus;
import com.dueping.exception.ResourceNotFoundException;
import com.dueping.repository.BusinessRepository;
import com.dueping.repository.CustomerRepository;
import com.dueping.repository.InvoiceRepository;
import com.dueping.repository.PaymentRepository;
import com.dueping.util.DateUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final BusinessRepository businessRepository;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final ActivityLogService activityLogService;

    @Transactional(readOnly = true)
    public PageResponse<CustomerResponse> listCustomers(
            Long businessId,
            String search,
            Boolean archived,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(Sort.Direction.DESC, "createdAt"));
        Boolean archivedFilter = archived != null ? archived : Boolean.FALSE;
        Page<Customer> result = customerRepository.searchCustomers(
                businessId,
                archivedFilter,
                search != null ? search.trim() : null,
                pageable
        );
        List<CustomerResponse> content = result.getContent().stream()
                .map(c -> toResponseWithMetrics(businessId, c))
                .toList();
        return PageResponse.<CustomerResponse>builder()
                .content(content)
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .first(result.isFirst())
                .last(result.isLast())
                .build();
    }

    @Transactional
    public CustomerResponse createCustomer(Long businessId, CustomerRequest request) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Business not found"));

        Customer customer = Customer.builder()
                .business(business)
                .fullName(request.getFullName().trim())
                .phone(request.getPhone().trim())
                .email(blankToNull(request.getEmail()))
                .companyName(blankToNull(request.getCompanyName()))
                .billingAddress(blankToNull(request.getBillingAddress()))
                .notes(blankToNull(request.getNotes()))
                .archived(false)
                .build();
        customer = customerRepository.save(customer);

        activityLogService.record(
                business,
                ActivityEventType.CUSTOMER_ADDED,
                "CUSTOMER",
                customer.getId(),
                "Added customer " + customer.getFullName()
        );
        return toResponseWithMetrics(businessId, customer);
    }

    @Transactional(readOnly = true)
    public CustomerDetailResponse getCustomerDetail(Long businessId, Long customerId) {
        Customer customer = customerRepository.findByIdAndBusinessId(customerId, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));

        List<InvoiceSummaryResponse> invoices = invoiceRepository
                .findByBusinessIdAndCustomerIdOrderByInvoiceDateDescIdDesc(businessId, customerId)
                .stream()
                .map(this::toInvoiceSummary)
                .toList();

        List<PaymentResponse> payments = paymentRepository
                .findByBusinessIdAndCustomerIdOrderByPaymentDateDescIdDesc(businessId, customerId)
                .stream()
                .map(this::toPaymentResponse)
                .toList();

        return CustomerDetailResponse.builder()
                .customer(toResponseWithMetrics(businessId, customer))
                .invoices(invoices)
                .payments(payments)
                .build();
    }

    @Transactional
    public CustomerResponse updateCustomer(Long businessId, Long customerId, CustomerRequest request) {
        Customer customer = customerRepository.findByIdAndBusinessId(customerId, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));

        customer.setFullName(request.getFullName().trim());
        customer.setPhone(request.getPhone().trim());
        customer.setEmail(blankToNull(request.getEmail()));
        customer.setCompanyName(blankToNull(request.getCompanyName()));
        customer.setBillingAddress(blankToNull(request.getBillingAddress()));
        customer.setNotes(blankToNull(request.getNotes()));
        customer = customerRepository.save(customer);

        activityLogService.record(
                customer.getBusiness(),
                ActivityEventType.CUSTOMER_UPDATED,
                "CUSTOMER",
                customer.getId(),
                "Updated customer " + customer.getFullName()
        );
        return toResponseWithMetrics(businessId, customer);
    }

    @Transactional
    public void archiveCustomer(Long businessId, Long customerId) {
        Customer customer = customerRepository.findByIdAndBusinessId(customerId, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));

        // Soft-delete to preserve financial history integrity
        customer.setArchived(true);
        customerRepository.save(customer);

        activityLogService.record(
                customer.getBusiness(),
                ActivityEventType.CUSTOMER_ARCHIVED,
                "CUSTOMER",
                customer.getId(),
                "Archived customer " + customer.getFullName()
        );
    }

    private CustomerResponse toResponseWithMetrics(Long businessId, Customer c) {
        long totalInvoices = invoiceRepository.countByBusinessIdAndCustomerIdAndStatusNot(businessId, c.getId(), InvoiceStatus.CANCELLED);
        BigDecimal totalBilled = invoiceRepository.sumBilledByCustomer(businessId, c.getId());
        BigDecimal totalPaid = invoiceRepository.sumPaidByCustomer(businessId, c.getId());
        BigDecimal outstanding = invoiceRepository.sumOutstandingByCustomer(businessId, c.getId());
        return CustomerResponse.builder()
                .id(c.getId())
                .fullName(c.getFullName())
                .phone(c.getPhone())
                .email(c.getEmail())
                .companyName(c.getCompanyName())
                .billingAddress(c.getBillingAddress())
                .notes(c.getNotes())
                .archived(Boolean.TRUE.equals(c.getArchived()))
                .totalInvoices(totalInvoices)
                .totalBilled(totalBilled != null ? totalBilled : BigDecimal.ZERO)
                .totalPaid(totalPaid != null ? totalPaid : BigDecimal.ZERO)
                .outstandingBalance(outstanding != null ? outstanding : BigDecimal.ZERO)
                .createdAt(c.getCreatedAt())
                .updatedAt(c.getUpdatedAt())
                .build();
    }

    private InvoiceSummaryResponse toInvoiceSummary(Invoice inv) {
        return InvoiceSummaryResponse.builder()
                .id(inv.getId())
                .invoiceNumber(inv.getInvoiceNumber())
                .customerId(inv.getCustomer().getId())
                .customerName(inv.getCustomer().getFullName())
                .customerCompany(inv.getCustomer().getCompanyName())
                .customerPhone(inv.getCustomer().getPhone())
                .invoiceDate(inv.getInvoiceDate())
                .dueDate(inv.getDueDate())
                .totalAmount(inv.getTotalAmount())
                .amountPaid(inv.getAmountPaid())
                .outstandingAmount(inv.getOutstandingAmount())
                .status(inv.getStatus())
                .daysOverdue(inv.getOutstandingAmount().compareTo(BigDecimal.ZERO) > 0 ? DateUtils.daysOverdue(inv.getDueDate()) : 0)
                .createdAt(inv.getCreatedAt())
                .build();
    }

    private PaymentResponse toPaymentResponse(Payment p) {
        return PaymentResponse.builder()
                .id(p.getId())
                .invoiceId(p.getInvoice().getId())
                .invoiceNumber(p.getInvoice().getInvoiceNumber())
                .customerId(p.getCustomer().getId())
                .customerName(p.getCustomer().getFullName())
                .amount(p.getAmount())
                .paymentDate(p.getPaymentDate())
                .method(p.getMethod())
                .transactionReference(p.getTransactionReference())
                .notes(p.getNotes())
                .status(p.getStatus())
                .voidReason(p.getVoidReason())
                .voidedAt(p.getVoidedAt())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
