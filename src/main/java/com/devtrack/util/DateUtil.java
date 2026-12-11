package com.devtrack.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Date and timestamp formatting helpers for consistent UI presentation and parsing.
 */
public final class DateUtil {

    public static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    public static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private DateUtil() {
    }

    public static String formatDate(LocalDate date) {
        return date != null ? DATE_FORMAT.format(date) : "-";
    }

    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime != null ? DATE_TIME_FORMAT.format(dateTime) : "-";
    }

    public static LocalDate parseOptionalDate(String text, String fieldName) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim(), DATE_FORMAT);
        } catch (DateTimeParseException ex) {
            throw new com.devtrack.exception.ValidationException(
                    fieldName + " must follow the format yyyy-MM-dd."
            );
        }
    }
}
