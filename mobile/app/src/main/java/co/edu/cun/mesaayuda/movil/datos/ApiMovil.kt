package co.edu.cun.mesaayuda.movil.datos

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class ApiError(mensaje: String, val codigo: Int = 0) : Exception(mensaje)

/** Cliente HTTP de la API. Todas las llamadas corren fuera del hilo principal. */
class ApiMovil(urlBase: String) {

    private val base = urlBase.trimEnd('/')
    private var token: String? = null

    suspend fun login(correo: String, clave: String): Sesion {
        val cuerpo = JSONObject().put("correo", correo).put("clave", clave).toString()
        return Json.sesion(enviar("POST", "/api/auth/login", cuerpo)).also { token = it.token }
    }

    suspend fun tickets(estado: String?): List<Ticket> =
        Json.tickets(enviar("GET", if (estado == null) "/api/tickets" else "/api/tickets?estado=$estado"))

    suspend fun metricas(): Metricas = Json.metricas(enviar("GET", "/api/metricas"))

    suspend fun catalogos(): Catalogos = Json.catalogos(enviar("GET", "/api/catalogos"))

    suspend fun cambiarEstado(id: Long, estado: String) {
        enviar("POST", "/api/tickets/$id/estado", JSONObject().put("estado", estado).toString())
    }

    suspend fun crearTicket(asunto: String, prioridad: String, clienteId: Int, categoriaId: Int) {
        val cuerpo = JSONObject()
            .put("asunto", asunto.trim()).put("prioridad", prioridad)
            .put("cliente_id", clienteId).put("categoria_id", categoriaId)
        enviar("POST", "/api/tickets", cuerpo.toString())
    }

    private suspend fun enviar(metodo: String, ruta: String, cuerpo: String? = null): String =
        withContext(Dispatchers.IO) {
            val conexion = URL(base + ruta).openConnection() as HttpURLConnection
            try {
                conexion.requestMethod = metodo
                conexion.connectTimeout = TIEMPO_MS
                conexion.readTimeout = TIEMPO_MS
                conexion.setRequestProperty("Content-Type", "application/json")
                token?.let { conexion.setRequestProperty("Authorization", "Bearer $it") }
                if (cuerpo != null) {
                    conexion.doOutput = true
                    conexion.outputStream.use { it.write(cuerpo.toByteArray()) }
                }
                val codigo = conexion.responseCode
                val flujo = if (codigo >= 400) conexion.errorStream else conexion.inputStream
                val texto = flujo?.bufferedReader()?.use { it.readText() }.orEmpty()
                if (codigo >= 400) throw ApiError(Json.mensajeError(texto), codigo)
                texto
            } catch (error: IOException) {
                throw ApiError("No fue posible comunicarse con el servidor (${error.message})")
            } finally {
                conexion.disconnect()
            }
        }

    private companion object {
        const val TIEMPO_MS = 10_000
    }
}
