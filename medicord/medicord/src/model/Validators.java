package model;

import exception.ValidationException;
import java.util.regex.Pattern;

// PILLAR: Encapsulation (shared validation rules used by the setters)
/** Package-private helper: keeps every validation rule in one place. */
final class Validators {

    static final Pattern CONTACT  = Pattern.compile("^[0-9 +\\-()]{7,15}$");
    static final Pattern USERNAME = Pattern.compile("^\\w{3,30}$");
    static final Pattern PATIENT_ID = Pattern.compile("^P-\\d{4,}$");

    private Validators() {}

    /** Trimmed, non-blank, at most max characters. */
    static String required(String field, String value, int max) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field + " is required.");
        }
        String v = value.trim();
        if (v.length() > max) {
            throw new ValidationException(field + " must be at most " + max + " characters.");
        }
        return v;
    }

    /** Optional text: null becomes "", otherwise trimmed and length-checked. */
    static String optional(String field, String value, int max) {
        if (value == null) return "";
        String v = value.trim();
        if (v.length() > max) {
            throw new ValidationException(field + " must be at most " + max + " characters.");
        }
        return v;
    }

    static String oneOf(String field, String value, String... allowed) {
        String v = required(field, value, 50);
        for (String a : allowed) {
            if (a.equals(v)) return a;
        }
        throw new ValidationException(field + " is invalid.");
    }
}
