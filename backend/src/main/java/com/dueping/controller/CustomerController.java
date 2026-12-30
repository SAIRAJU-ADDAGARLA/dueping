package com.dueping.controller;

import com.dueping.dto.common.ApiMessageResponse;
import com.dueping.dto.common.PageResponse;
import com.dueping.dto.customer.CustomerDetailResponse;
import com.dueping.dto.customer.CustomerRequest;
import com.dueping.dto.customer.CustomerResponse;
import com.dueping.security.SecurityUtils;
import com.dueping.service.CustomerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
public class CustomerController {

    private final CustomerService customerService;

    @GetMapping
    public ResponseEntity<PageResponse<CustomerResponse>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false, defaultValue = "false") Boolean archived,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(customerService.listCustomers(
                SecurityUtils.currentBusinessId(), search, archived, page, size
        ));
    }

    @PostMapping
    public ResponseEntity<CustomerResponse> create(@Valid @RequestBody CustomerRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(customerService.createCustomer(SecurityUtils.currentBusinessId(), request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CustomerDetailResponse> get(@PathVariable Long id) {
        return ResponseEntity.ok(customerService.getCustomerDetail(SecurityUtils.currentBusinessId(), id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CustomerResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody CustomerRequest request
    ) {
        return ResponseEntity.ok(customerService.updateCustomer(SecurityUtils.currentBusinessId(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiMessageResponse> archive(@PathVariable Long id) {
        customerService.archiveCustomer(SecurityUtils.currentBusinessId(), id);
        return ResponseEntity.ok(new ApiMessageResponse("Customer archived successfully"));
    }
}
