package com.hms.backend.patient;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PhoneNumbersTest {

    @Test
    void indianNumbersInAnyCommonFormatBecomeOneForm() {
        assertThat(PhoneNumbers.normalize("9876543210")).isEqualTo("+919876543210");
        assertThat(PhoneNumbers.normalize("98765 43210")).isEqualTo("+919876543210");
        assertThat(PhoneNumbers.normalize("09876543210")).isEqualTo("+919876543210");
        assertThat(PhoneNumbers.normalize("+91 98765-43210")).isEqualTo("+919876543210");
        assertThat(PhoneNumbers.normalize("919876543210")).isEqualTo("+919876543210");
        assertThat(PhoneNumbers.normalize("0091 9876543210")).isEqualTo("+919876543210");
    }

    @Test
    void internationalNumbersAreKept() {
        assertThat(PhoneNumbers.normalize("+1 (415) 555-2671")).isEqualTo("+14155552671");
    }

    @Test
    void emptyMeansNoPhone() {
        assertThat(PhoneNumbers.normalize(null)).isEqualTo(null);
        assertThat(PhoneNumbers.normalize("")).isEqualTo(null);
        assertThat(PhoneNumbers.normalize("   ")).isEqualTo(null);
    }

    @Test
    void invalidNumbersAreRejected() {
        assertThatThrownBy(() -> PhoneNumbers.normalize("12345")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PhoneNumbers.normalize("abc")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PhoneNumbers.normalize("5876543210")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PhoneNumbers.normalize("98765 43210 x")).isInstanceOf(IllegalArgumentException.class);
    }
}
