package cl.duoc.cloroenlinea.domain.model

/**
 * POO: HERENCIA Y POLIMORFISMO aplicados a los 4 roles.
 *
 *  - PerfilRol es una clase ABSTRACTA: define qué puede preguntarse a cualquier rol
 *    (los permisos) y un valor por defecto "sin permiso" para cada uno.
 *  - Cada rol HEREDA de PerfilRol y SOBRESCRIBE (override) solo los permisos que tiene.
 *  - El resto de la app trabaja con el tipo PerfilRol sin saber qué rol es:
 *    `usuario.perfil.puedeCerrarAlertas` responde distinto según el objeto real (POLIMORFISMO).
 *
 * Para agregar un rol nuevo basta con crear otra subclase: no hay que tocar las pantallas.
 */
abstract class PerfilRol(val rol: Rol) {

    /** Texto que se muestra en el perfil para explicar qué hace el rol. */
    abstract val descripcion: String

    open val puedeRegistrarMediciones: Boolean = false
    open val puedeCerrarAlertas: Boolean = false
    open val veResumen: Boolean = false
    open val puedeAdministrarPuntos: Boolean = false
    open val puedeGestionarUsuarios: Boolean = false

    /** Lista legible de privilegios (la arma cada subclase según lo que sobrescribió). */
    fun privilegios(): List<String> = buildList {
        if (puedeRegistrarMediciones) add("Registrar mediciones y acciones correctivas")
        if (puedeCerrarAlertas) add("Cerrar alertas")
        if (veResumen) add("Ver el resumen de las granjas")
        if (puedeAdministrarPuntos) add("Administrar puntos de medición")
        if (puedeGestionarUsuarios) add("Gestionar usuarios y roles")
    }

    companion object {
        /** Devuelve el perfil (subclase) que corresponde a cada rol. */
        fun de(rol: Rol): PerfilRol = when (rol) {
            Rol.OPERARIO -> PerfilOperario
            Rol.SUPERVISOR -> PerfilSupervisor
            Rol.JEFATURA -> PerfilJefatura
            Rol.ADMINISTRADOR -> PerfilAdministrador
        }
    }
}

/** Trabaja en terreno: mide el cloro y registra lo que hizo para corregirlo. */
object PerfilOperario : PerfilRol(Rol.OPERARIO) {
    override val descripcion = "Registra mediciones y acciones correctivas en sus granjas"
    override val puedeRegistrarMediciones = true
}

/** Hace todo lo del operario y además decide cuándo una alerta queda resuelta. */
object PerfilSupervisor : PerfilRol(Rol.SUPERVISOR) {
    override val descripcion = "Supervisa las alertas, las cierra y administra los puntos"
    override val puedeRegistrarMediciones = true
    override val puedeCerrarAlertas = true
    override val veResumen = true
    override val puedeAdministrarPuntos = true
}

/** Ve los indicadores de todas las granjas, pero no registra datos en terreno. */
object PerfilJefatura : PerfilRol(Rol.JEFATURA) {
    override val descripcion = "Revisa los indicadores de todas las granjas"
    override val veResumen = true
    override val puedeAdministrarPuntos = true
}

/** Administra las cuentas: asigna roles y activa o desactiva usuarios. */
object PerfilAdministrador : PerfilRol(Rol.ADMINISTRADOR) {
    override val descripcion = "Gestiona las cuentas de usuario y sus roles"
    override val puedeGestionarUsuarios = true
}
