# Cloro en Línea

App Android para monitorear el **cloro libre residual** del agua de bebida en granjas avícolas (Caso 2 – DSY1105 Desarrollo de Aplicaciones Móviles, Duoc UC).

La app se conecta a **tres microservicios Spring Boot propios** (monitoreo, alertas y usuarios) y a una **API externa** (Open-Meteo, clima actual del punto).

## Integrantes

| Nombre |
|---|---|
| Daniel Muñoz |
| Matias Lopez |
| Ariel Velasquez |

- Repositorio GitHub:(https://github.com/dani123us/CloroEnLinea.git)
- Tablero Trello:(https://trello.com/invite/b/6b2212fb3cd1fc4c605b447c/ATTI97e4b8f4c83d46862628338aa392712572F37937/cloro-en-linea)


## Estructura del repositorio

```
├── CloroEnLinea/              App Android (Kotlin + Jetpack Compose, MVVM)
│   ├── keystore/cloroenlinea.jks   Llave de firma del APK
│   ├── keystore.properties          Configuración de la firma
│   ├── apk/                          APK release firmado, listo para instalar
│   └── docs/                         Capturas y evidencia de la firma
├── cloro-microservicios/
│   ├── ms-monitoreo/          Puntos de medición y mediciones (puerto 8081)
│   ├── ms-alertas/            Alertas y acciones correctivas (puerto 8082)
│   └── ms-usuarios/           Registro, login, recuperación de contraseña y roles (puerto 8083)
└── GUIA_DEFENSA_EP5.md        Guía de estudio para la presentación individual
```

## Funcionalidades

**App (Android)**
- **Inicio de sesión** contra `ms-usuarios`, con respaldo sin conexión (copia local en Room) y sesión guardada (DataStore).
- **Registro de usuarios**: formulario validado (nombre, correo, granja, contraseña con letras y números, confirmación, pregunta y respuesta de seguridad). Toda cuenta nueva parte como Operario.
- **Recuperación de contraseña** en 3 pasos: correo → pregunta de seguridad → nueva contraseña. La respuesta se guarda como hash.
- **4 roles con privilegios diferentes**, modelados con herencia y polimorfismo (`domain/model/PerfilRol.kt`):

| Privilegio | Operario | Supervisor | Jefatura | Administrador |
|---|:---:|:---:|:---:|:---:|
| Registrar mediciones y acciones correctivas | ✅ | ✅ | | |
| Cerrar alertas | | ✅ | | |
| Ver resumen de granjas | | ✅ | ✅ | |
| Administrar puntos de medición | | ✅ | ✅ | |
| Gestionar usuarios (cambiar rol, activar/desactivar) | | | | ✅ |

- Lista de puntos de medición con estado de cloro (Normal / Advertencia / Crítico), filtro por granja, *pull to refresh* y sincronización automática cada 5 minutos.
- Detalle de punto con gráfico de historial (24 h, 7 y 30 días), estadísticas y **clima actual desde Open-Meteo** (API externa, en una tarjeta separada de los datos propios).
- Registro de mediciones manuales con validación; si no hay conexión queda **pendiente** y se envía después.
- **CRUD de puntos de medición** (Supervisor y Jefatura): crear, listar, editar y eliminar contra `ms-monitoreo`.
- Alertas generadas por `ms-alertas`, con **CRUD de acciones correctivas** (crear, editar, eliminar con confirmación) y cierre de alertas por el supervisor (reglas validadas en el servidor).
- Resumen para Jefatura con indicadores por granja.
- Recursos nativos: cámara (foto de evidencia), GPS (ubicación del registro) y notificaciones de alertas críticas.
- Room funciona como caché local: la app sigue mostrando los últimos datos si los microservicios no están disponibles.

**Microservicios (Spring Boot 3, Java 17)**
- Base de datos H2 en archivo (persiste al reiniciar) y perfil opcional para MySQL.
- Validaciones con Bean Validation y errores JSON uniformes (`{"mensaje": "..."}`) con códigos 400 / 403 / 404 / 409 / 503.
- Comunicación entre microservicios: al registrar una medición fuera de rango, `ms-monitoreo` avisa a `ms-alertas`, que crea la alerta (o la escala a crítica). Para cerrar una alerta, `ms-alertas` consulta a `ms-monitoreo` la última medición.
- `ms-usuarios` guarda las contraseñas y respuestas de seguridad como hash SHA-256 (nunca en texto plano) y verifica en el servidor que solo un administrador gestione cuentas (403 en otro caso).
- Documentación Swagger en `/swagger-ui.html` de cada servicio.

## Endpoints

### Microservicio `ms-monitoreo` (http://localhost:8081)

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/granjas` | Lista de granjas |
| GET | `/api/puntos` | Lista de puntos de medición |
| GET | `/api/puntos/{codigo}` | Un punto |
| POST | `/api/puntos` | Crea un punto (409 si el código ya existe) |
| PUT | `/api/puntos/{codigo}` | Actualiza un punto |
| DELETE | `/api/puntos/{codigo}` | Elimina un punto y sus mediciones |
| GET | `/api/puntos/{codigo}/ultima-medicion` | Última medición del punto |
| GET | `/api/mediciones?granjas=G1,G2&desde={epochMs}` | Mediciones desde una fecha |
| POST | `/api/mediciones` | Registra una medición (calcula el estado y avisa a ms-alertas) |
| POST | `/api/mediciones/lecturas?granjas=G1,G2` | Simula una lectura nueva de los sensores |

### Microservicio `ms-alertas` (http://localhost:8082)

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/alertas?granjas=G1,G2` | Alertas de las granjas |
| GET | `/api/alertas/{id}` | Una alerta |
| POST | `/api/alertas/evaluar` | Evalúa una medición (lo llama ms-monitoreo) |
| PUT | `/api/alertas/{id}/cerrar` | Cierra la alerta (solo SUPERVISOR) |
| GET | `/api/alertas/{id}/acciones` | Acciones correctivas de la alerta |
| POST | `/api/alertas/{id}/acciones` | Registra una acción |
| PUT | `/api/acciones/{id}` | Edita una acción |
| DELETE | `/api/acciones/{id}` | Elimina una acción |

### Microservicio `ms-usuarios` (http://localhost:8083)

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/auth/login` | Inicia sesión (401 credenciales incorrectas, 403 cuenta desactivada) |
| POST | `/api/auth/registro` | Crea una cuenta con rol Operario (409 si el correo ya existe) |
| GET | `/api/auth/pregunta?email=` | Pregunta de seguridad del correo (404 si no existe) |
| POST | `/api/auth/recuperar` | Cambia la contraseña si la respuesta es correcta (204 / 400) |
| GET | `/api/usuarios` | Lista de usuarios. Encabezado `X-Usuario-Id` de un administrador (403 si no lo es) |
| PUT | `/api/usuarios/{id}` | Cambia rol y estado activo de un usuario (solo administrador) |

### API externa: Open-Meteo (https://api.open-meteo.com)

| Método | Ruta | Uso en la app |
|---|---|---|
| GET | `/v1/forecast?latitude={lat}&longitude={lon}&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m&timezone=auto` | Clima actual en la ubicación del punto (temperatura, humedad, viento). Con calor ≥ 28 °C la app sugiere medir más seguido. No requiere API key. |

En el código, cada fuente tiene su propia interfaz Retrofit (`data/remote/ApiServices.kt`): `MonitoreoApiService`, `AlertasApiService`, `UsuariosApiService` y `OpenMeteoService`. Las URLs base están en `BuildConfig` (ver `app/build.gradle.kts`).

## Cómo ejecutar el proyecto

### Requisitos
- Android Studio (Ladybug o superior) con JDK 17 o 21.
- Java 17 o superior para los microservicios (sirve el JDK que trae Android Studio).
- No se necesita instalar Maven: cada microservicio trae `mvnw`.

### 1. Levantar los microservicios
Abrir **tres terminales** (monitoreo, alertas y usuarios):

```bash
cd cloro-microservicios/ms-monitoreo
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```
```bash
cd cloro-microservicios/ms-alertas
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```
```bash
cd cloro-microservicios/ms-usuarios
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```

Comprobar en el navegador: http://localhost:8081/api/puntos, http://localhost:8082/api/alertas y http://localhost:8083/api/auth/pregunta?email=admin@cloro.cl.
Swagger: `/swagger-ui.html` en los puertos 8081, 8082 y 8083.

La primera vez se cargan datos de ejemplo (3 granjas, 12 puntos, 30 días de mediciones, 4 alertas y 16 usuarios). Para volver a empezar, detener los servicios y borrar la carpeta `data/` de cada uno.

### 2. Ejecutar la app
1. Abrir la carpeta `CloroEnLinea` en Android Studio y esperar el *Gradle Sync*.
2. Ejecutar en el **emulador**: la app usa `10.0.2.2`, que desde el emulador apunta al PC.
3. En un **celular físico**: el celular y el PC deben estar en la misma red Wi-Fi. Cambiar en `gradle.properties` la línea `cloro.msHost=10.0.2.2` por la IP del PC (ej. `cloro.msHost=192.168.1.20`, se ve con `ipconfig`) y volver a compilar.

Usuarios de prueba (contraseña de todos: `Cloro123`):

| Rol | Correo |
|---|---|
| Operario | operario@cloro.cl |
| Supervisor | supervisor@cloro.cl |
| Jefatura | jefatura@cloro.cl |
| Administrador | admin@cloro.cl |

Pregunta de seguridad de los usuarios de prueba: *¿Cómo se llamaba tu primera mascota?* → respuesta `cloro`.

### 3. Pruebas unitarias y cobertura
```bash
cd CloroEnLinea
./gradlew testDebugUnitTest            # 103 pruebas (JUnit 4 + MockK + coroutines-test + MockWebServer)
./gradlew koverHtmlReportDebug         # informe en app/build/reports/kover/htmlDebug/index.html
./gradlew koverVerifyDebug             # falla si la cobertura baja de 80 %
```
En Android Studio: clic derecho sobre `app/src/test` → *Run 'Tests in cloroenlinea'*.

Cobertura de la lógica (ViewModels, repositorios, dominio y capa remota): **99,9 % de líneas, 98,8 % de instrucciones, 85 % de ramas**.

Microservicios: `./mvnw test` en cada carpeta (JUnit 5 + Mockito).

### 4. Generar el APK firmado
**Opción A – Gradle (usa `keystore.properties`):**
```bash
cd CloroEnLinea
./gradlew assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk
```

**Opción B – Asistente de Android Studio:**
*Build → Generate Signed App Bundle / APK → APK →* elegir `keystore/cloroenlinea.jks`, alias `cloroenlinea`, contraseñas `CloroApp2026` → variante **release** → *Create*.

Datos de la llave:

| Campo | Valor |
|---|---|
| Archivo | `CloroEnLinea/keystore/cloroenlinea.jks` |
| Alias | `cloroenlinea` |
| Algoritmo | RSA 2048, válida hasta 2054 |
| Configuración | `keystore.properties` + bloque `signingConfigs` en `app/build.gradle.kts` |

> En un proyecto real el `.jks` y sus contraseñas **no** se suben al repositorio. Aquí se incluyen porque la evaluación lo pide.

### Evidencia del APK firmado y del .jks

![APK firmado y keystore](CloroEnLinea/docs/apk_firmado_y_jks.png)

_(Agregar también una captura propia del asistente "Generate Signed APK" de Android Studio.)_

## Capturas

| Puntos (datos del microservicio) | Detalle + clima (API externa) | CRUD de puntos |
|---|---|---|
| ![](CloroEnLinea/docs/capturas/01_puntos_desde_microservicio.png) | ![](CloroEnLinea/docs/capturas/02_detalle_con_clima.png) | ![](CloroEnLinea/docs/capturas/03_admin_puntos.png) |

| Formulario de punto | Código repetido (409) | Alertas | Acción editada |
|---|---|---|---|
| ![](CloroEnLinea/docs/capturas/05_form_punto_lleno.png) | ![](CloroEnLinea/docs/capturas/07_punto_repetido_409.png) | ![](CloroEnLinea/docs/capturas/11_alertas_desde_ms_alertas.png) | ![](CloroEnLinea/docs/capturas/15_accion_editada.png) |

| Login con registro y recuperación | Registro con validaciones | Cuenta creada | Respuesta incorrecta |
|---|---|---|---|
| ![](CloroEnLinea/docs/capturas/c01_login_con_enlaces.png) | ![](CloroEnLinea/docs/capturas/c02_registro_errores.png) | ![](CloroEnLinea/docs/capturas/c04_cuenta_creada.png) | ![](CloroEnLinea/docs/capturas/c05_respuesta_incorrecta.png) |

| Contraseña actualizada | Perfil con privilegios del rol | Gestión de usuarios (admin) | Rol cambiado |
|---|---|---|---|
| ![](CloroEnLinea/docs/capturas/c06_contrasena_actualizada.png) | ![](CloroEnLinea/docs/capturas/c08_perfil_operario.png) | ![](CloroEnLinea/docs/capturas/a02_lista_usuarios.png) | ![](CloroEnLinea/docs/capturas/a04_rol_cambiado.png) |

## Tecnologías

Kotlin 2.0 · Jetpack Compose + Material 3 · Navigation Compose · Room · DataStore · Retrofit 2 + OkHttp · Coroutines/Flow · MockK · Kover · Spring Boot 3.3 · Spring Data JPA · H2 / MySQL · springdoc-openapi.
