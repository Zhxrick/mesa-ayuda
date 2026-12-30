package co.edu.cun.mesaayuda.desktop.ui;

import co.edu.cun.mesaayuda.desktop.api.ApiException;
import javafx.concurrent.Task;
import javafx.scene.control.Alert;

import java.util.function.Consumer;

/** Ejecuta llamadas a la API fuera del hilo de la interfaz para que la ventana no se congele. */
final class Tareas {

    @FunctionalInterface
    interface LlamadaApi<T> {
        T ejecutar() throws ApiException;
    }

    private Tareas() {
    }

    static <T> void enSegundoPlano(LlamadaApi<T> llamada, Consumer<T> alTerminar, Consumer<String> alFallar) {
        Task<T> tarea = new Task<>() {
            @Override
            protected T call() throws ApiException {
                return llamada.ejecutar();
            }
        };
        tarea.setOnSucceeded(evento -> alTerminar.accept(tarea.getValue()));
        tarea.setOnFailed(evento -> alFallar.accept(tarea.getException().getMessage()));
        Thread hilo = new Thread(tarea, "llamada-api");
        hilo.setDaemon(true);
        hilo.start();
    }

    static void mostrarError(String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.ERROR, mensaje);
        alerta.setHeaderText("No se pudo completar la operación");
        alerta.showAndWait();
    }
}
