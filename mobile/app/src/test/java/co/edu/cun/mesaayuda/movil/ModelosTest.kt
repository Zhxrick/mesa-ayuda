package co.edu.cun.mesaayuda.movil

import co.edu.cun.mesaayuda.movil.datos.ItemCatalogo
import co.edu.cun.mesaayuda.movil.datos.Json
import co.edu.cun.mesaayuda.movil.datos.etiqueta
import co.edu.cun.mesaayuda.movil.datos.validarNuevoTicket
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelosTest {

    private val item = ItemCatalogo(1, "Cliente Uno")

    @Test
    fun leeListaDeTicketsDeLaApi() {
        val json = """[{"id":3,"asunto":"Sin acceso","descripcion":"","prioridad":"alta","estado":"en_proceso",
            "creado_en":"2026-12-20T10:15:30.123456","resuelto_en":null,"cliente_id":1,"categoria_id":2,"agente_id":1}]"""
        val tickets = Json.tickets(json)
        assertEquals(1, tickets.size)
        assertEquals("en_proceso", tickets[0].estado)
        assertEquals("2026-12-20 10:15", tickets[0].creadoEn)
    }

    @Test
    fun metricasConPromedioNulo() {
        val m = Json.metricas("""{"total":2,"por_estado":{"abierto":2},"horas_promedio_resolucion":null}""")
        assertEquals(2, m.total)
        assertEquals(2, m.porEstado["abierto"])
        assertNull(m.horasPromedio)
    }

    @Test
    fun mensajeDeErrorDeNegocio() {
        assertEquals("No se puede pasar de 'abierto' a 'cerrado'",
            Json.mensajeError("""{"detail":"No se puede pasar de 'abierto' a 'cerrado'"}"""))
    }

    @Test
    fun mensajeDeErrorDeValidacionYTextoNoJson() {
        assertTrue(Json.mensajeError("""{"detail":[{"msg":"campo requerido"}]}""").startsWith("Datos inválidos"))
        assertEquals("El servidor rechazó la operación", Json.mensajeError("<html>"))
    }

    @Test
    fun validacionDelFormulario() {
        assertTrue(validarNuevoTicket("abc", item, item)!!.contains("al menos"))
        assertEquals("Seleccione el cliente y la categoría", validarNuevoTicket("Asunto válido", null, item))
        assertNull(validarNuevoTicket("Asunto válido", item, item))
    }

    @Test
    fun etiquetaReemplazaGuionBajo() {
        assertEquals("en proceso", etiqueta("en_proceso"))
    }
}
