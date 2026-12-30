package co.edu.cun.mesaayuda.desktop.ui;

import co.edu.cun.mesaayuda.desktop.api.ApiCliente;
import co.edu.cun.mesaayuda.desktop.api.Modelos;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;

/** Lista de tickets con filtro, métricas y acciones de cambio de estado. */
public class VistaPrincipal {

    static final List<String> ESTADOS = List.of("abierto", "en_proceso", "resuelto", "cerrado");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ApiCliente api;
    private final BorderPane raiz = new BorderPane();
    private final TableView<Modelos.Ticket> tabla = new TableView<>();
    private final ComboBox<String> filtro = new ComboBox<>();
    private final Label resumen = new Label();

    public VistaPrincipal(ApiCliente api, Modelos.Sesion sesion) {
        this.api = api;
        configurarTabla();

        filtro.getItems().add("todos");
        filtro.getItems().addAll(ESTADOS);
        filtro.setValue("todos");
        filtro.setOnAction(evento -> recargar());

        ComboBox<String> nuevoEstado = new ComboBox<>(FXCollections.observableArrayList(ESTADOS));
        nuevoEstado.setPromptText("Nuevo estado");
        Button aplicar = new Button("Cambiar estado");
        aplicar.setOnAction(evento -> cambiarEstado(nuevoEstado.getValue()));

        Button nuevo = new Button("Nuevo ticket");
        nuevo.setOnAction(evento -> new DialogoNuevoTicket(api).mostrar(this::recargar));
        Button actualizar = new Button("Actualizar");
        actualizar.setOnAction(evento -> recargar());

        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox barra = new HBox(8, new Label("Estado:"), filtro, actualizar, nuevo, espacio,
                new Label(sesion.nombre() + " (" + sesion.rol() + ")"));
        HBox acciones = new HBox(8, new Label("Ticket seleccionado:"), nuevoEstado, aplicar);

        raiz.setTop(new VBox(8, barra, resumen));
        raiz.setCenter(tabla);
        raiz.setBottom(acciones);
        raiz.setPadding(new Insets(12));
        BorderPane.setMargin(tabla, new Insets(8, 0, 8, 0));
    }

    public Parent raiz() {
        return raiz;
    }

    public void recargar() {
        String estado = "todos".equals(filtro.getValue()) ? null : filtro.getValue();
        Tareas.enSegundoPlano(() -> api.listarTickets(estado),
                tickets -> tabla.setItems(FXCollections.observableArrayList(tickets)),
                Tareas::mostrarError);
        Tareas.enSegundoPlano(api::metricas, m -> resumen.setText(textoMetricas(m)), Tareas::mostrarError);
    }

    static String textoMetricas(Modelos.Metricas m) {
        String horas = m.horasPromedio() == null ? "—" : String.format("%.1f h", m.horasPromedio());
        StringBuilder texto = new StringBuilder("Total: " + m.total());
        for (String estado : ESTADOS) {
            texto.append("   ").append(estado.replace('_', ' ')).append(": ").append(m.porEstado().getOrDefault(estado, 0));
        }
        return texto.append("   Promedio de resolución: ").append(horas).toString();
    }

    private void cambiarEstado(String estado) {
        Modelos.Ticket seleccionado = tabla.getSelectionModel().getSelectedItem();
        if (seleccionado == null || estado == null) {
            Tareas.mostrarError("Seleccione un ticket y el nuevo estado");
            return;
        }
        // La API valida el flujo permitido; si no aplica, devuelve el motivo y se muestra tal cual.
        Tareas.enSegundoPlano(() -> api.cambiarEstado(seleccionado.id(), estado), ticket -> recargar(),
                Tareas::mostrarError);
    }

    private void configurarTabla() {
        tabla.getColumns().add(columna("#", t -> String.valueOf(t.id()), 60));
        tabla.getColumns().add(columna("Asunto", Modelos.Ticket::asunto, 360));
        tabla.getColumns().add(columna("Prioridad", Modelos.Ticket::prioridad, 100));
        tabla.getColumns().add(columna("Estado", t -> t.estado().replace('_', ' '), 110));
        tabla.getColumns().add(columna("Creado", t -> t.creadoEn().format(FECHA), 150));
        tabla.setPlaceholder(new Label("No hay tickets con ese filtro"));
    }

    private TableColumn<Modelos.Ticket, String> columna(String titulo,
            Function<Modelos.Ticket, String> valor, double ancho) {
        TableColumn<Modelos.Ticket, String> columna = new TableColumn<>(titulo);
        columna.setCellValueFactory(fila -> new SimpleStringProperty(valor.apply(fila.getValue())));
        columna.setPrefWidth(ancho);
        return columna;
    }
}
