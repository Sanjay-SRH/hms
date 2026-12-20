package com.hms.backend.patient;

import java.util.regex.Pattern;

/** Turns whatever the clerk typed into one standard form (E.164, India by default). */
public final class PhoneNumbers {

    private static final Pattern ALLOWED_CHARS = Pattern.compile("^\\+?[0-9 ()\\-.]+$");
    private static final Pattern E164 = Pattern.compile("^\\+[1-9][0-9]{7,14}$");
    private static final Pattern INDIA_MOBILE = Pattern.compile("^\\+91[6-9][0-9]{9}$");

    private PhoneNumbers() {
    }

    /**
     * @return the number as +<country code><digits>, or null if nothing was entered
     * @throws IllegalArgumentException if the text is not a valid phone number
     */
    public static String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String text = raw.trim();
        if (!ALLOWED_CHARS.matcher(text).matches()) {
            throw new IllegalArgumentException(
                    "Phone number may contain only digits, spaces, + ( ) - and .");
        }
        String digits = text.replaceAll("[^0-9]", "");

        if (!text.startsWith("+")) {
            if (digits.startsWith("00")) {
                digits = digits.substring(2);
            } else if (digits.length() == 10) {
                digits = "91" + digits;
            } else if (digits.length() == 11 && digits.startsWith("0")) {
                digits = "91" + digits.substring(1);
            } else if (!(digits.length() == 12 && digits.startsWith("91"))) {
                throw new IllegalArgumentException("That does not look like a valid phone number");
            }
        }

        String result = "+" + digits;
        if (!E164.matcher(result).matches()
                || (result.startsWith("+91") && !INDIA_MOBILE.matcher(result).matches())) {
            throw new IllegalArgumentException("That does not look like a valid phone number");
        }
        return result;
    }
}
