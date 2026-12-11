package com.garage.vehicle;

import java.util.Locale;
import java.util.regex.Pattern;

import com.garage.common.InvalidInputException;

// ISO 3779 VIN check: 17 characters, A-Z and 0-9 only, never I, O, or Q.
public final class VinValidator {

    private static final Pattern VALID_VIN = Pattern.compile("^[A-HJ-NPR-Z0-9]{17}$");
    private static final Pattern FORBIDDEN_LETTERS = Pattern.compile(".*[IOQ].*");

    private VinValidator() {
    }

    public static String validateAndNormalize(String rawVin) {
        if (rawVin == null || rawVin.isBlank()) {
            throw new InvalidInputException("VIN is required");
        }
        String vin = rawVin.trim().toUpperCase(Locale.ROOT);
        if (vin.length() != 17) {
            throw new InvalidInputException("VIN must be exactly 17 characters (got " + vin.length() + ")");
        }
        if (FORBIDDEN_LETTERS.matcher(vin).matches()) {
            throw new InvalidInputException("VIN cannot contain the letters I, O, or Q");
        }
        if (!VALID_VIN.matcher(vin).matches()) {
            throw new InvalidInputException("VIN must contain only letters (A-Z except I, O, Q) and digits (0-9)");
        }
        return vin;
    }
}
