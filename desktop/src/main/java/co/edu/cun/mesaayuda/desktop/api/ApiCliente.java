package co.edu.cun.mesaayuda.desktop.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Cliente HTTP de la API de la mesa de ayuda. No conoce la interfaz gráfica. */
public class ApiCliente {

    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(10);

    private final String urlBase;
    private final HttpClient http;
    private final ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule());
    private String token;

    public ApiCliente(String urlBase) {
        this.urlBase = Objects.requireNonNull(urlBase).replaceAll("/+$", "");
        this.http = HttpClient.newBuilder().connectTimeout(TIEMPO_MAXIMO).build();
    }

    public Modelos.Sesion login(String correo, String clave) throws ApiException {
        Modelos.Sesion sesion = enviar("POST", "/api/auth/login", Map.of("correo", correo, "clave", clave),
                new TypeReference<>() { });
        this.token = sesion.token();
        return sesion;
    }

    public List<Modelos.Ticket> listarTickets(String estado) throws ApiException {
        String ruta = (estado == null || estado.isBlank()) ? "/api/tickets" : "/api/tickets?estado=" + estado;
        return enviar("GET", ruta, null, new TypeReference<>() { });
    }

    public Modelos.Ticket crearTicket(Modelos.NuevoTicket nuevo) throws ApiException {
        return enviar("POST", "/api/tickets", nuevo, new TypeReference<>() { });
    }

    public Modelos.Ticket cambiarEstado(long ticketId, String estado) throws ApiException {
        return enviar("PATCH", "/api/tickets/" + ticketId + "/estado", Map.of("estado", estado),
                new TypeReference<>() { });
    }

    public Modelos.Catalogos catalogos() throws ApiException {
        return enviar("GET", "/api/catalogos", null, new TypeReference<>() { });
    }

    public Modelos.Metricas metricas() throws ApiException {
        return enviar("GET", "/api/metricas", null, new TypeReference<>() { });
    }

    private <T> T enviar(String metodo, String ruta, Object cuerpo, TypeReference<T> tipo) throws ApiException {
        try {
            HttpRequest.Builder peticion = HttpRequest.newBuilder(URI.create(urlBase + ruta))
                    .timeout(TIEMPO_MAXIMO)
                    .header("Content-Type", "application/json");
            if (token != null) {
                peticion.header("Authorization", "Bearer " + token);
            }
            HttpRequest.BodyPublisher contenido = cuerpo == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(cuerpo));
            HttpResponse<String> respuesta = http.send(peticion.method(metodo, contenido).build(),
                    HttpResponse.BodyHandlers.ofString());

            if (respuesta.statusCode() >= 400) {
                throw new ApiException(respuesta.statusCode(), mensajeDeError(respuesta.body()));
            }
            return json.readValue(respuesta.body(), tipo);
        } catch (IOException error) {
            throw new ApiException("No fue posible comunicarse con el servidor: " + error.getMessage(), error);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new ApiException("La operación fue interrumpida", error);
        }
    }

    private String mensajeDeError(String cuerpo) {
        try {
            JsonNode detalle = json.readTree(cuerpo).path("detail");
            if (detalle.isTextual()) {
                return detalle.asText();
            }
            if (detalle.isArray() && !detalle.isEmpty()) {
                return "Datos inválidos: " + detalle.get(0).path("msg").asText();
            }
        } catch (IOException ignorado) {
            // El cuerpo no es JSON: se usa el mensaje genérico.
        }
        return "El servidor rechazó la operación";
    }
}
