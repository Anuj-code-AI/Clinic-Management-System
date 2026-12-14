package com.clinic.util;

import java.util.regex.Pattern;

public final class WhatsAppPhoneNumber {

    private static final Pattern E164 =
            Pattern.compile("^\\+[1-9]\\d{7,14}$");

    private WhatsAppPhoneNumber() {}

    public static String normalize(String phone) {
        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException("Phone number is required");
        }

        String normalized = phone.trim().replaceAll("[\\s()-]", "");

        if (!E164.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "Phone number must be in E.164 format, e.g. +919876543210"
            );
        }

        return normalized;
    }
}
