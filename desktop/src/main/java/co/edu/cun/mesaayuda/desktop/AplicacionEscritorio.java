package co.edu.cun.mesaayuda.desktop;

import co.edu.cun.mesaayuda.desktop.api.ApiCliente;
import co.edu.cun.mesaayuda.desktop.ui.VistaLogin;
import co.edu.cun.mesaayuda.desktop.ui.VistaPrincipal;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** Aplicación de escritorio: inicia en el login y pasa a la vista principal. */
public class AplicacionEscritorio extends Application {

    private static final String URL_POR_DEFECTO = "http://127.0.0.1:8800";

    @Override
    public void start(Stage ventana) {
        String url = System.getenv().getOrDefault("MESA_API_URL", URL_POR_DEFECTO);
        ApiCliente api = new ApiCliente(url);

        VistaLogin login = new VistaLogin(api, sesion -> {
            VistaPrincipal principal = new VistaPrincipal(api, sesion);
            ventana.setScene(crearEscena(principal.raiz(), 960, 640));
            principal.recargar();
        });

        ventana.setTitle("Mesa de Ayuda — Escritorio");
        ventana.setScene(crearEscena(login.raiz(), 420, 320));
        ventana.show();
    }

    private Scene crearEscena(javafx.scene.Parent raiz, double ancho, double alto) {
        Scene escena = new Scene(raiz, ancho, alto);
        escena.getStylesheets().add(getClass().getResource("/estilos.css").toExternalForm());
        return escena;
    }

    public static void main(String[] args) {
        launch(args);
    }
}
