package br.com.simulador.irpf;

import javafx.application.Application;
import javafx.concurrent.Worker;
import javafx.scene.Scene;
import javafx.scene.paint.Color;
import javafx.scene.web.WebEngine;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import netscape.javascript.JSObject;

import java.net.URL;

/**
 * Abre a interface em HTML/CSS/JS (web/index.html) dentro de um WebView.
 * Os cálculos continuam em Java: a página usa o objeto window.irpf, que é a {@link IrpfBridge}.
 */
public class SimuladorWebApplication extends Application {

    private static final String PAGINA = "web/index.html";

    // O WebView guarda o objeto da ponte por referência fraca: sem este campo ele seria descartado
    private IrpfBridge ponte;

    @Override
    public void start(Stage stage) {
        URL pagina = SimuladorWebApplication.class.getResource(PAGINA);
        if (pagina == null) {
            throw new IllegalStateException("Página não encontrada: " + PAGINA);
        }

        WebView view = new WebView();
        view.setContextMenuEnabled(false);
        WebEngine engine = view.getEngine();
        ponte = new IrpfBridge();

        // Erros de JavaScript aparecem no console do IntelliJ
        engine.setOnError(e -> System.err.println("[interface] " + e.getMessage()));
        engine.getLoadWorker().stateProperty().addListener((obs, antes, agora) -> {
            if (agora == Worker.State.SUCCEEDED) {
                JSObject window = (JSObject) engine.executeScript("window");
                window.setMember("irpf", ponte);
                engine.executeScript("if (window.iniciar) window.iniciar();");
            } else if (agora == Worker.State.FAILED) {
                System.err.println("[interface] Falha ao carregar a página: " + engine.getLoadWorker().getException());
            }
        });
        engine.load(pagina.toExternalForm());

        stage.setTitle("Simulador IRPF");
        stage.setMinWidth(1040);
        stage.setMinHeight(700);
        stage.setScene(new Scene(view, 1180, 820, Color.web("#f4f7fb")));
        stage.show();
    }
}
