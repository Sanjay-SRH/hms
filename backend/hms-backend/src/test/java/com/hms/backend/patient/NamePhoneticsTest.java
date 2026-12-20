package com.hms.backend.patient;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NamePhoneticsTest {

    private void sameKey(String a, String b) {
        assertThat(NamePhonetics.key(a)).as(a + " vs " + b).isEqualTo(NamePhonetics.key(b));
    }

    private void differentKey(String a, String b) {
        assertThat(NamePhonetics.key(a).equals(NamePhonetics.key(b))).as(a + " vs " + b).isFalse();
    }

    @Test
    void spellingVariantsOfTheSameNameMatch() {
        sameKey("Venkatesh", "Wenkatesh");
        sameKey("Lakshmi", "Laxmi");
        sameKey("Shyam", "Syam");
        sameKey("Sanjay", "Sanjai");
        sameKey("Mohammed", "Mohamed");
        sameKey("Priya", "Priyaa");
        sameKey("Rathi", "Rati");
    }

    @Test
    void wordOrderCaseAndSpacingDoNotMatter() {
        sameKey("Sanjay Kumar", "kumar   SANJAY");
        sameKey("  Sanjay Kumar ", "sanjay kumar");
    }

    @Test
    void differentNamesDoNotMatch() {
        differentKey("Ramesh", "Rakesh");
        differentKey("Sanjay", "Sunita");
        differentKey("Sanjay Kumar", "Sanjay");
    }

    @Test
    void noLettersMeansNoKey() {
        assertThat(NamePhonetics.key(null)).isEqualTo(null);
        assertThat(NamePhonetics.key("")).isEqualTo(null);
        assertThat(NamePhonetics.key("  123 ")).isEqualTo(null);
    }

    @Test
    void accentsAreIgnored() {
        sameKey("José", "Jose");
    }
}