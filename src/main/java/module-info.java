module com.svalerojgb.miningpool {
    requires javafx.controls;
    requires javafx.fxml;
    requires jdk.jshell;


    opens com.svalerojgb.miningpool to javafx.fxml;
    exports com.svalerojgb.miningpool;
}