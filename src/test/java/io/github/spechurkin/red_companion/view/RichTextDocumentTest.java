package io.github.spechurkin.red_companion.view;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RichTextDocumentTest {
    @Test
    void convertsLegacyPlainTextToSafeHtml() {
        assertEquals(
                "<html><head></head><body>Строка &lt;важно&gt;<br>Вторая &amp; третья</body></html>",
                RichTextDocument.forEditor("Строка <важно>\r\nВторая & третья")
        );
    }

    @Test
    void preservesExistingRichTextDocument() {
        String html = "<!DOCTYPE html><html><body><b>Важная зацепка</b></body></html>";

        assertEquals(html, RichTextDocument.forEditor(html));
    }

    @Test
    void convertsNullToEmptyDocument() {
        assertEquals("<html><head></head><body></body></html>", RichTextDocument.forEditor(null));
    }
}
