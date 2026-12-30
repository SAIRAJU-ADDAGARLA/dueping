package com.dueping.util;

public final class PhoneUtils {

    private PhoneUtils() {
    }

    /**
     * Normalizes a phone number for WhatsApp click-to-chat (wa.me).
     * Assumes Indian country code (91) for 10-digit local numbers.
     */
    public static String normalizeForWhatsApp(String rawPhone) {
        if (rawPhone == null) {
            return "";
        }
        String digits = rawPhone.replaceAll("[^0-9]", "");
        if (digits.startsWith("00")) {
            digits = digits.substring(2);
        }
        if (digits.length() == 11 && digits.startsWith("0")) {
            digits = "91" + digits.substring(1);
        } else if (digits.length() == 10) {
            digits = "91" + digits;
        }
        return digits;
    }
}
