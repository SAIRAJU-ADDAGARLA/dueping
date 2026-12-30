package com.dueping.controller;

import com.dueping.dto.settings.BusinessSettingsRequest;
import com.dueping.dto.settings.BusinessSettingsResponse;
import com.dueping.security.SecurityUtils;
import com.dueping.service.SettingsService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/settings")
@RequiredArgsConstructor
public class SettingsController {

    private final SettingsService settingsService;

    @GetMapping("/business")
    public ResponseEntity<BusinessSettingsResponse> getBusinessSettings() {
        return ResponseEntity.ok(settingsService.getBusinessSettings(SecurityUtils.currentBusinessId()));
    }

    @PutMapping("/business")
    public ResponseEntity<BusinessSettingsResponse> updateBusinessSettings(
            @Valid @RequestBody BusinessSettingsRequest request
    ) {
        return ResponseEntity.ok(settingsService.updateBusinessSettings(SecurityUtils.currentBusinessId(), request));
    }
}
