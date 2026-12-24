module ru.cyberpunkred.companion {
    requires java.xml;
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;
    requires org.apache.fontbox;
    requires org.apache.pdfbox;
    requires org.apache.pdfbox.io;

    exports com.svyat.red_companion;
    opens com.svyat.red_companion.controller to javafx.fxml;
}
