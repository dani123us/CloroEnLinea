# Guía de estudio – Ev. Parcial 5 (presentación individual)

La defensa es **individual y sin IA**: el profesor puede pedir cualquier parte a cualquier integrante. Esta guía sigue el orden de la pauta. Practica cada paso **en un PC del laboratorio** antes del día.

---

## 1. Preparar el ambiente (antes de que llegue el profesor)

1. Clonar el repositorio. Abrir `CloroEnLinea` en Android Studio y esperar el Gradle Sync (si pregunta por la JVM, aceptar la que trae Android Studio).
2. Abrir dos terminales y levantar `ms-monitoreo` y luego `ms-alertas` con `mvnw spring-boot:run`.
3. Probar en el navegador: `http://localhost:8081/api/puntos` y `http://localhost:8082/api/alertas`.
4. Encender el emulador, ejecutar la app y entrar como `supervisor@cloro.cl` / `Cloro123`.
5. Dejar abiertos: Swagger de los dos servicios, la consola H2 (`http://localhost:8081/h2-console`) y el Logcat filtrado por `okhttp`.

> Si la app no muestra datos, revisa: ¿están encendidos los servicios? ¿`cloro.msHost` es `10.0.2.2` (emulador) o la IP del PC (celular)?

---

## 2. Estructura del proyecto

**App (MVVM):**
```
ui/            Pantallas Compose (View) + ViewModels (StateFlow con el estado de la pantalla)
data/repository  Repositorios: deciden si leer de Room o del microservicio
data/remote      Retrofit: ApiServices.kt, RetrofitClient.kt, DTOs, ResultadoApi
data/local       Room: entidades, DAOs, base de datos (caché local)
domain/          Reglas puras: ReglasCloro, Validadores, modelos
nativo/          Cámara, GPS, notificaciones
di/AppContainer  Crea los objetos y los entrega a los ViewModels (inyección manual)
```

Flujo de una acción: **Pantalla → ViewModel → Repositorio → Retrofit (microservicio) → Room → Flow → ViewModel → Pantalla.**

**Microservicio (capas):** `controller` (recibe HTTP) → `service` (reglas) → `repository` (JPA) → `model` (@Entity) → base H2.

Qué decir: *“La View solo dibuja el estado y avisa eventos. El ViewModel guarda el estado y no conoce Android. El repositorio es la única fuente de datos: habla con Retrofit y con Room.”*

---

## 3. Microservicios y endpoints

- Mostrar los endpoints en Swagger y probar uno en vivo, por ejemplo `GET /api/puntos/G1-BB-02`.
- Mostrar un error controlado: `POST /api/puntos` con un código repetido devuelve **409** y `{"mensaje": "Ya existe un punto..."}`.
- Explicar la comunicación entre servicios: al guardar una medición crítica, `MedicionService` llama con `RestClient` a `POST /api/alertas/evaluar` de ms-alertas (`AlertasClient.java`).
- Anotaciones clave: `@RestController`, `@RequestMapping`, `@GetMapping`/`@PostMapping`/`@PutMapping`/`@DeleteMapping`, `@PathVariable`, `@RequestParam`, `@RequestBody`, `@Valid`, `@Entity`, `@Id`, `JpaRepository`, `@RestControllerAdvice`.
- Códigos HTTP: 200 OK, 201 creado, 204 eliminado sin contenido, 400 validación, 403 sin permiso, 404 no existe, 409 conflicto de negocio, 503 el otro servicio no responde.

---

## 4. Retrofit: API externa vs. microservicio propio

Archivos: `data/remote/ApiServices.kt` y `data/remote/RetrofitClient.kt`.

- **Interfaz**: cada función es un endpoint (`@GET("api/puntos") suspend fun puntos(): List<PuntoDto>`).
- **RetrofitClient**: `Retrofit.Builder().baseUrl(...).addConverterFactory(GsonConverterFactory.create())` convierte JSON ↔ objetos Kotlin. Hay **un cliente por URL base**.
- **ResultadoApi**: `llamarApi { ... }` transforma excepciones en `Exito`, `SinConexion` o `Error(codigo, mensaje)`. Así el ViewModel nunca se cae por un error de red.

| | Microservicio propio | API externa (Open-Meteo) |
|---|---|---|
| Quién la controla | Nosotros (código, BD, reglas) | Un tercero |
| Operaciones | CRUD completo (GET, POST, PUT, DELETE) | Solo lectura (GET) |
| Datos | Puntos, mediciones, alertas, acciones | Clima actual |
| Se guarda en Room | Sí (caché) | No, se consulta cada vez |
| Dónde se ve | Listas, formularios | Tarjeta “Clima en el punto” (separada) |
| URL | `http://10.0.2.2:8081/`, `:8082/` | `https://api.open-meteo.com/` |

---

## 5. Persistencia remota (insertar, modificar, eliminar)

Practica las tres operaciones mostrando **antes y después** en Swagger o en la consola H2:

| Operación | En la app | Endpoint |
|---|---|---|
| Insertar | Puntos → ícono “Administrar puntos” → “+” | `POST /api/puntos` |
| Modificar | Lápiz en un punto → Guardar cambios | `PUT /api/puntos/{codigo}` |
| Eliminar | Basurero → confirmar | `DELETE /api/puntos/{codigo}` |
| Insertar / editar / eliminar acción | Alertas → una alerta → Acciones correctivas | `POST /api/alertas/{id}/acciones`, `PUT` y `DELETE /api/acciones/{id}` |
| Insertar medición | Detalle de punto → Registrar medición | `POST /api/mediciones` |

En H2: `SELECT * FROM PUNTOS_MEDICION;` antes y después de crear un punto.

Ruta en el código (crear punto): `FormularioPuntoScreen` → `FormularioPuntoViewModel.guardar()` (valida) → `MedicionRepository.crearPunto()` → `api.crearPunto(dto)` → si responde bien, `granjaDao.upsertPuntos(...)` en Room → la lista se actualiza sola porque observa un `Flow`.

---

## 6. Pruebas unitarias en vivo

Ejecutar: clic derecho en `app/src/test` → *Run Tests*, o `./gradlew testDebugUnitTest`. Cobertura: `./gradlew koverHtmlReportDebug` y abrir `app/build/reports/kover/htmlDebug/index.html`.

**¿Qué es un mock?** Un objeto falso que reemplaza a una dependencia real (la API, un DAO) para probar **solo** la clase que nos interesa, sin red ni base de datos.

```kotlin
private val api = mockk<MonitoreoApiService>()                       // 1. crear el mock
coEvery { api.puntos() } returns listOf(puntoG1)                      // 2. definir qué responde
val resultado = repo.sincronizar(listOf("G1"))                        // 3. ejecutar
coVerify { granjaDao.upsertPuntos(any()) }                            // 4. verificar que se llamó
```

- `every` / `coEvery`: qué devuelve el mock (`co` = funciones `suspend`).
- `verify` / `coVerify`: comprobar que se llamó (o `exactly = 0` para que no).
- `relaxed = true`: el mock responde valores por defecto sin configurarlo todo.
- `runTest`: ejecuta corrutinas en la prueba. `MainDispatcherRule`: reemplaza el hilo principal de Android por uno de pruebas.
- `MockWebServer` (en `ClimaRepositoryTest`): un servidor HTTP falso para probar el JSON real de Open-Meteo.

Prueba fácil de explicar: `ValidadoresTest` o `ReglasCloroTest` (sin mocks). Prueba con mocks: `AdminResumenPerfilViewModelTest.crearPuntoValidaTodosLosCampos`.

---

## 7. Firma del APK

1. *Build → Generate Signed App Bundle / APK* → **APK**.
2. *Key store path*: `keystore/cloroenlinea.jks` (o *Create new…* para hacer uno nuevo: ruta, contraseña, alias, validez, nombre y organización).
3. Contraseña del store, alias `cloroenlinea`, contraseña de la llave.
4. Variante **release** → *Create*. El APK queda en `app/release/` (o `app/build/outputs/apk/release/` si se usa Gradle).

Configuración automática: `keystore.properties` + bloque `signingConfigs { create("release") ... }` en `app/build.gradle.kts`, y `signingConfig = signingConfigs.getByName("release")`.

Por qué se firma: identifica al autor, Android no instala APKs sin firma y las actualizaciones deben venir firmadas con **la misma llave** (si se pierde el `.jks`, no se puede actualizar la app).

---

## 8. GitHub y Trello

- Mostrar el historial de commits con mensajes claros y que **ambos** integrantes hicieron commits.
- Mostrar el README (endpoints, pasos, captura del APK firmado).
- Trello: columnas Por hacer / En progreso / Hecho, tarjetas con responsable.
- Recordatorio de la pauta: **no hacer cambios en el repositorio después de la fecha de entrega** (es nota 1.0 automática).

---

## 9. Modificaciones en vivo (practicar sin ayuda)

### a) Agregar un endpoint nuevo y consumirlo con Retrofit
Ejemplo: cantidad de mediciones de un punto.

**ms-monitoreo**
```java
// repository/MedicionRepository.java
long countByPuntoCodigo(String puntoCodigo);

// controller/PuntoController.java
@GetMapping("/puntos/{codigo}/cantidad-mediciones")
public long cantidadMediciones(@PathVariable String codigo) {
    return medicionRepository.countByPuntoCodigo(codigo); // inyectar MedicionRepository en el constructor
}
```
Reiniciar el servicio y probar en el navegador.

**App**
```kotlin
// ApiServices.kt, dentro de MonitoreoApiService
@GET("api/puntos/{codigo}/cantidad-mediciones")
suspend fun cantidadMediciones(@Path("codigo") codigo: String): Long

// MedicionRepository.kt
suspend fun cantidadMediciones(codigo: String) = llamarApi { api.cantidadMediciones(codigo) }
```
Luego, en el ViewModel, llamarlo dentro de `viewModelScope.launch { }` y guardar el número en el estado para mostrarlo con un `Text`.

### b) Agregar un campo validado a un formulario
Agregar el campo al `UiState`, una función `onCampo(...)` en el ViewModel, la validación en `guardar()` (usar `Validadores`) y un `OutlinedTextField` con `isError` y `supportingText` en la pantalla.

### c) Cambiar una regla de negocio
Ej.: que el rango normal sea 3,0–4,5 ppm. Cambiar `ReglasCloro` **en los dos lados** (app y microservicio) y actualizar `ReglasCloroTest` para que las pruebas sigan pasando.

### d) Agregar una prueba unitaria
Copiar una prueba existente, cambiar lo que responde el mock (`coEvery`) y lo que se espera (`assertEquals`). Ejecutarla en verde.

---

## Preguntas rápidas para practicar

1. ¿Qué diferencia hay entre `@GET` en Retrofit y `@GetMapping` en Spring?
2. ¿Por qué la app usa `10.0.2.2` y no `localhost`?
3. ¿Qué pasa si apago ms-alertas y registro una medición crítica?
4. ¿Por qué se guarda una copia en Room si los datos están en el microservicio?
5. ¿Qué devuelve el servidor si intento cerrar una alerta siendo operario?
6. ¿Qué es un DTO y por qué no se usa directamente la entidad de Room?
7. ¿Qué hace `suspend` y por qué las llamadas de Retrofit lo usan?
8. ¿Qué significa 80 % de cobertura y cómo se mide?
9. ¿Qué pasa si pierdo el archivo `.jks`?
10. ¿Por qué `DELETE` responde 204 y no 200?
