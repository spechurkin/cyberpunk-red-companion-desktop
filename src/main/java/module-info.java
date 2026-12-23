module ru.cyberpunkred.companion {
    requires java.xml;
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;
    requires org.apache.pdfbox;

    exports io.github.spechurkin.red_companion;
    opens io.github.spechurkin.red_companion.controller to javafx.fxml;
}
