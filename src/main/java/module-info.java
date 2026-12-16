module com.svalerojgb.miningpool {
    requires javafx.controls;
    requires javafx.fxml;


    opens com.svalerojgb.miningpool to javafx.fxml;
    exports com.svalerojgb.miningpool;
}