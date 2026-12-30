package co.edu.cun.mesaayuda.desktop.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** Contratos JSON de la API (mismos nombres que en el backend). */
public final class Modelos {

    private Modelos() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Sesion(String token, String nombre, String rol) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Ticket(
            long id,
            String asunto,
            String descripcion,
            String prioridad,
            String estado,
            @JsonProperty("creado_en") LocalDateTime creadoEn,
            @JsonProperty("resuelto_en") LocalDateTime resueltoEn,
            @JsonProperty("cliente_id") int clienteId,
            @JsonProperty("categoria_id") int categoriaId) {
    }

    public record NuevoTicket(
            String asunto,
            String descripcion,
            String prioridad,
            @JsonProperty("cliente_id") int clienteId,
            @JsonProperty("categoria_id") int categoriaId) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ItemCatalogo(int id, String nombre) {
        @Override
        public String toString() {
            return nombre;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Catalogos(List<ItemCatalogo> clientes, List<ItemCatalogo> categorias) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Metricas(
            int total,
            @JsonProperty("por_estado") Map<String, Integer> porEstado,
            @JsonProperty("horas_promedio_resolucion") Double horasPromedio) {
    }
}
