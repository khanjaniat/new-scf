package caspco.ir.scf.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class VerhoeffServiceTest {

    private final VerhoeffService verhoeffService = new VerhoeffService();

    @Test
    void generateVerhoeff_matchesOraclePackageExamples() {
        assertThat(verhoeffService.generateVerhoeff("3084478124920016130000003603")).isEqualTo("2");
        assertThat(verhoeffService.generateVerhoeff("3063000000316100294218744803")).isEqualTo("0");
    }

    @Test
    void validateVerhoeff_matchesOraclePackageExample() {
        assertThat(verhoeffService.validateVerhoeff("262868506782")).isTrue();
    }

    @Test
    void verhoeffAlg_delegatesToGenerateVerhoeff() {
        String input = "3084478124920016130000003603";
        assertThat(verhoeffService.verhoeffAlg(input)).isEqualTo(verhoeffService.generateVerhoeff(input));
    }

    @Test
    void generatedCheckDigitMakesNumberValid() {
        String base = "3084478124920016130000003603";
        String checkDigit = verhoeffService.generateVerhoeff(base);
        assertThat(verhoeffService.validateVerhoeff(base + checkDigit)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "DEF5GH0481F000000000C2",
            "DEF5GH0481F0000001FED8",
            "DEF5GH0481F009956F7211"
    })
    void validateTaxId_acceptsOfficialDocExamples(String taxId) {
        assertThat(verhoeffService.validateTaxId(taxId)).isTrue();
    }

    @Test
    void validateTaxId_rejectsTamperedCheckDigit() {
        assertThat(verhoeffService.validateTaxId("DEF5GH0481F000000000C3")).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "DEF5GH0481F000000000C",
            "DEF5GH0481F000000000C22",
            "DEF5GH0481F000000000C!",
            "DEF5GH0481F000000000CX"
    })
    void validateTaxId_rejectsInvalidFormat(String taxId) {
        assertThat(verhoeffService.validateTaxId(taxId)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "A17HAW05032000001C45E7",
            "A17HAW0501B0000019F636",
            "A17HAW05032000001BED83",
            "A17HAW0500000000194B29",
            "A17HAW0501C000001B0175",
            "A11O710508200004A2DDD5",
            "A17HAW0501B000001A0F22",
            "A17HAW0501B000001A03B0"
    })
    void validateTaxId_acceptsRealWorldTaxIds(String taxId) {
        assertThat(verhoeffService.validateTaxId(taxId)).isTrue();
    }

    @Test
    void validateTaxId_rejectsTaxIdWithWrongCheckDigit() {
        assertThat(verhoeffService.validateTaxId("A17HAW05032000001BED81")).isFalse();
    }
}
