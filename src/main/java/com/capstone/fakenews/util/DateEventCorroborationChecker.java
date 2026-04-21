package com.capstone.fakenews.util;

import com.capstone.fakenews.model.SearchResult;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Checks whether scraped titles/snippets mention the user-supplied calendar date (event timing).
 */
@Component
public class DateEventCorroborationChecker {

    public Result check(LocalDate eventDate, List<SearchResult> results, int maxScan) {
        if (eventDate == null || results == null || results.isEmpty()) {
            return new Result(false, "No extracted date or no search results to corroborate timing.");
        }
        List<String> patterns = datePatterns(eventDate);
        int hits = 0;
        int limit = Math.min(results.size(), maxScan);
        for (int i = 0; i < limit; i++) {
            SearchResult r = results.get(i);
            String blob = (r.title() + " " + r.snippet()).toLowerCase(Locale.ROOT);
            boolean match = false;
            for (String p : patterns) {
                if (blob.contains(p)) {
                    match = true;
                    break;
                }
            }
            if (match) {
                hits++;
            }
        }
        boolean any = hits > 0;
        String msg = any
                ? ("At least " + hits + " top result(s) mention the same calendar date in title/snippet — timing looks supported.")
                : ("No clear mention of " + eventDate + " in top result titles/snippets — cannot confirm the event happened on that exact day from snippets alone.");
        return new Result(any, msg);
    }

    private List<String> datePatterns(LocalDate d) {
        List<String> list = new ArrayList<>();
        list.add(d.format(DateTimeFormatter.ISO_LOCAL_DATE).toLowerCase(Locale.ROOT));
        list.add(d.format(DateTimeFormatter.ofPattern("d/M/yyyy", Locale.UK)).toLowerCase(Locale.ROOT));
        list.add(d.format(DateTimeFormatter.ofPattern("M/d/yyyy", Locale.US)).toLowerCase(Locale.ROOT));
        list.add(d.format(DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH)).toLowerCase(Locale.ROOT));
        list.add(d.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH)).toLowerCase(Locale.ROOT));
        // Also accept day-month without year (user often types "19 April")
        list.add(d.format(DateTimeFormatter.ofPattern("MMMM d", Locale.ENGLISH)).toLowerCase(Locale.ROOT));
        list.add(d.format(DateTimeFormatter.ofPattern("d MMMM", Locale.ENGLISH)).toLowerCase(Locale.ROOT));
        list.add(d.format(DateTimeFormatter.ofPattern("d/M", Locale.UK)).toLowerCase(Locale.ROOT));
        list.add(d.format(DateTimeFormatter.ofPattern("M/d", Locale.US)).toLowerCase(Locale.ROOT));
        return list;
    }

    public record Result(boolean mentionsDateInResults, String note) {
    }
}
