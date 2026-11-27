package com.backhaulconnect.shared.domain;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

public final class Checks {
    private Checks() {}
    public static String text(String value, String field, int maximum) {
        if (value == null || value.isBlank()) throw DomainFailure.invalid(field, "Must not be blank");
        String clean = value.strip();
        if (clean.codePointCount(0, clean.length()) > maximum) throw DomainFailure.invalid(field, "Text exceeds maximum length");
        return clean;
    }
    public static String email(String input) {
        String clean = text(text(input, "email", 254).toLowerCase(Locale.ROOT), "email", 254);
        if (!clean.matches("^[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+$") || clean.startsWith(".") || clean.contains(".."))
            throw DomainFailure.invalid("email", "Invalid email format");
        return clean;
    }
    public static String phone(String input) {
        if (input == null || input.length() > 32) throw DomainFailure.invalid("phone", "Phone is required and must be at most 32 characters");
        String clean = input.replaceAll("[ ()-]", "");
        if (clean.matches("0[1-9][0-9]{7,8}")) clean = "+66" + clean.substring(1);
        if (!clean.matches("\\+[1-9][0-9]{7,14}")) throw DomainFailure.invalid("phone", "Use E.164 or supported Thai domestic format");
        return clean;
    }
    public static void password(String input) {
        if (input == null || input.codePointCount(0, input.length()) < 8 || input.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
            throw DomainFailure.invalid("password", "Use at least 8 characters and at most 72 UTF-8 bytes");
    }
    public static long identifier(String text, String field, boolean allowZero) {
        if (text == null || text.length() > 19 || !text.matches(allowZero ? "0|[1-9][0-9]*" : "[1-9][0-9]*"))
            throw DomainFailure.invalid(field, "Use a canonical decimal string");
        try { return Long.parseLong(text); }
        catch (NumberFormatException exception) { throw DomainFailure.invalid(field, "Value exceeds signed BIGINT"); }
    }
    public static BigDecimal decimal(String text, String field, int precision, int scale, boolean allowZero) {
        if (text == null || text.length() > precision + 2 || !text.matches("(?:0|[1-9][0-9]*)(?:\\.[0-9]+)?")) throw DomainFailure.invalid(field, "Use a nonnegative decimal string");
        BigDecimal value = new BigDecimal(text);
        if (value.scale() > scale || value.setScale(scale).precision() > precision || (!allowZero && value.signum() == 0))
            throw DomainFailure.invalid(field, "Decimal scale, range or positive-value constraint violated");
        return value.setScale(scale);
    }
    public static Instant timestamp(String value, String field) {
        if (value == null || !value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-5][0-9](?:\\.[0-9]{1,6})?(?:Z|[+-][0-9]{2}:[0-9]{2})"))
            throw DomainFailure.invalid(field, "Use an offset timestamp with at most 6 fractional digits");
        try {
            var date = OffsetDateTime.parse(value);
            int utcYear = date.toInstant().atOffset(java.time.ZoneOffset.UTC).getYear();
            if (utcYear < 1000 || utcYear > 9999) throw DomainFailure.invalid(field, "Date outside storage range");
            return date.toInstant();
        } catch (java.time.DateTimeException exception) { throw DomainFailure.invalid(field, "Invalid timestamp"); }
    }
    public static Instant now(Clock clock) { return clock.instant().truncatedTo(ChronoUnit.MICROS); }
    public static void version(long expected, long actual) {
        if (expected != actual) throw new DomainFailure("VERSION_CONFLICT", "Resource changed; refresh before editing");
    }
}
