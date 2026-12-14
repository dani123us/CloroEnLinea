package cl.duoc.cloroenlinea.domain.model

/**
 * Datos del usuario que inició sesión. Se mantienen en memoria (AuthRepository)
 * y el id se guarda en DataStore para no pedir login cada vez que se abre la app.
 */
data class UsuarioSesion(
    val id: Long,
    val nombre: String,
    val email: String,
    val rol: Rol,
    val granjaIds: List<String>
) {
    val puedeRegistrarMediciones: Boolean get() = rol != Rol.JEFATURA
    val puedeCerrarAlertas: Boolean get() = rol == Rol.SUPERVISOR
    val veResumen: Boolean get() = rol != Rol.OPERARIO
    val puedeAdministrarPuntos: Boolean get() = rol != Rol.OPERARIO
}
