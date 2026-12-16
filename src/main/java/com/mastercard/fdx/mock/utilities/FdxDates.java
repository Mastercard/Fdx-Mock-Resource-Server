package com.mastercard.fdx.mock.utilities;

import com.mastercard.fdx.mock.exception.InvalidFdxQueryException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public final class FdxDates {
    private FdxDates() {}

    private static final String DATE_PATTERN = "\\d{4}-\\d{2}-\\d{2}";

    public static String[] resolve(String startDate, String endDate, String startTime, String endTime) {
        if (startTime != null || endTime != null) {
            if (startDate != null || endDate != null) {
                throw new InvalidFdxQueryException("703",
                        "Use either startDate/endDate or startTime/endTime, not both");
            }
            // v6.5 StartTimeQuery/EndTimeQuery are DateString, not timestamps.
            return new String[] {startTime, endTime};
        }
        return new String[] {startDate, endDate};
    }

    /**
     * v6.5 still defines these deprecated /accounts parameters (startTime/endTime as DateString arrays).
     * They are validated (702/703) but do not affect results because accounts no longer embed transactions.
     */
    public static void validateAccountDates(String startDate, String endDate,
                                            List<String> startTime, List<String> endTime) {
        if (startTime == null && endTime == null) {
            parseRange(startDate, endDate);
            return;
        }
        if (startDate != null || endDate != null) {
            throw new InvalidFdxQueryException("703",
                    "Use either startDate/endDate or startTime/endTime, not both");
        }
        if (startTime == null || endTime == null || startTime.isEmpty() || endTime.isEmpty()) {
            throw new InvalidFdxQueryException("703", "startTime and endTime must be provided together");
        }
        startTime.forEach(FdxDates::parseDate);
        endTime.forEach(FdxDates::parseDate);
        if (startTime.size() == 1 && endTime.size() == 1) {
            parseRange(startTime.get(0), endTime.get(0));
        }
    }

    /** Returns null for an absent range, otherwise the validated inclusive [start, end] dates. */
    public static LocalDate[] parseRange(String startDate, String endDate) {
        if ((startDate == null) != (endDate == null)) {
            throw new InvalidFdxQueryException("703", "startDate and endDate must be provided together");
        }
        if (startDate == null) {
            return null;
        }
        LocalDate start = parseDate(startDate);
        LocalDate end = parseDate(endDate);
        if (start.isAfter(end)) {
            throw new InvalidFdxQueryException("703", "startDate must not be after endDate");
        }
        return new LocalDate[] {start, end};
    }

    private static LocalDate parseDate(String value) {
        if (value == null || !value.matches(DATE_PATTERN)) {
            throw new InvalidFdxQueryException("702", "start and end dates must use YYYY-MM-DD");
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException ex) {
            throw new InvalidFdxQueryException("702", "startDate and endDate must use ISO 8601 date format");
        }
    }
}
