package cl.duoc.cloroenlinea.domain

import java.security.MessageDigest

/**
 * Las contraseñas NO se guardan en texto plano: se guarda su hash SHA-256 (respuesta 33).
 * Se combina con el correo para que dos usuarios con la misma clave tengan hash distinto.
 * En producción esto lo haría un backend con un algoritmo más lento (bcrypt/argon2).
 */
object Seguridad {
    fun hashPassword(email: String, password: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest("${email.trim().lowercase()}:$password".toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    /** La respuesta de seguridad se compara sin importar mayúsculas ni espacios extra. */
    fun hashRespuesta(email: String, respuesta: String): String =
        hashPassword(email, respuesta.trim().lowercase())
}
