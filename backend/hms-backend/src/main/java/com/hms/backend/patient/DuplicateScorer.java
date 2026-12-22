package com.hms.backend.patient;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Scores how likely two patient records are the same person.
 * Phone 40, date of birth 25, same-sounding name 20, near-identical spelling 15,
 * gender 5, pin code 5. A score of 80 or more is a block, 50 to 79 is a warning.
 */
public final class DuplicateScorer {

    public static final int BLOCK_AT = 80;
    public static final int WARN_AT = 50;

    private DuplicateScorer() {
    }

    /** Only the fields the scorer needs, so it can be tested without a database. */
    public record Person(String fullName, String namePhonetic, LocalDate dateOfBirth,
                         String phone, Gender gender, String pinCode) {
    }

    public record Result(int score, List<String> reasons) {
    }

    public static Result score(Person a, Person b) {
        int score = 0;
        List<String> reasons = new ArrayList<>();

        if (same(a.phone(), b.phone())) {
            score += 40;
            reasons.add("same phone number");
        }
        if (a.dateOfBirth() != null && a.dateOfBirth().equals(b.dateOfBirth())) {
            score += 25;
            reasons.add("same date of birth");
        }
        if (same(a.namePhonetic(), b.namePhonetic())) {
            score += 20;
            reasons.add("name sounds the same");
        }
        if (a.fullName() != null && b.fullName() != null
                && editDistance(clean(a.fullName()), clean(b.fullName())) <= 2) {
            score += 15;
            reasons.add("name spelling almost identical");
        }
        if (a.gender() != null && a.gender() != Gender.UNKNOWN && a.gender() == b.gender()) {
            score += 5;
            reasons.add("same gender");
        }
        if (same(a.pinCode(), b.pinCode())) {
            score += 5;
            reasons.add("same pin code");
        }
        return new Result(score, reasons);
    }

    private static boolean same(String x, String y) {
        return x != null && !x.isBlank() && x.equals(y);
    }

    private static String clean(String s) {
        return s.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    /** Number of single-letter changes needed to turn one text into the other. */
    static int editDistance(String a, String b) {
        int[] prev = new int[b.length() + 1];
        int[] curr = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            curr[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                curr[j] = Math.min(Math.min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            int[] t = prev;
            prev = curr;
            curr = t;
        }
        return prev[b.length()];
    }
}
