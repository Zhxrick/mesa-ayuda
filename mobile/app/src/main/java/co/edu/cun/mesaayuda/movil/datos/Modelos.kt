package co.edu.cun.mesaayuda.movil.datos

import org.json.JSONArray
import org.json.JSONObject

/** Contratos de la API (mismos nombres de campos que el backend). */
data class Sesion(val token: String, val nombre: String, val rol: String)

data class Ticket(
    val id: Long,
    val asunto: String,
    val prioridad: String,
    val estado: String,
    val creadoEn: String,
)

data class ItemCatalogo(val id: Int, val nombre: String)

data class Catalogos(val clientes: List<ItemCatalogo>, val categorias: List<ItemCatalogo>)

data class Metricas(val total: Int, val porEstado: Map<String, Int>, val horasPromedio: Double?)

val ESTADOS = listOf("abierto", "en_proceso", "resuelto", "cerrado")
val PRIORIDADES = listOf("baja", "media", "alta", "critica")
const val ASUNTO_MINIMO = 5

fun etiqueta(valor: String): String = valor.replace('_', ' ')

/** Devuelve el motivo por el que el formulario no es válido, o null si se puede enviar. */
fun validarNuevoTicket(asunto: String, cliente: ItemCatalogo?, categoria: ItemCatalogo?): String? = when {
    asunto.trim().length < ASUNTO_MINIMO -> "El asunto debe tener al menos $ASUNTO_MINIMO caracteres"
    cliente == null || categoria == null -> "Seleccione el cliente y la categoría"
    else -> null
}

object Json {
    fun sesion(texto: String) = JSONObject(texto).let {
        Sesion(it.getString("token"), it.getString("nombre"), it.getString("rol"))
    }

    fun ticket(o: JSONObject) = Ticket(
        id = o.getLong("id"),
        asunto = o.getString("asunto"),
        prioridad = o.getString("prioridad"),
        estado = o.getString("estado"),
        creadoEn = o.getString("creado_en").replace('T', ' ').take(16),
    )

    fun tickets(texto: String): List<Ticket> = JSONArray(texto).let { arr ->
        (0 until arr.length()).map { ticket(arr.getJSONObject(it)) }
    }

    fun catalogos(texto: String): Catalogos = JSONObject(texto).let {
        Catalogos(items(it.getJSONArray("clientes")), items(it.getJSONArray("categorias")))
    }

    fun metricas(texto: String): Metricas = JSONObject(texto).let { o ->
        val porEstado = o.getJSONObject("por_estado")
        Metricas(
            total = o.getInt("total"),
            porEstado = porEstado.keys().asSequence().associateWith { porEstado.getInt(it) },
            horasPromedio = if (o.isNull("horas_promedio_resolucion")) null else o.getDouble("horas_promedio_resolucion"),
        )
    }

    /** Extrae el mensaje legible de un error de la API (FastAPI usa el campo "detail"). */
    fun mensajeError(texto: String): String = runCatching {
        when (val detalle = JSONObject(texto).opt("detail")) {
            is String -> detalle
            is JSONArray -> "Datos inválidos: " + detalle.getJSONObject(0).optString("msg")
            else -> null
        }
    }.getOrNull() ?: "El servidor rechazó la operación"

    private fun items(arr: JSONArray) = (0 until arr.length()).map {
        val o = arr.getJSONObject(it)
        ItemCatalogo(o.getInt("id"), o.getString("nombre"))
    }
}
