package com.dueping.service;

import com.dueping.dto.settings.BusinessSettingsRequest;
import com.dueping.dto.settings.BusinessSettingsResponse;
import com.dueping.entity.Business;
import com.dueping.entity.enums.ActivityEventType;
import com.dueping.exception.ResourceNotFoundException;
import com.dueping.repository.BusinessRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SettingsService {

    private final BusinessRepository businessRepository;
    private final ActivityLogService activityLogService;

    @Transactional(readOnly = true)
    public BusinessSettingsResponse getBusinessSettings(Long businessId) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Business not found"));
        return toResponse(business);
    }

    @Transactional
    public BusinessSettingsResponse updateBusinessSettings(Long businessId, BusinessSettingsRequest request) {
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Business not found"));

        business.setName(request.getName().trim());
        business.setOwnerName(request.getOwnerName().trim());
        business.setEmail(blankToNull(request.getEmail()));
        business.setPhone(blankToNull(request.getPhone()));
        business.setAddress(blankToNull(request.getAddress()));
        business.setWebsite(blankToNull(request.getWebsite()));
        business.setLogoUrl(blankToNull(request.getLogoUrl()));
        business.setInvoicePrefix(request.getInvoicePrefix().trim().toUpperCase());
        business.setDefaultPaymentTerms(blankToNull(request.getDefaultPaymentTerms()));
        business.setCurrency(request.getCurrency().trim().toUpperCase());
        business.setCurrencySymbol(resolveCurrencySymbol(request.getCurrency(), request.getCurrencySymbol()));
        business.setInvoiceFooterMessage(blankToNull(request.getInvoiceFooterMessage()));
        business.setGstNumber(blankToNull(request.getGstNumber()));
        business.setPaymentInstructions(blankToNull(request.getPaymentInstructions()));

        business = businessRepository.save(business);

        activityLogService.record(
                business,
                ActivityEventType.SETTINGS_UPDATED,
                "BUSINESS",
                business.getId(),
                "Updated business settings for " + business.getName()
        );

        return toResponse(business);
    }

    private String resolveCurrencySymbol(String currency, String requestedSymbol) {
        if (requestedSymbol != null && !requestedSymbol.isBlank()) {
            return requestedSymbol.trim();
        }
        if ("USD".equalsIgnoreCase(currency)) {
            return "$";
        }
        if ("EUR".equalsIgnoreCase(currency)) {
            return "€";
        }
        if ("GBP".equalsIgnoreCase(currency)) {
            return "£";
        }
        return "₹";
    }

    private BusinessSettingsResponse toResponse(Business b) {
        return BusinessSettingsResponse.builder()
                .id(b.getId())
                .name(b.getName())
                .ownerName(b.getOwnerName())
                .email(b.getEmail())
                .phone(b.getPhone())
                .address(b.getAddress())
                .website(b.getWebsite())
                .logoUrl(b.getLogoUrl())
                .invoicePrefix(b.getInvoicePrefix())
                .nextInvoiceSeq(b.getNextInvoiceSeq())
                .defaultPaymentTerms(b.getDefaultPaymentTerms())
                .currency(b.getCurrency())
                .currencySymbol(b.getCurrencySymbol())
                .invoiceFooterMessage(b.getInvoiceFooterMessage())
                .gstNumber(b.getGstNumber())
                .paymentInstructions(b.getPaymentInstructions())
                .build();
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
