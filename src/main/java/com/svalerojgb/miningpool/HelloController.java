package com.svalerojgb.miningpool;

import com.svalerojgb.miningpool.common.HasCalculator;
import com.svalerojgb.miningpool.server.BlockGenerator;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

import java.security.NoSuchAlgorithmException;

import static com.svalerojgb.miningpool.common.HasCalculator.sha256;

public class HelloController {
    @FXML
    private Label welcomeText;

    @FXML
    String mensaje = "Hola";
    BlockGenerator blockGenerator = new BlockGenerator();
    @FXML
    protected void onHelloButtonClick() throws NoSuchAlgorithmException {
        StringBuilder tramaConstruccion = blockGenerator.plot();
        String tramaFinal = tramaConstruccion.toString();
        System.out.println(tramaFinal);
        welcomeText.setText("la cadena es:" + sha256( tramaFinal));
    }


}
