package co.edu.cun.mesaayuda.movil.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.edu.cun.mesaayuda.movil.datos.ApiError
import co.edu.cun.mesaayuda.movil.datos.ApiMovil
import co.edu.cun.mesaayuda.movil.datos.Catalogos
import co.edu.cun.mesaayuda.movil.datos.Metricas
import co.edu.cun.mesaayuda.movil.datos.Sesion
import co.edu.cun.mesaayuda.movil.datos.Ticket
import kotlinx.coroutines.launch

/** Estado de la aplicación. Las pantallas solo leen este estado y llaman a sus acciones. */
class MesaViewModel : ViewModel() {

    private var api: ApiMovil? = null

    var sesion by mutableStateOf<Sesion?>(null); private set
    var tickets by mutableStateOf<List<Ticket>>(emptyList()); private set
    var metricas by mutableStateOf<Metricas?>(null); private set
    var catalogos by mutableStateOf<Catalogos?>(null); private set
    var filtro by mutableStateOf<String?>(null); private set
    var cargando by mutableStateOf(false); private set
    var mensaje by mutableStateOf<String?>(null)

    fun ingresar(url: String, correo: String, clave: String) = ejecutar {
        val cliente = ApiMovil(url)
        sesion = cliente.login(correo.trim(), clave)
        api = cliente
        catalogos = cliente.catalogos()
        recargarDatos(cliente)
    }

    fun filtrar(estado: String?) {
        filtro = estado
        recargar()
    }

    fun recargar() = ejecutar { api?.let { recargarDatos(it) } }

    fun cambiarEstado(ticket: Ticket, estado: String) = ejecutar {
        api?.let {
            it.cambiarEstado(ticket.id, estado)
            recargarDatos(it)
        }
    }

    fun crearTicket(asunto: String, prioridad: String, clienteId: Int, categoriaId: Int) = ejecutar {
        api?.let {
            it.crearTicket(asunto, prioridad, clienteId, categoriaId)
            recargarDatos(it)
            mensaje = "Ticket creado"
        }
    }

    fun salir() {
        api = null
        sesion = null
        tickets = emptyList()
        metricas = null
    }

    private suspend fun recargarDatos(cliente: ApiMovil) {
        tickets = cliente.tickets(filtro)
        metricas = cliente.metricas()
    }

    private fun ejecutar(accion: suspend () -> Unit) {
        viewModelScope.launch {
            cargando = true
            mensaje = null
            try {
                accion()
            } catch (error: ApiError) {
                mensaje = error.message
            } finally {
                cargando = false
            }
        }
    }
}
