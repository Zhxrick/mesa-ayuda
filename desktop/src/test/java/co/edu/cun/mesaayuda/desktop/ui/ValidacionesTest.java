package co.edu.cun.mesaayuda.desktop.ui;

import co.edu.cun.mesaayuda.desktop.api.Modelos;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Lógica de la interfaz que no necesita abrir ventanas. */
class ValidacionesTest {

    @Test
    void asuntoCortoEsRechazado() {
        assertTrue(DialogoNuevoTicket.validar("abc", "c", "k").contains("al menos"));
    }

    @Test
    void faltaClienteOCategoria() {
        assertEquals("Seleccione el cliente y la categoría", DialogoNuevoTicket.validar("Asunto válido", null, "k"));
    }

    @Test
    void datosCompletosSonValidos() {
        assertNull(DialogoNuevoTicket.validar("  Asunto válido  ", "c", "k"));
    }

    @Test
    void textoDeMetricasIncluyeTodosLosEstados() {
        String texto = VistaPrincipal.textoMetricas(new Modelos.Metricas(2, Map.of("abierto", 2), null));
        assertTrue(texto.startsWith("Total: 2"));
        assertTrue(texto.contains("en proceso: 0"));
        assertTrue(texto.endsWith("—"));
    }
}
