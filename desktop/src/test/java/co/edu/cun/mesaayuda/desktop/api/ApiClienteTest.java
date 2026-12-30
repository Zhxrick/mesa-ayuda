package co.edu.cun.mesaayuda.desktop.api;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prueba el cliente contra un servidor HTTP local que simula la API. */
class ApiClienteTest {

    private HttpServer servidor;
    private ApiCliente api;
    private final AtomicReference<String> autorizacionRecibida = new AtomicReference<>();

    @BeforeEach
    void iniciar() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        responder("/api/auth/login", 200, "{\"token\":\"abc\",\"nombre\":\"Ana\",\"rol\":\"agente\"}");
        responder("/api/tickets", 200, "[{\"id\":1,\"asunto\":\"Sin acceso\",\"descripcion\":\"\",\"prioridad\":\"alta\","
                + "\"estado\":\"abierto\",\"creado_en\":\"2026-12-20T10:15:30.123456\",\"resuelto_en\":null,"
                + "\"cliente_id\":1,\"categoria_id\":2,\"agente_id\":1}]");
        responder("/api/tickets/9/estado", 409, "{\"detail\":\"No se puede pasar de 'abierto' a 'cerrado'\"}");
        responder("/api/metricas", 200, "{\"total\":3,\"por_estado\":{\"abierto\":2,\"resuelto\":1},"
                + "\"horas_promedio_resolucion\":null}");
        servidor.start();
        api = new ApiCliente("http://127.0.0.1:" + servidor.getAddress().getPort() + "/");
    }

    @AfterEach
    void detener() {
        servidor.stop(0);
    }

    @Test
    void loginGuardaElTokenYLoEnviaEnLasSiguientesPeticiones() throws ApiException {
        Modelos.Sesion sesion = api.login("ana@test.co", "Clave-12345");
        assertEquals("Ana", sesion.nombre());

        List<Modelos.Ticket> tickets = api.listarTickets(null);
        assertEquals("Bearer abc", autorizacionRecibida.get());
        assertEquals(1, tickets.size());
        assertEquals("abierto", tickets.get(0).estado());
        assertEquals(10, tickets.get(0).creadoEn().getHour());
        assertNull(tickets.get(0).resueltoEn());
    }

    @Test
    void errorDeNegocioLlegaConElMensajeDeLaApi() {
        ApiException error = assertThrows(ApiException.class, () -> api.cambiarEstado(9, "cerrado"));
        assertEquals(409, error.codigo());
        assertTrue(error.getMessage().contains("No se puede pasar"));
    }

    @Test
    void metricasAceptanPromedioNulo() throws ApiException {
        Modelos.Metricas metricas = api.metricas();
        assertEquals(3, metricas.total());
        assertNull(metricas.horasPromedio());
    }

    @Test
    void servidorCaidoDaMensajeClaro() {
        ApiCliente sinServidor = new ApiCliente("http://127.0.0.1:1");
        ApiException error = assertThrows(ApiException.class, () -> sinServidor.metricas());
        assertTrue(error.getMessage().startsWith("No fue posible comunicarse"));
    }

    private void responder(String ruta, int codigo, String cuerpo) {
        servidor.createContext(ruta, intercambio -> {
            autorizacionRecibida.set(intercambio.getRequestHeaders().getFirst("Authorization"));
            byte[] bytes = cuerpo.getBytes(StandardCharsets.UTF_8);
            intercambio.getResponseHeaders().add("Content-Type", "application/json");
            intercambio.sendResponseHeaders(codigo, bytes.length);
            intercambio.getResponseBody().write(bytes);
            intercambio.close();
        });
    }
}
