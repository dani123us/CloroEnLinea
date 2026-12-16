# Microservicios – Cloro en Línea

Tres proyectos Spring Boot 3.3 (Java 17, Maven) independientes, cada uno con su propia base de datos.

| Servicio | Puerto | Responsabilidad | Base de datos |
|---|---|---|---|
| `ms-monitoreo` | 8081 | Granjas, puntos de medición y mediciones | H2 `./data/monitoreo` |
| `ms-alertas` | 8082 | Alertas y acciones correctivas | H2 `./data/alertas` |
| `ms-usuarios` | 8083 | Registro, login, recuperación de contraseña y roles | H2 `./data/usuarios` |

## Ejecutar

```bash
cd ms-monitoreo && ./mvnw spring-boot:run     # Windows: mvnw.cmd spring-boot:run
cd ms-alertas   && ./mvnw spring-boot:run
cd ms-usuarios  && ./mvnw spring-boot:run
```

O compilar y ejecutar el `.jar`:
```bash
./mvnw package
java -jar target/ms-monitoreo-1.0.0.jar
```

- Swagger UI: http://localhost:8081/swagger-ui.html · http://localhost:8082/swagger-ui.html · http://localhost:8083/swagger-ui.html
- Consola H2: http://localhost:8081/h2-console (JDBC URL `jdbc:h2:file:./data/monitoreo`, usuario `sa`, sin contraseña). En alertas: puerto 8082 y `./data/alertas`. En usuarios: puerto 8083 y `./data/usuarios`.
- Pruebas: `./mvnw test`

### Usar MySQL en vez de H2 (opcional)
1. Crear las bases `cloro_monitoreo` y `cloro_alertas`.
2. Revisar usuario/contraseña en `src/main/resources/application-mysql.properties`.
3. Ejecutar con el perfil: `./mvnw spring-boot:run -Dspring-boot.run.profiles=mysql`

## Estructura (igual en los dos)

```
controller/   Endpoints REST (@RestController)
service/      Reglas de negocio y clientes HTTP hacia el otro microservicio
repository/   Interfaces Spring Data JPA
model/        Entidades @Entity y enums
config/       Datos iniciales y manejo global de errores (@RestControllerAdvice)
```

## Comunicación entre microservicios

```
App ──POST /api/mediciones──▶ ms-monitoreo ──POST /api/alertas/evaluar──▶ ms-alertas
                                                                          (crea o escala la alerta)

App ──PUT /api/alertas/{id}/cerrar──▶ ms-alertas ──GET /api/puntos/{codigo}/ultima-medicion──▶ ms-monitoreo
                                                  (verifica que el cloro ya esté normal)
```

Se usa `RestClient` de Spring. Si `ms-alertas` está apagado, la medición igual se guarda. Si `ms-monitoreo` está apagado, el cierre responde 503.

## Reglas de negocio

- Estado del cloro: Normal de 3,0 a 5,0 ppm · Advertencia de 2,0 a menos de 3,0 o sobre 5,0 hasta 6,0 · Crítico bajo 2,0 o sobre 6,0.
- Una medición fuera de rango crea una alerta. Si el punto ya tiene una alerta abierta, no se duplica; solo se escala a crítica.
- Para cerrar una alerta: rol SUPERVISOR (si no, 403), comentario de al menos 5 caracteres, al menos una acción correctiva y una última medición normal posterior a la alerta (si no, 409).
- Las acciones correctivas solo se crean, editan o eliminan mientras la alerta está abierta (409).
- Código de punto con formato `G1-BB-02` (granja-tipo-número); un código repetido da 409.

## Endpoints

Ver la tabla completa en el [README principal](../README.md#endpoints) o en Swagger.

Ejemplos con curl:
```bash
curl localhost:8081/api/puntos
curl -X POST localhost:8081/api/mediciones -H "Content-Type: application/json" \
     -d '{"puntoCodigo":"G1-BB-02","valorPpm":1.4,"usuarioId":1,"origen":"MANUAL"}'
curl localhost:8082/api/alertas?granjas=G1
```
