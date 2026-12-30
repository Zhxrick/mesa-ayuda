package co.edu.cun.mesaayuda.movil

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import co.edu.cun.mesaayuda.movil.ui.MesaViewModel
import co.edu.cun.mesaayuda.movil.ui.PantallaLogin
import co.edu.cun.mesaayuda.movil.ui.PantallaTickets

class MainActivity : ComponentActivity() {

    private val vm: MesaViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface {
                    if (vm.sesion == null) PantallaLogin(vm) else PantallaTickets(vm)
                }
            }
        }
    }
}
