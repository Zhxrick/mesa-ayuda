package co.edu.cun.mesaayuda.movil.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import co.edu.cun.mesaayuda.movil.datos.ESTADOS
import co.edu.cun.mesaayuda.movil.datos.ItemCatalogo
import co.edu.cun.mesaayuda.movil.datos.PRIORIDADES
import co.edu.cun.mesaayuda.movil.datos.Ticket
import co.edu.cun.mesaayuda.movil.datos.etiqueta
import co.edu.cun.mesaayuda.movil.datos.validarNuevoTicket

/** URL por defecto: el emulador de Android ve el equipo anfitrión como 10.0.2.2. */
private const val URL_EMULADOR = "http://10.0.2.2:8800"

@Composable
fun PantallaLogin(vm: MesaViewModel) {
    var url by remember { mutableStateOf(URL_EMULADOR) }
    var correo by remember { mutableStateOf("") }
    var clave by remember { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Mesa de Ayuda", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        OutlinedTextField(url, { url = it }, label = { Text("Servidor") }, singleLine = true,
            modifier = Modifier.fillMaxWidth())
        OutlinedTextField(correo, { correo = it }, label = { Text("Correo") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(clave, { clave = it }, label = { Text("Clave") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password), modifier = Modifier.fillMaxWidth())
        Button(
            onClick = { vm.ingresar(url, correo, clave) },
            enabled = !vm.cargando && correo.isNotBlank() && clave.length >= 8,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Ingresar") }
        if (vm.cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
        vm.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaTickets(vm: MesaViewModel) {
    var seleccionado by remember { mutableStateOf<Ticket?>(null) }
    var creando by remember { mutableStateOf(false) }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Tickets") },
            actions = {
                TextButton(onClick = { creando = true }) { Text("Nuevo") }
                TextButton(onClick = vm::salir) { Text("Salir") }
            },
        )
    }) { relleno ->
        Column(Modifier.padding(relleno).padding(horizontal = 12.dp)) {
            vm.metricas?.let { m ->
                val horas = m.horasPromedio?.let { "%.1f h".format(it) } ?: "—"
                Text("Total ${m.total} · Promedio de resolución $horas", style = MaterialTheme.typography.bodyMedium)
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { FilterChip(vm.filtro == null, { vm.filtrar(null) }, label = { Text("todos") }) }
                items(ESTADOS) { e -> FilterChip(vm.filtro == e, { vm.filtrar(e) }, label = { Text(etiqueta(e)) }) }
            }
            if (vm.cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
            vm.mensaje?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vm.tickets, key = { it.id }) { t -> TarjetaTicket(t) { seleccionado = t } }
            }
        }
    }

    seleccionado?.let { t ->
        DialogoEstado(t, onElegir = { estado -> vm.cambiarEstado(t, estado); seleccionado = null },
            onCerrar = { seleccionado = null })
    }
    if (creando) {
        DialogoNuevo(vm, onCerrar = { creando = false })
    }
}

@Composable
private fun TarjetaTicket(t: Ticket, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(12.dp)) {
            Text("#${t.id} · ${t.asunto}", fontWeight = FontWeight.SemiBold)
            Text("${etiqueta(t.estado)} · prioridad ${t.prioridad} · ${t.creadoEn}",
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun DialogoEstado(t: Ticket, onElegir: (String) -> Unit, onCerrar: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Ticket #${t.id}") },
        text = {
            Column {
                Text("Estado actual: ${etiqueta(t.estado)}. Elija el nuevo estado:")
                ESTADOS.filter { it != t.estado }.forEach { e ->
                    TextButton(onClick = { onElegir(e) }) { Text(etiqueta(e)) }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } },
    )
}

@Composable
private fun DialogoNuevo(vm: MesaViewModel, onCerrar: () -> Unit) {
    val catalogos = vm.catalogos ?: return
    var asunto by remember { mutableStateOf("") }
    var prioridad by remember { mutableStateOf("media") }
    var cliente by remember { mutableStateOf<ItemCatalogo?>(catalogos.clientes.firstOrNull()) }
    var categoria by remember { mutableStateOf<ItemCatalogo?>(catalogos.categorias.firstOrNull()) }
    val error = validarNuevoTicket(asunto, cliente, categoria)

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text("Nuevo ticket") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(asunto, { asunto = it }, label = { Text("Asunto") }, singleLine = true)
                Selector("Cliente", catalogos.clientes, cliente) { cliente = it }
                Selector("Categoría", catalogos.categorias, categoria) { categoria = it }
                Selector("Prioridad", PRIORIDADES.map { ItemCatalogo(0, it) }, ItemCatalogo(0, prioridad)) {
                    prioridad = it.nombre
                }
                if (asunto.isNotEmpty() && error != null) Text(error, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button(enabled = error == null, onClick = {
                vm.crearTicket(asunto, prioridad, cliente!!.id, categoria!!.id)
                onCerrar()
            }) { Text("Crear") }
        },
        dismissButton = { TextButton(onClick = onCerrar) { Text("Cancelar") } },
    )
}

/** Selector simple: avanza a la siguiente opción en cada toque (suficiente para listas cortas). */
@Composable
private fun Selector(titulo: String, opciones: List<ItemCatalogo>, actual: ItemCatalogo?, onCambio: (ItemCatalogo) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(enabled = opciones.isNotEmpty()) {
        val siguiente = (opciones.indexOfFirst { it.nombre == actual?.nombre } + 1) % opciones.size
        onCambio(opciones[siguiente])
    }.padding(vertical = 6.dp)) {
        Text("$titulo: ", fontWeight = FontWeight.SemiBold)
        Text(actual?.nombre ?: "—")
        Spacer(Modifier.height(0.dp))
    }
}
