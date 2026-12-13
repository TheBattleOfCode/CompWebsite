package com.comp.web.service;

import java.math.BigDecimal;

/**
 * Decides whether a submitted answer equals the expected output.
 *
 * <p>Line endings, trailing spaces on each line and blank lines at either end are ignored. If both sides are
 * single numbers they are compared by value, so "20", "20.0" and "2e1" all match.
 */
public final class AnswerMatcher {

    private AnswerMatcher() {
    }

    public static boolean matches(String submitted, String expected) {
        if (submitted == null || expected == null) {
            return false;
        }
        String a = normalize(submitted);
        String b = normalize(expected);
        if (a.equals(b)) {
            return true;
        }
        BigDecimal x = asNumber(a);
        BigDecimal y = asNumber(b);
        return x != null && y != null && x.compareTo(y) == 0;
    }

    static String normalize(String text) {
        String[] lines = text.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
        StringBuilder out = new StringBuilder();
        for (String line : lines) {
            if (!out.isEmpty()) {
                out.append('\n');
            }
            out.append(line.stripTrailing());
        }
        return out.toString().strip();
    }

    private static BigDecimal asNumber(String text) {
        if (text.isEmpty() || text.length() > 400 || text.indexOf('\n') >= 0) {
            return null;
        }
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
