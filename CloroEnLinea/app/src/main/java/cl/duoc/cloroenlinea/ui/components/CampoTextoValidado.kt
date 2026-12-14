package cl.duoc.cloroenlinea.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation

/**
 * Campo de texto REUTILIZABLE para todos los formularios.
 * Recibe el mensaje de error desde el ViewModel y lo muestra de forma estándar:
 *  - borde y etiqueta en rojo (isError)
 *  - ícono de error a la derecha
 *  - mensaje bajo el campo, con animación al aparecer
 * La pantalla NO decide si hay error: solo lo muestra (validación desacoplada).
 */
@Composable
fun CampoTextoValidado(
    valor: String,
    onValorChange: (String) -> Unit,
    etiqueta: String,
    error: String?,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    placeholder: String? = null,
    ayuda: String? = null,
    sufijo: String? = null,
    teclado: KeyboardOptions = KeyboardOptions.Default,
    acciones: KeyboardActions = KeyboardActions.Default,
    esPassword: Boolean = false,
    mostrarPassword: Boolean = false,
    onAlternarPassword: () -> Unit = {},
    lineasMinimas: Int = 1,
    maxCaracteres: Int? = null,
    habilitado: Boolean = true
) {
    val textoInferior = error ?: ayuda
    OutlinedTextField(
        value = valor,
        onValueChange = onValorChange,
        modifier = modifier.fillMaxWidth(),
        enabled = habilitado,
        label = { Text(etiqueta) },
        placeholder = placeholder?.let { { Text(it) } },
        leadingIcon = icono?.let { { Icon(it, contentDescription = null) } },
        trailingIcon = if (error != null || esPassword) {
            {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (error != null) {
                        Icon(Icons.Filled.Error, contentDescription = "Error", tint = MaterialTheme.colorScheme.error)
                    }
                    if (esPassword) {
                        IconButton(onClick = onAlternarPassword) {
                            Icon(
                                if (mostrarPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (mostrarPassword) "Ocultar contraseña" else "Mostrar contraseña"
                            )
                        }
                    }
                }
            }
        } else null,
        suffix = sufijo?.let { { Text(it) } },
        isError = error != null,
        supportingText = if (textoInferior != null || maxCaracteres != null) {
            {
                Row {
                    AnimatedContent(
                        targetState = textoInferior ?: "",
                        transitionSpec = { (fadeIn() + slideInVertically { -it / 2 }) togetherWith fadeOut() },
                        modifier = Modifier.weight(1f),
                        label = "mensajeCampo"
                    ) { texto -> Text(texto) }
                    if (maxCaracteres != null) Text("${valor.length}/$maxCaracteres")
                }
            }
        } else null,
        visualTransformation = if (esPassword && !mostrarPassword) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = teclado,
        keyboardActions = acciones,
        singleLine = lineasMinimas == 1,
        minLines = lineasMinimas
    )
}
