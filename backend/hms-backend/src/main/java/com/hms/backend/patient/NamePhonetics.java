package com.hms.backend.patient;

import org.apache.commons.codec.language.DoubleMetaphone;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Builds a "sounds like" key for a name, so that spelling variants of the same
 * Indian name (Laxmi / Lakshmi, Wenkatesh / Venkatesh, Shyam / Syam) get the same key.
 * Words are encoded one by one and sorted, so "Kumar Sanjay" matches "Sanjay Kumar".
 */
public final class NamePhonetics {

    private NamePhonetics() {
    }

    /** The phonetic key of a full name, or null if it has no letters. */
    public static String key(String fullName) {
        if (fullName == null) {
            return null;
        }
        String plain = Normalizer.normalize(fullName, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);

        List<String> codes = new ArrayList<>();
        for (String token : plain.split("[^a-z]+")) {
            if (token.isEmpty()) {
                continue;
            }
            DoubleMetaphone encoder = new DoubleMetaphone();
            encoder.setMaxCodeLen(12);
            String code = encoder.doubleMetaphone(simplify(token));
            if (code != null && !code.isEmpty()) {
                codes.add(code);
            }
        }
        if (codes.isEmpty()) {
            return null;
        }
        Collections.sort(codes);
        return String.join(" ", codes);
    }

    /** Folds common Indian transliteration variants onto one spelling. */
    static String simplify(String token) {
        String s = token
                .replace("x", "ksh")
                .replace("sh", "s")
                .replace("ph", "f")
                .replace("th", "t")
                .replace("dh", "d")
                .replace("bh", "b")
                .replace("gh", "g")
                .replace("kh", "k")
                .replace("jh", "j")
                .replace("w", "v")
                .replace("z", "j")
                .replace("aa", "a")
                .replace("ee", "i")
                .replace("oo", "u");
        return s.replaceAll("(.)\\1+", "$1");
    }
}
