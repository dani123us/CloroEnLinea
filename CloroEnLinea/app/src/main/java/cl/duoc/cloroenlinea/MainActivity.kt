package cl.duoc.cloroenlinea

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import cl.duoc.cloroenlinea.ui.navigation.AppNavHost
import cl.duoc.cloroenlinea.ui.theme.CloroEnLineaTheme

/** Única Activity de la app: todo lo demás son pantallas Compose dentro del NavHost. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CloroEnLineaTheme {
                AppNavHost()
            }
        }
    }
}
