package co.edu.cun.mesaayuda.desktop.ui;

import co.edu.cun.mesaayuda.desktop.api.ApiCliente;
import co.edu.cun.mesaayuda.desktop.api.Modelos;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

/** Pantalla de ingreso. Al autenticarse entrega la sesión al callback. */
public class VistaLogin {

    private final VBox raiz = new VBox(10);

    public VistaLogin(ApiCliente api, Consumer<Modelos.Sesion> alIngresar) {
        TextField correo = new TextField();
        correo.setPromptText("correo@empresa.co");
        PasswordField clave = new PasswordField();
        Label error = new Label();
        error.getStyleClass().add("error");
        Button ingresar = new Button("Ingresar");
        ingresar.setDefaultButton(true);
        ingresar.setMaxWidth(Double.MAX_VALUE);

        ingresar.setOnAction(evento -> {
            if (correo.getText().isBlank() || clave.getText().length() < 8) {
                error.setText("Escriba el correo y una clave de al menos 8 caracteres");
                return;
            }
            ingresar.setDisable(true);
            error.setText("");
            Tareas.enSegundoPlano(
                    () -> api.login(correo.getText().trim(), clave.getText()),
                    alIngresar,
                    mensaje -> {
                        error.setText(mensaje);
                        ingresar.setDisable(false);
                    });
        });

        Label titulo = new Label("Mesa de Ayuda");
        titulo.getStyleClass().add("titulo");
        raiz.getChildren().addAll(titulo, new Label("Correo"), correo, new Label("Clave"), clave, ingresar, error);
        raiz.setPadding(new Insets(28));
    }

    public Parent raiz() {
        return raiz;
    }
}
