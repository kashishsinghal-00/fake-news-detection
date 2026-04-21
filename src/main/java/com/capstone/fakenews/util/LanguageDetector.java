package com.capstone.fakenews.util;

import org.springframework.stereotype.Component;

@Component
public class LanguageDetector {

    /**
     * Returns "hi" if Devanagari script dominates, else "en".
     */
    public String detect(String text) {
        if (text == null || text.isBlank()) {
            return "en";
        }
        int devanagari = 0;
        int latin = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.UnicodeBlock.of(c) == Character.UnicodeBlock.DEVANAGARI) {
                devanagari++;
            } else if ((c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z')) {
                latin++;
            }
        }
        // Short Hindi snippets still count if Devanagari clearly dominates Latin letters.
        if (devanagari >= 3 && devanagari >= Math.max(1, latin)) {
            return "hi";
        }
        return "en";
    }

    public String resolveLanguage(String requested, String text) {
        if (requested == null || requested.isBlank() || "auto".equalsIgnoreCase(requested)) {
            return detect(text);
        }
        if ("hi".equalsIgnoreCase(requested) || "en".equalsIgnoreCase(requested)) {
            return requested.toLowerCase();
        }
        return detect(text);
    }
}
