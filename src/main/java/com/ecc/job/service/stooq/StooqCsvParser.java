package com.ecc.job.service.stooq;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Checks a daily CSV exported from stooq.pl for one symbol: the header {@code Date,Open,High,Low,Close,Volume} (or the Polish
 * {@code Data,Otwarcie,Najwyzszy,Najnizszy,Zamkniecie,Wolumen}; the volume column is optional, some indices have none), then one session per
 * line. The same rules as the upload dialog of the UI, with the same messages.
 *
 * @author Damian Kuras
 * @version 1.0
 * @since 0.0.1-SNAPSHOT
 */
public final class StooqCsvParser {

    private static final List<List<String>> HEADERS = List.of(
        List.of("date", "open", "high", "low", "close", "volume"),
        List.of("data", "otwarcie", "najwyzszy", "najnizszy", "zamkniecie", "wolumen")
    );

    private static final Pattern LINE_BREAK = Pattern.compile("\\r?\\n");
    private static final Pattern DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
    private static final int PREVIEW_LENGTH = 60;
    private static final char BYTE_ORDER_MARK = '﻿';

    private StooqCsvParser() {}

    /**
     * Checks a stooq daily export.
     *
     * @param text the CSV text
     * @return the number of sessions and the first and last session
     * @throws IllegalArgumentException with a message for the user if the text is not such an export
     */
    public static StooqFile parse(String text) {
        List<String> lines = new ArrayList<>();

        for (String line : LINE_BREAK.split(text)) {
            // a file saved by Excel starts with a byte order mark
            String trimmed = line.replace(String.valueOf(BYTE_ORDER_MARK), "").trim();

            if (!trimmed.isEmpty()) {
                lines.add(trimmed);
            }
        }

        if (lines.isEmpty()) {
            throw new IllegalArgumentException("The file is empty.");
        }

        List<String> header = Arrays.stream(lines.getFirst().split(","))
            .map(cell -> cell.trim().toLowerCase(Locale.ROOT))
            .toList();
        List<String> known = HEADERS.stream()
            .filter(names -> startsWith(header, names.subList(0, 5)))
            .findFirst()
            .orElse(null);

        if (known == null) {
            throw new IllegalArgumentException("This is not a stooq daily export: the first line should be Date,Open,High,Low,Close,Volume.");
        }

        boolean hasVolume = header.size() > 5 && header.get(5).equals(known.get(5));
        int numberCount = hasVolume ? 5 : 4;
        LocalDate first = null;
        LocalDate last = null;

        for (int i = 1; i < lines.size(); i++) {
            String[] cells = Arrays.stream(lines.get(i).split(","))
                .map(String::trim)
                .toArray(String[]::new);
            LocalDate date = sessionDate(cells, numberCount);

            if (date == null) {
                String line = lines.get(i);

                throw new IllegalArgumentException(
                    "Line " + (i + 1) + " is not a session: \"" + line.substring(0, Math.min(line.length(), PREVIEW_LENGTH)) + "\"."
                );
            }

            first = first == null || date.isBefore(first) ? date : first;
            last = last == null || date.isAfter(last) ? date : last;
        }

        if (first == null) {
            throw new IllegalArgumentException("The file has no sessions.");
        }

        return new StooqFile(lines.size() - 1, first, last);
    }

    /**
     * Returns the date of a session line, or {@code null} when the line is not a session: a date and at least 4 numbers (open, high, low,
     * close, and the volume when the header has it).
     */
    private static LocalDate sessionDate(String[] cells, int numberCount) {
        if (cells.length < 5 || !DATE.matcher(cells[0]).matches()) {
            return null;
        }

        for (int i = 1; i <= Math.min(numberCount, cells.length - 1); i++) {
            try {
                Double.parseDouble(cells[i]);
            } catch (NumberFormatException e) {
                return null;
            }
        }

        try {
            return LocalDate.parse(cells[0]);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static boolean startsWith(List<String> header, List<String> names) {
        return header.size() >= names.size() && header.subList(0, names.size()).equals(names);
    }
}
