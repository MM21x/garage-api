package com.garage.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.garage.common.InvalidInputException;

class VinValidatorTest {

    @Test
    void normalizesAndAcceptsValidVin() {
        assertEquals("WAUZZZ8T0GA000001", VinValidator.validateAndNormalize("  wauzzz8t0ga000001 "));
    }

    @Test
    void rejectsWrongLengthVin() {
        InvalidInputException ex = assertThrows(InvalidInputException.class,
                () -> VinValidator.validateAndNormalize("SHORT123"));
        assertTrue(ex.getMessage().contains("17"));
    }

    @Test
    void rejectsVinContainingForbiddenLetters() {
        InvalidInputException ex = assertThrows(InvalidInputException.class,
                () -> VinValidator.validateAndNormalize("WAUZZZ8TOGA000001"));
        assertTrue(ex.getMessage().contains("I, O, or Q"));
    }

    @Test
    void rejectsVinWithSymbols() {
        assertThrows(InvalidInputException.class,
                () -> VinValidator.validateAndNormalize("WAUZZZ8T-GA000001"));
    }
}
