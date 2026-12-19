package com.hms.backend.patient;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Medical Record Number: 3-letter site code + 8-digit sequence + 1 Damm check digit
 * (12 characters in total, e.g. RPR000000013).
 */
public final class Mrn {

    public enum Status { VALID, WRONG_FORMAT, BAD_CHECK_DIGIT }

    public static final String SITE_CODE = "RPR";

    private static final long MAX_SEQUENCE = 99_999_999L;
    private static final Pattern SITE_FORMAT = Pattern.compile("^[A-Z]{3}$");
    private static final Pattern MRN_FORMAT = Pattern.compile("^[A-Z]{3}[0-9]{9}$");

    private Mrn() {
    }

    public static String format(long sequence) {
        return format(SITE_CODE, sequence);
    }

    public static String format(String siteCode, long sequence) {
        if (siteCode == null || !SITE_FORMAT.matcher(siteCode).matches()) {
            throw new IllegalArgumentException("Site code must be 3 capital letters: " + siteCode);
        }
        if (sequence < 1 || sequence > MAX_SEQUENCE) {
            throw new IllegalArgumentException("Sequence out of range: " + sequence);
        }
        String digits = String.format(Locale.ROOT, "%08d", sequence);
        return siteCode + digits + DammChecksum.checkDigit(digits);
    }

    /** Tells "this is not an MRN at all" apart from "this looks like one but was mistyped". */
    public static Status validate(String input) {
        if (input == null) {
            return Status.WRONG_FORMAT;
        }
        String mrn = input.trim().toUpperCase(Locale.ROOT);
        if (!MRN_FORMAT.matcher(mrn).matches()) {
            return Status.WRONG_FORMAT;
        }
        return DammChecksum.isValid(mrn.substring(3)) ? Status.VALID : Status.BAD_CHECK_DIGIT;
    }
}
