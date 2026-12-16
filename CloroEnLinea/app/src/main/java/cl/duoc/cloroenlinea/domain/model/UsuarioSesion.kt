package cl.duoc.cloroenlinea.domain.model

/**
 * Datos del usuario que inició sesión. Se mantienen en memoria (AuthRepository)
 * y el id se guarda en DataStore para no pedir login cada vez que se abre la app.
 *
 * Los permisos NO se calculan aquí con if/when: se delegan al [perfil], que es un objeto
 * de la jerarquía PerfilRol (herencia). Cada subclase responde distinto (polimorfismo).
 */
data class UsuarioSesion(
    val id: Long,
    val nombre: String,
    val email: String,
    val rol: Rol,
    val granjaIds: List<String>
) {
    val perfil: PerfilRol get() = PerfilRol.de(rol)

    val puedeRegistrarMediciones: Boolean get() = perfil.puedeRegistrarMediciones
    val puedeCerrarAlertas: Boolean get() = perfil.puedeCerrarAlertas
    val veResumen: Boolean get() = perfil.veResumen
    val puedeAdministrarPuntos: Boolean get() = perfil.puedeAdministrarPuntos
    val puedeGestionarUsuarios: Boolean get() = perfil.puedeGestionarUsuarios
}
