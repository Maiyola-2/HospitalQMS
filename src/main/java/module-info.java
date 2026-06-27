module com.hospital.qms {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    exports com.hospital.qms;
    exports com.hospital.qms.controller;
    exports com.hospital.qms.model;

    opens com.hospital.qms            to javafx.fxml, javafx.graphics;
    opens com.hospital.qms.controller to javafx.fxml;
    opens com.hospital.qms.model      to javafx.fxml;
}
