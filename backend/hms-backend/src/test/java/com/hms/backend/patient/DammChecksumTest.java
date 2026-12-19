package com.hms.backend.patient;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DammChecksumTest {

    @Test
    void knownValueFromTheAlgorithmDefinition() {
        assertThat(DammChecksum.checkDigit("572")).isEqualTo(4);
        assertThat(DammChecksum.isValid("5724")).isTrue();
    }

    @Test
    void wrongCheckDigitIsRejected() {
        assertThat(DammChecksum.isValid("5727")).isFalse();
    }

    @Test
    void rejectsNonDigits() {
        assertThatThrownBy(() -> DammChecksum.checkDigit("12a4"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void catchesEverySingleDigitErrorAndEveryAdjacentSwap() {
        for (int n = 1; n <= 20_000; n++) {
            String digits = String.format("%08d", n);
            String full = digits + DammChecksum.checkDigit(digits);
            assertThat(DammChecksum.isValid(full)).isTrue();

            // change any one digit to any other digit
            for (int pos = 0; pos < full.length(); pos++) {
                for (char other = '0'; other <= '9'; other++) {
                    if (other == full.charAt(pos)) continue;
                    String broken = full.substring(0, pos) + other + full.substring(pos + 1);
                    assertThat(DammChecksum.isValid(broken)).as(broken).isFalse();
                }
            }

            // swap any two neighbouring digits that differ
            for (int pos = 0; pos < full.length() - 1; pos++) {
                if (full.charAt(pos) == full.charAt(pos + 1)) continue;
                char[] c = full.toCharArray();
                char tmp = c[pos];
                c[pos] = c[pos + 1];
                c[pos + 1] = tmp;
                assertThat(DammChecksum.isValid(new String(c))).as(new String(c)).isFalse();
            }
        }
    }
}
