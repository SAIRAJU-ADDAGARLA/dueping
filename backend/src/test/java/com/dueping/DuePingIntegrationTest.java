package com.dueping;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DuePingIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String registerAndGetToken(String email, String businessName) throws Exception {
        Map<String, Object> body = Map.of(
                "fullName", "Owner " + businessName,
                "businessName", businessName,
                "email", email,
                "phone", "9876543210",
                "password", "SecurePass123",
                "confirmPassword", "SecurePass123"
        );
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.businessName").value(businessName))
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }

    private Long createCustomer(String token, String name, String phone) throws Exception {
        Map<String, Object> body = Map.of(
                "fullName", name,
                "phone", phone,
                "email", "customer@example.com"
        );
        MvcResult result = mockMvc.perform(post("/api/customers")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void fullWorkflowPaymentTrackingReminderPdfAndTenantIsolation() throws Exception {
        // Unauthorized request blocked
        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isUnauthorized());

        // Business A & Business B
        String tokenA = registerAndGetToken("biz-a@test.in", "Alpha Services");
        String tokenB = registerAndGetToken("biz-b@test.in", "Beta Electric");

        // Duplicate email blocked
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Dup",
                                "businessName", "Dup Biz",
                                "email", "biz-a@test.in",
                                "phone", "9999999999",
                                "password", "SecurePass123",
                                "confirmPassword", "SecurePass123"
                        ))))
                .andExpect(status().isConflict());

        // Create customer in Business A
        Long custA = createCustomer(tokenA, "Ravi Kumar", "9876500001");

        // Create ₹5,000 invoice in Business A
        LocalDate today = LocalDate.now();
        MvcResult invRes = mockMvc.perform(post("/api/invoices")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "customerId", custA,
                                "invoiceDate", today.toString(),
                                "dueDate", today.plusDays(10).toString(),
                                "taxPercent", 0,
                                "discountAmount", 0,
                                "items", new Object[]{
                                        Map.of("description", "AC Installation", "quantity", 1, "unitPrice", 5000)
                                }
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(5000.0))
                .andExpect(jsonPath("$.outstandingAmount").value(5000.0))
                .andExpect(jsonPath("$.status").value("UNPAID"))
                .andReturn();
        Long invoiceIdA = objectMapper.readTree(invRes.getResponse().getContentAsString()).get("id").asLong();

        // Tenant Isolation: Business B cannot access Business A's customer, invoice, or PDF
        mockMvc.perform(get("/api/customers/" + custA)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/invoices/" + invoiceIdA)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/invoices/" + invoiceIdA + "/pdf")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "invoiceId", invoiceIdA,
                                "amount", 1000,
                                "paymentDate", today.toString(),
                                "method", "CASH"
                        ))))
                .andExpect(status().isNotFound());

        // Download PDF works for owner
        MvcResult pdfRes = mockMvc.perform(get("/api/invoices/" + invoiceIdA + "/pdf")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("application/pdf")))
                .andReturn();
        assertTrue(pdfRes.getResponse().getContentAsByteArray().length > 500);

        // Partial payment ₹2,000 -> ₹3,000 remaining, PARTIALLY_PAID
        mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "invoiceId", invoiceIdA,
                                "amount", 2000,
                                "paymentDate", today.toString(),
                                "method", "UPI",
                                "transactionReference", "UPI123456"
                        ))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/invoices/" + invoiceIdA)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amountPaid").value(2000.0))
                .andExpect(jsonPath("$.outstandingAmount").value(3000.0))
                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"));

        // Overpayment rejected (trying ₹3,500 when only ₹3,000 remains)
        mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "invoiceId", invoiceIdA,
                                "amount", 3500,
                                "paymentDate", today.toString(),
                                "method", "CASH"
                        ))))
                .andExpect(status().isBadRequest());

        // WhatsApp reminder logs INITIATED with click-to-chat URL
        mockMvc.perform(post("/api/invoices/" + invoiceIdA + "/reminder")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INITIATED"))
                .andExpect(jsonPath("$.whatsappUrl").value(containsString("https://wa.me/919876500001?text=")));

        // Second payment ₹3,000 -> ₹0 remaining, PAID
        MvcResult pay2 = mockMvc.perform(post("/api/payments")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "invoiceId", invoiceIdA,
                                "amount", 3000,
                                "paymentDate", today.toString(),
                                "method", "BANK_TRANSFER"
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        Long payment2Id = objectMapper.readTree(pay2.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/invoices/" + invoiceIdA)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outstandingAmount").value(0.0))
                .andExpect(jsonPath("$.status").value("PAID"));

        // Dashboard summary reflects real revenue ₹5,000
        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRevenue").value(5000.0))
                .andExpect(jsonPath("$.totalPaidInvoices").value(1))
                .andExpect(jsonPath("$.totalPendingPayments").value(0.0));

        // Voiding payment2 restores ₹3,000 outstanding balance with audit trail
        mockMvc.perform(post("/api/payments/" + payment2Id + "/void")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("reason", "Bank transfer bounced"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("VOIDED"));

        mockMvc.perform(get("/api/invoices/" + invoiceIdA)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outstandingAmount").value(3000.0))
                .andExpect(jsonPath("$.status").value("PARTIALLY_PAID"));
    }

    @Test
    void enforcesFreePlanMonthlyInvoiceLimitAndCsvExportGate() throws Exception {
        String token = registerAndGetToken("limit@test.in", "Limit Check Shop");
        Long customerId = createCustomer(token, "Regular Buyer", "9876511111");
        LocalDate today = LocalDate.now();

        for (int i = 0; i < 10; i++) {
            mockMvc.perform(post("/api/invoices")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "customerId", customerId,
                                    "invoiceDate", today.toString(),
                                    "dueDate", today.plusDays(7).toString(),
                                    "taxPercent", 0,
                                    "discountAmount", 0,
                                    "items", new Object[]{
                                            Map.of("description", "Item " + i, "quantity", 1, "unitPrice", 100)
                                    }
                            ))))
                    .andExpect(status().isCreated());
        }

        // 11th invoice must be rejected by backend subscription limit
        mockMvc.perform(post("/api/invoices")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "customerId", customerId,
                                "invoiceDate", today.toString(),
                                "dueDate", today.plusDays(7).toString(),
                                "taxPercent", 0,
                                "discountAmount", 0,
                                "items", new Object[]{
                                        Map.of("description", "Overflow item", "quantity", 1, "unitPrice", 100)
                                }
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SUBSCRIPTION_LIMIT_REACHED"));

        // CSV export gated on Business plan
        mockMvc.perform(get("/api/reports/invoices/export")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SUBSCRIPTION_LIMIT_REACHED"));
    }
}
