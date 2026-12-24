package com.homexa.util;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;

/**
 * Shared formatting and reference-generation helpers for Homexa.
 */
public final class FormatUtils {

    private static final Locale INDIA_LOCALE = Locale.of("en", "IN");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("hh:mm a");
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");
    private static final DateTimeFormatter DATE_TIME_SECONDS_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm:ss a");
    private static final DateTimeFormatter LIVE_CLOCK_FORMAT = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy • hh:mm:ss a");

    private FormatUtils() {
    }

    public static String formatInr(BigDecimal amount) {
        if (amount == null) {
            return "₹0";
        }
        NumberFormat format = NumberFormat.getCurrencyInstance(INDIA_LOCALE);
        format.setMaximumFractionDigits(amount.stripTrailingZeros().scale() > 0 ? 2 : 0);
        return format.format(amount);
    }

    public static String formatDate(LocalDate date) {
        return date == null ? "-" : date.format(DATE_FORMAT);
    }

    public static String formatTime(LocalTime time) {
        return time == null ? "-" : time.format(TIME_FORMAT);
    }

    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? "-" : dateTime.format(DATE_TIME_FORMAT);
    }

    public static String formatDateTimeWithSeconds(LocalDateTime dateTime) {
        return dateTime == null ? "-" : dateTime.format(DATE_TIME_SECONDS_FORMAT);
    }

    public static String formatLiveClock() {
        return LocalDateTime.now().format(LIVE_CLOCK_FORMAT);
    }

    public static String generateReference(String prefix) {
        String random = UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        return prefix + "-" + random;
    }

    public static String initials(String name) {
        if (name == null || name.isBlank()) {
            return "HX";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase(Locale.ROOT);
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase(Locale.ROOT);
    }

    /**
     * Converts a monetary amount into Indian Rupees words (Crore / Lakh / Thousand / Hundred).
     */
    public static String toIndianRupeesWords(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return "Rupees Zero Only";
        }
        long rupees = amount.longValue();
        int paise = amount.remainder(BigDecimal.ONE).movePointRight(2).abs().intValue();
        StringBuilder out = new StringBuilder("Rupees ").append(numberToIndianWords(rupees));
        if (paise > 0) {
            out.append(" and ").append(numberToIndianWords(paise)).append(" Paise");
        }
        return out.append(" Only").toString().replaceAll("\\s+", " ").trim();
    }

    private static String numberToIndianWords(long n) {
        if (n == 0) {
            return "Zero";
        }
        String[] units = {
                "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten",
                "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen"
        };
        String[] tens = {"", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"};

        StringBuilder sb = new StringBuilder();
        if (n >= 10_000_000) {
            sb.append(numberToIndianWords(n / 10_000_000)).append(" Crore ");
            n %= 10_000_000;
        }
        if (n >= 100_000) {
            sb.append(numberToIndianWords(n / 100_000)).append(" Lakh ");
            n %= 100_000;
        }
        if (n >= 1000) {
            sb.append(numberToIndianWords(n / 1000)).append(" Thousand ");
            n %= 1000;
        }
        if (n >= 100) {
            sb.append(units[(int) (n / 100)]).append(" Hundred ");
            n %= 100;
        }
        if (n > 0) {
            if (n < 20) {
                sb.append(units[(int) n]);
            } else {
                sb.append(tens[(int) (n / 10)]);
                if (n % 10 > 0) {
                    sb.append(" ").append(units[(int) (n % 10)]);
                }
            }
        }
        return sb.toString().trim();
    }
}
