module com.svalerojgb.miningpool {
    requires javafx.controls;
    requires javafx.fxml;
    requires jdk.jshell;
    requires java.desktop;


    opens com.svalerojgb.miningpool to javafx.fxml;
    exports com.svalerojgb.miningpool;
}