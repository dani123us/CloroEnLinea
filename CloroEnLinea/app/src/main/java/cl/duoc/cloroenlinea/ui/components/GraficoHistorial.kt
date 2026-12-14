package cl.duoc.cloroenlinea.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import cl.duoc.cloroenlinea.data.local.entity.MedicionEntity
import cl.duoc.cloroenlinea.domain.RangoCloro
import cl.duoc.cloroenlinea.domain.ReglasCloro
import cl.duoc.cloroenlinea.domain.model.EstadoCloro
import cl.duoc.cloroenlinea.ui.theme.color
import cl.duoc.cloroenlinea.ui.util.Formatos
import kotlin.math.ceil
import kotlin.math.max

/**
 * Gráfico de línea del historial de cloro dibujado con Canvas (sin librerías externas).
 *  - Banda verde = rango normal (3 a 5 ppm), bandas amarillas = advertencia.
 *  - Los puntos fuera de rango se marcan con el color de su estado.
 *  - ANIMACIÓN: la línea se "dibuja" de izquierda a derecha cada vez que cambian los datos.
 */
@Composable
fun GraficoHistorial(
    mediciones: List<MedicionEntity>,
    modifier: Modifier = Modifier,
    rango: RangoCloro = ReglasCloro.RANGO_POR_DEFECTO
) {
    if (mediciones.isEmpty()) {
        EstadoVacio(Icons.AutoMirrored.Filled.ShowChart, "Sin mediciones", "No hay datos en este período", modifier)
        return
    }

    val progreso = remember { Animatable(0f) }
    LaunchedEffect(mediciones.size, mediciones.firstOrNull()?.fechaHora) {
        progreso.snapTo(0f)
        progreso.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
    }

    val medidorTexto = rememberTextMeasurer()
    val estiloEtiqueta = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val colorLinea = MaterialTheme.colorScheme.primary
    val colorGrilla = MaterialTheme.colorScheme.outlineVariant
    val colorBandaNormal = EstadoCloro.NORMAL.color().copy(alpha = 0.18f)
    val colorBandaAdvertencia = EstadoCloro.ADVERTENCIA.color().copy(alpha = 0.18f)
    val coloresEstado = mapOf(
        EstadoCloro.NORMAL to EstadoCloro.NORMAL.color(),
        EstadoCloro.ADVERTENCIA to EstadoCloro.ADVERTENCIA.color(),
        EstadoCloro.CRITICO to EstadoCloro.CRITICO.color()
    )
    val descripcion = "Gráfico con ${mediciones.size} mediciones entre " +
        "${Formatos.ppm(mediciones.minOf { it.valorPpm })} y ${Formatos.ppm(mediciones.maxOf { it.valorPpm })}"

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .semantics { contentDescription = descripcion }
    ) {
        val margenIzq = 32.dp.toPx()
        val margenDer = 8.dp.toPx()
        val margenSup = 8.dp.toPx()
        val margenInf = 22.dp.toPx()
        val ancho = size.width - margenIzq - margenDer
        val alto = size.height - margenSup - margenInf

        val yMax = max(8.0, ceil(mediciones.maxOf { it.valorPpm } + 0.5))
        fun y(valor: Double): Float = margenSup + alto * (1f - (valor / yMax).toFloat())

        val tMin = mediciones.first().fechaHora
        val tMax = mediciones.last().fechaHora
        val rangoTiempo = max(1L, tMax - tMin).toFloat()
        fun x(t: Long): Float = margenIzq + ancho * ((t - tMin) / rangoTiempo)

        // 1) Bandas de rangos
        drawRect(
            colorBandaAdvertencia,
            topLeft = Offset(margenIzq, y(rango.maxAdvertencia)),
            size = Size(ancho, y(rango.minAdvertencia) - y(rango.maxAdvertencia))
        )
        drawRect(
            colorBandaNormal,
            topLeft = Offset(margenIzq, y(rango.maxNormal)),
            size = Size(ancho, y(rango.minNormal) - y(rango.maxNormal))
        )

        // 2) Grilla horizontal con etiquetas del eje Y (ppm)
        var marca = 0
        while (marca <= yMax) {
            val yy = y(marca.toDouble())
            drawLine(colorGrilla, Offset(margenIzq, yy), Offset(margenIzq + ancho, yy), strokeWidth = 1f)
            val texto = medidorTexto.measure("$marca", estiloEtiqueta)
            drawText(texto, topLeft = Offset(margenIzq - texto.size.width - 6.dp.toPx(), yy - texto.size.height / 2f))
            marca += 2
        }

        // 3) Línea de mediciones (recortada según el progreso de la animación)
        clipRect(right = if (progreso.value >= 1f) size.width else margenIzq + ancho * progreso.value) {
            val camino = Path()
            mediciones.forEachIndexed { i, m ->
                val px = x(m.fechaHora)
                val py = y(m.valorPpm)
                if (i == 0) camino.moveTo(px, py) else camino.lineTo(px, py)
            }
            drawPath(camino, colorLinea, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

            val pocos = mediciones.size <= 40
            mediciones.forEach { m ->
                if (pocos || m.estado != EstadoCloro.NORMAL) {
                    drawCircle(
                        coloresEstado.getValue(m.estado),
                        radius = if (m.estado == EstadoCloro.NORMAL) 3.dp.toPx() else 5.dp.toPx(),
                        center = Offset(x(m.fechaHora), y(m.valorPpm))
                    )
                }
            }
        }

        // 4) Etiquetas del eje X: primera y última fecha
        val inicio = medidorTexto.measure(Formatos.fechaCorta(tMin), estiloEtiqueta)
        drawText(inicio, topLeft = Offset(margenIzq, size.height - inicio.size.height))
        if (tMax != tMin) {
            val fin = medidorTexto.measure(Formatos.fechaCorta(tMax), estiloEtiqueta)
            drawText(fin, topLeft = Offset(size.width - margenDer - fin.size.width, size.height - fin.size.height))
        }
    }
}
