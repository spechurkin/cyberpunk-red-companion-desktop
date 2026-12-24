module ru.cyberpunkred.companion {
    requires java.prefs;
    requires java.xml;
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;
    requires org.apache.fontbox;
    requires org.apache.pdfbox;
    requires org.apache.pdfbox.io;

    exports io.github.spechurkin.red_companion;
    opens io.github.spechurkin.red_companion.controller to javafx.fxml;
}
