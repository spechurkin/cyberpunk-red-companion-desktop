package io.github.spechurkin.red_companion.view;

import java.util.regex.Pattern;

public final class RichTextDocument {
    private static final Pattern HTML_DOCUMENT = Pattern.compile(
            "(?is)^\\s*(?:<!doctype\\s+html[^>]*>\\s*)?<html(?:\\s|>)"
    );

    private RichTextDocument() {
    }

    public static String forEditor(String value) {
        String text = value == null ? "" : value;
        if (HTML_DOCUMENT.matcher(text).find()) {
            return text;
        }

        String escaped = text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\r\n", "\n")
                .replace('\r', '\n')
                .replace("\n", "<br>");
        return "<html><head></head><body>" + escaped + "</body></html>";
    }
}
