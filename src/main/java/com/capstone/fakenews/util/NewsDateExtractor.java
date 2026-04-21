package com.capstone.fakenews.util;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class NewsDateExtractor {

    private static final Pattern TODAY_EN = Pattern.compile("(?i)\\b(today|tonight|this\\s+morning|this\\s+evening)\\b");
    private static final Pattern TODAY_HI = Pattern.compile("\\b(आज|आज\\s+ही|आज\\s+सुबह|आज\\s+शाम)\\b");

    private static final Pattern DMY_SLASH = Pattern.compile(
            "\\b(\\d{1,2})[/-](\\d{1,2})[/-](\\d{2,4})\\b"
    );
    private static final Pattern ISO = Pattern.compile("\\b(\\d{4})-(\\d{2})-(\\d{2})\\b");
    private static final Pattern MONTH_DAY_YEAR = Pattern.compile(
            "(?i)\\b(\\d{1,2})\\s+(January|February|March|April|May|June|July|August|September|October|November|December)\\s+(\\d{4})\\b"
    );
    /** e.g. "19 April" or "19 April," (year inferred as current year) */
    private static final Pattern DAY_MONTH = Pattern.compile(
            "(?i)\\b(\\d{1,2})\\s+(January|February|March|April|May|June|July|August|September|October|November|December)\\b"
    );
    /** e.g. "19 अप्रैल 2025" or "19 अप्रैल, 2025" */
    private static final Pattern HINDI_DAY_MONTH_YEAR = Pattern.compile(
            "\\b(\\d{1,2})\\s*,?\\s*(जनवरी|फ़रवरी|फरवरी|मार्च|अप्रैल|मई|जून|जुलाई|अगस्त|सितंबर|अक्टूबर|नवंबर|दिसंबर)\\s*,?\\s*(\\d{4})\\b"
    );
    /** e.g. "19 अप्रैल" (year inferred as current year) */
    private static final Pattern HINDI_DAY_MONTH = Pattern.compile(
            "\\b(\\d{1,2})\\s*,?\\s*(जनवरी|फ़रवरी|फरवरी|मार्च|अप्रैल|मई|जून|जुलाई|अगस्त|सितंबर|अक्टूबर|नवंबर|दिसंबर)\\b"
    );

    private static final Map<String, Integer> HINDI_MONTH_TO_NUM = new HashMap<>();

    static {
        putHiMonth("जनवरी", 1);
        putHiMonth("फरवरी", 2);
        putHiMonth("फ़रवरी", 2);
        putHiMonth("मार्च", 3);
        putHiMonth("अप्रैल", 4);
        putHiMonth("मई", 5);
        putHiMonth("जून", 6);
        putHiMonth("जुलाई", 7);
        putHiMonth("अगस्त", 8);
        putHiMonth("सितंबर", 9);
        putHiMonth("अक्टूबर", 10);
        putHiMonth("नवंबर", 11);
        putHiMonth("दिसंबर", 12);
    }

    private static void putHiMonth(String name, int m) {
        HINDI_MONTH_TO_NUM.put(name, m);
    }

    public Optional<LocalDate> extractFirst(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        // "today/आज" — interpret as current date.
        if (TODAY_EN.matcher(text).find() || TODAY_HI.matcher(text).find()) {
            return Optional.of(LocalDate.now());
        }
        Matcher iso = ISO.matcher(text);
        if (iso.find()) {
            try {
                return Optional.of(LocalDate.parse(iso.group(), DateTimeFormatter.ISO_LOCAL_DATE));
            } catch (DateTimeParseException ignored) {
                // continue
            }
        }
        Matcher hi = HINDI_DAY_MONTH_YEAR.matcher(text);
        if (hi.find()) {
            int day = Integer.parseInt(hi.group(1));
            String monWord = hi.group(2);
            int year = Integer.parseInt(hi.group(3));
            Integer month = HINDI_MONTH_TO_NUM.get(monWord);
            if (month != null && day >= 1 && day <= 31) {
                try {
                    return Optional.of(LocalDate.of(year, month, day));
                } catch (Exception ignored) {
                    // continue
                }
            }
        }
        Matcher hiNoYear = HINDI_DAY_MONTH.matcher(text);
        if (hiNoYear.find()) {
            int day = Integer.parseInt(hiNoYear.group(1));
            String monWord = hiNoYear.group(2);
            Integer month = HINDI_MONTH_TO_NUM.get(monWord);
            if (month != null && day >= 1 && day <= 31) {
                try {
                    return Optional.of(LocalDate.of(LocalDate.now().getYear(), month, day));
                } catch (Exception ignored) {
                    // continue
                }
            }
        }
        Matcher dmy = DMY_SLASH.matcher(text);
        if (dmy.find()) {
            int p1 = Integer.parseInt(dmy.group(1));
            int p2 = Integer.parseInt(dmy.group(2));
            int y = normalizeYear(Integer.parseInt(dmy.group(3)));
            // Prefer DD/MM/YYYY (India); if ambiguous, try both valid combinations.
            if (p2 > 12) {
                return Optional.of(LocalDate.of(y, p1, p2));
            }
            if (p1 > 12) {
                return Optional.of(LocalDate.of(y, p2, p1));
            }
            LocalDate dmyFirst = safeDate(y, p2, p1);
            if (dmyFirst != null) {
                return Optional.of(dmyFirst);
            }
            LocalDate mdy = safeDate(y, p1, p2);
            return Optional.ofNullable(mdy);
        }
        Matcher mdy = MONTH_DAY_YEAR.matcher(text);
        if (mdy.find()) {
            int day = Integer.parseInt(mdy.group(1));
            String mon = mdy.group(2);
            int year = Integer.parseInt(mdy.group(3));
            int month = monthNameToNumber(mon);
            if (month > 0) {
                return Optional.of(LocalDate.of(year, month, day));
            }
        }
        Matcher dmNoYear = DAY_MONTH.matcher(text);
        if (dmNoYear.find()) {
            int day = Integer.parseInt(dmNoYear.group(1));
            String mon = dmNoYear.group(2);
            int month = monthNameToNumber(mon);
            if (month > 0) {
                try {
                    return Optional.of(LocalDate.of(LocalDate.now().getYear(), month, day));
                } catch (Exception ignored) {
                    // continue
                }
            }
        }
        return Optional.empty();
    }

    private int normalizeYear(int y) {
        if (y < 100) {
            return y >= 70 ? 1900 + y : 2000 + y;
        }
        return y;
    }

    private LocalDate safeDate(int year, int month, int day) {
        try {
            return LocalDate.of(year, month, day);
        } catch (Exception ex) {
            return null;
        }
    }

    private int monthNameToNumber(String name) {
        try {
            return java.time.Month.valueOf(name.toUpperCase(Locale.ROOT)).getValue();
        } catch (Exception ex) {
            return -1;
        }
    }

    public String googleAfterClause(LocalDate date) {
        return " after:" + date.format(DateTimeFormatter.ISO_LOCAL_DATE);
    }

    public String googleBeforeClause(LocalDate date) {
        return " before:" + date.format(DateTimeFormatter.ISO_LOCAL_DATE);
    }
}
