package com.hms.backend.patient;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MrnTest {

    @Test
    void formatsSiteSequenceAndCheckDigit() {
        assertThat(Mrn.format(1)).isEqualTo("RPR000000013");
        assertThat(Mrn.format(42317)).isEqualTo("RPR000423171");
        assertThat(Mrn.format(12_345_678)).isEqualTo("RPR123456786");
        assertThat(Mrn.format(99_999_999)).isEqualTo("RPR999999999");
        assertThat(Mrn.format(1)).hasSize(12);
    }

    @Test
    void generatedMrnsAreValid() {
        for (long n = 1; n <= 5_000; n++) {
            assertThat(Mrn.validate(Mrn.format(n))).isEqualTo(Mrn.Status.VALID);
        }
    }

    @Test
    void mistypedLastDigitIsReportedAsInvalidIdNotAsNotFound() {
        String good = Mrn.format(42317);
        char last = good.charAt(good.length() - 1);
        char wrong = last == '0' ? '1' : '0';
        String bad = good.substring(0, good.length() - 1) + wrong;
        assertThat(Mrn.validate(bad)).isEqualTo(Mrn.Status.BAD_CHECK_DIGIT);
    }

    @Test
    void swappedDigitsAreCaught() {
        String good = Mrn.format(12_345_678);
        char[] c = good.toCharArray();
        char tmp = c[6];
        c[6] = c[7];
        c[7] = tmp;
        assertThat(Mrn.validate(new String(c))).isEqualTo(Mrn.Status.BAD_CHECK_DIGIT);
    }

    @Test
    void notAnMrnAtAll() {
        assertThat(Mrn.validate(null)).isEqualTo(Mrn.Status.WRONG_FORMAT);
        assertThat(Mrn.validate("")).isEqualTo(Mrn.Status.WRONG_FORMAT);
        assertThat(Mrn.validate("hello")).isEqualTo(Mrn.Status.WRONG_FORMAT);
        assertThat(Mrn.validate("RPR12")).isEqualTo(Mrn.Status.WRONG_FORMAT);
        assertThat(Mrn.validate("12345678901")).isEqualTo(Mrn.Status.WRONG_FORMAT);
    }

    @Test
    void acceptsLowercaseAndSpaces() {
        String good = Mrn.format(7);
        assertThat(Mrn.validate("  " + good.toLowerCase() + " ")).isEqualTo(Mrn.Status.VALID);
    }

    @Test
    void rejectsOutOfRangeSequenceAndBadSite() {
        assertThatThrownBy(() -> Mrn.format(0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Mrn.format(100_000_000L)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Mrn.format("rp", 5)).isInstanceOf(IllegalArgumentException.class);
    }
}
