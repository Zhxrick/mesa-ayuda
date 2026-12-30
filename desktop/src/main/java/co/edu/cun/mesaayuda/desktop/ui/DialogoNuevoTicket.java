package co.edu.cun.mesaayuda.desktop.ui;

import co.edu.cun.mesaayuda.desktop.api.ApiCliente;
import co.edu.cun.mesaayuda.desktop.api.Modelos;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;

import java.util.List;

/** Formulario para crear un ticket. Valida lo básico antes de llamar a la API. */
public class DialogoNuevoTicket {

    static final int ASUNTO_MINIMO = 5;
    private static final List<String> PRIORIDADES = List.of("baja", "media", "alta", "critica");

    private final ApiCliente api;

    public DialogoNuevoTicket(ApiCliente api) {
        this.api = api;
    }

    public void mostrar(Runnable alCrear) {
        Tareas.enSegundoPlano(api::catalogos, catalogos -> abrir(catalogos, alCrear), Tareas::mostrarError);
    }

    static String validar(String asunto, Object cliente, Object categoria) {
        if (asunto == null || asunto.trim().length() < ASUNTO_MINIMO) {
            return "El asunto debe tener al menos " + ASUNTO_MINIMO + " caracteres";
        }
        if (cliente == null || categoria == null) {
            return "Seleccione el cliente y la categoría";
        }
        return null;
    }

    private void abrir(Modelos.Catalogos catalogos, Runnable alCrear) {
        TextField asunto = new TextField();
        TextArea descripcion = new TextArea();
        descripcion.setPrefRowCount(3);
        ComboBox<Modelos.ItemCatalogo> cliente = new ComboBox<>();
        cliente.getItems().addAll(catalogos.clientes());
        ComboBox<Modelos.ItemCatalogo> categoria = new ComboBox<>();
        categoria.getItems().addAll(catalogos.categorias());
        ComboBox<String> prioridad = new ComboBox<>();
        prioridad.getItems().addAll(PRIORIDADES);
        prioridad.setValue("media");

        GridPane formulario = new GridPane();
        formulario.setHgap(10);
        formulario.setVgap(10);
        formulario.setPadding(new Insets(16));
        formulario.addRow(0, new Label("Asunto"), asunto);
        formulario.addRow(1, new Label("Descripción"), descripcion);
        formulario.addRow(2, new Label("Cliente"), cliente);
        formulario.addRow(3, new Label("Categoría"), categoria);
        formulario.addRow(4, new Label("Prioridad"), prioridad);

        Dialog<ButtonType> dialogo = new Dialog<>();
        dialogo.setTitle("Nuevo ticket");
        dialogo.getDialogPane().setContent(formulario);
        dialogo.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialogo.showAndWait().filter(ButtonType.OK::equals).ifPresent(boton -> {
            String error = validar(asunto.getText(), cliente.getValue(), categoria.getValue());
            if (error != null) {
                Tareas.mostrarError(error);
                return;
            }
            Modelos.NuevoTicket nuevo = new Modelos.NuevoTicket(asunto.getText().trim(), descripcion.getText().trim(),
                    prioridad.getValue(), cliente.getValue().id(), categoria.getValue().id());
            Tareas.enSegundoPlano(() -> api.crearTicket(nuevo), ticket -> alCrear.run(), Tareas::mostrarError);
        });
    }
}
