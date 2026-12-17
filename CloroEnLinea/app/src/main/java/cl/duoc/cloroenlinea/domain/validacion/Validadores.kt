package cl.duoc.cloroenlinea.domain.validacion

/**
 * Validaciones de todos los formularios, centralizadas y desacopladas de la UI.
 *
 * Convención: cada función devuelve el MENSAJE DE ERROR, o null si el valor es válido.
 * El ViewModel las llama y guarda el mensaje en el UiState; la pantalla solo lo muestra.
 * Así la lógica se puede probar sin abrir ninguna pantalla (ver ValidadoresTest).
 */
object Validadores {

    private val REGEX_EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val REGEX_CODIGO_PUNTO = Regex("^G\\d+-[A-Z]{2}-\\d{2}$")

    const val CLORO_MINIMO_INSTRUMENTO = 0.0
    const val CLORO_MAXIMO_INSTRUMENTO = 10.0
    const val MAX_OBSERVACION = 200
    const val MIN_DESCRIPCION_ACCION = 10
    const val MAX_DESCRIPCION_ACCION = 300
    const val MIN_COMENTARIO_CIERRE = 5

    // ---------- Login ----------

    fun validarEmail(email: String): String? = when {
        email.isBlank() -> "El correo es obligatorio"
        !REGEX_EMAIL.matches(email.trim()) -> "Formato inválido (ej: nombre@cloro.cl)"
        else -> null
    }

    fun validarPassword(password: String): String? = when {
        password.isBlank() -> "La contraseña es obligatoria"
        password.length < 6 -> "Debe tener al menos 6 caracteres"
        else -> null
    }

    // ---------- Registro de usuario y recuperación de contraseña ----------

    const val MIN_NOMBRE = 3
    const val MAX_NOMBRE = 60
    const val MIN_RESPUESTA = 2
    private val REGEX_NOMBRE = Regex("^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ' ]+$")

    fun validarNombre(nombre: String): String? = when {
        nombre.isBlank() -> "El nombre es obligatorio"
        nombre.trim().length < MIN_NOMBRE -> "Escribe al menos $MIN_NOMBRE letras"
        nombre.trim().length > MAX_NOMBRE -> "Máximo $MAX_NOMBRE caracteres"
        !REGEX_NOMBRE.matches(nombre.trim()) -> "Solo letras y espacios"
        else -> null
    }

    /** Para cuentas nuevas se pide una contraseña más segura que la del login (letras y números). */
    fun validarPasswordNueva(password: String): String? = validarPassword(password) ?: when {
        password.none { it.isDigit() } || password.none { it.isLetter() } -> "Debe combinar letras y números"
        else -> null
    }

    /** Modificación de perfil: mismas reglas que una cuenta nueva y distinta de la actual. */
    fun validarCambioPassword(actual: String, nueva: String): String? =
        validarPasswordNueva(nueva) ?: if (nueva == actual) "Debe ser distinta de la actual" else null

    fun validarConfirmacion(password: String, confirmacion: String): String? = when {
        confirmacion.isBlank() -> "Repite la contraseña"
        confirmacion != password -> "Las contraseñas no coinciden"
        else -> null
    }

    fun validarRespuestaSeguridad(respuesta: String): String? = when {
        respuesta.isBlank() -> "La respuesta es obligatoria"
        respuesta.trim().length < MIN_RESPUESTA -> "Escribe al menos $MIN_RESPUESTA caracteres"
        else -> null
    }

    // ---------- Registro de medición ----------

    fun validarPunto(puntoCodigo: String?): String? =
        if (puntoCodigo.isNullOrBlank()) "Selecciona un punto de medición" else null

    fun validarNivelCloro(texto: String): String? {
        if (texto.isBlank()) return "Ingresa el nivel de cloro libre"
        val valor = parsearDecimal(texto) ?: return "Debe ser un número (ej: 3,50)"
        val decimales = texto.trim().replace(',', '.').substringAfter('.', "")
        return when {
            decimales.length > 2 -> "Máximo 2 decimales"
            valor < CLORO_MINIMO_INSTRUMENTO -> "No puede ser negativo"
            valor > CLORO_MAXIMO_INSTRUMENTO -> "Fuera del rango del instrumento (0 a 10 ppm)"
            else -> null
        }
    }

    fun validarObservacion(texto: String): String? =
        if (texto.length > MAX_OBSERVACION) "Máximo $MAX_OBSERVACION caracteres" else null

    // ---------- Acción correctiva ----------

    fun validarTipoAccion(tipo: String?): String? =
        if (tipo.isNullOrBlank()) "Selecciona el tipo de acción" else null

    fun validarDescripcionAccion(texto: String): String? = when {
        texto.isBlank() -> "Describe la acción realizada"
        texto.trim().length < MIN_DESCRIPCION_ACCION -> "Escribe al menos $MIN_DESCRIPCION_ACCION caracteres"
        texto.length > MAX_DESCRIPCION_ACCION -> "Máximo $MAX_DESCRIPCION_ACCION caracteres"
        else -> null
    }

    // ---------- Cierre de alerta ----------

    fun validarComentarioCierre(texto: String): String? = when {
        texto.isBlank() -> "El comentario de cierre es obligatorio"
        texto.trim().length < MIN_COMENTARIO_CIERRE -> "Escribe al menos $MIN_COMENTARIO_CIERRE caracteres"
        else -> null
    }

    // ---------- Punto de medición (CRUD) ----------

    fun validarCodigoPunto(codigo: String): String? = when {
        codigo.isBlank() -> "El código es obligatorio"
        !REGEX_CODIGO_PUNTO.matches(codigo.trim()) -> "Formato: G1-BB-04 (granja, tipo y número)"
        else -> null
    }

    fun validarObligatorio(texto: String, campo: String): String? =
        if (texto.isBlank()) "$campo es obligatorio" else null

    fun validarSeleccion(valor: Any?, campo: String): String? =
        if (valor == null) "Selecciona $campo" else null

    fun validarLatitud(texto: String): String? = validarCoordenada(texto, 90.0, "latitud")

    fun validarLongitud(texto: String): String? = validarCoordenada(texto, 180.0, "longitud")

    private fun validarCoordenada(texto: String, limite: Double, nombre: String): String? {
        if (texto.isBlank()) return "La $nombre es obligatoria"
        val valor = texto.trim().replace(',', '.').toDoubleOrNull() ?: return "La $nombre debe ser un número"
        return if (valor < -limite || valor > limite) "La $nombre va de -${limite.toInt()} a ${limite.toInt()}" else null
    }

    // ---------- Utilidades ----------

    /** Acepta coma o punto como separador decimal ("3,5" y "3.5" son lo mismo). */
    fun parsearDecimal(texto: String): Double? = texto.trim().replace(',', '.').toDoubleOrNull()

    /** Filtra lo que el usuario escribe en un campo numérico: solo dígitos y un separador. */
    fun filtrarDecimal(texto: String): String {
        var separadorUsado = false
        return buildString {
            texto.forEach { c ->
                when {
                    c.isDigit() -> append(c)
                    (c == ',' || c == '.') && !separadorUsado -> { append(','); separadorUsado = true }
                }
            }
        }.take(6)
    }
}
