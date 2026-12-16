package cl.duoc.cloro.usuarios.model;

/** Los 4 roles del sistema. Cada uno tiene privilegios distintos en la app. */
public enum Rol {
    OPERARIO,       // registra mediciones y acciones correctivas
    SUPERVISOR,     // + cierra alertas y administra puntos
    JEFATURA,       // ve el resumen de todas las granjas, no registra mediciones
    ADMINISTRADOR   // gestiona usuarios: cambia roles y activa/desactiva cuentas
}
