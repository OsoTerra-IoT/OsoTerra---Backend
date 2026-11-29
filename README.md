# OsoSense Backend

RESTful API de **OsoSense**, el sistema IoT de Oso Terra que monitorea la salinidad del suelo. Recibe las lecturas que el Edge Service envía desde la parcela, las compara con el umbral del cultivo, genera alertas y expone los datos que consumen la Web App y la Mobile App.

- **Swagger UI (producción):** https://osoterra-backend-production.up.railway.app/swagger-ui.html
- **Curso:** Desarrollo de Soluciones IoT · 1ASI0572 · UPC

## Bounded contexts

El código está organizado por bounded context, cada uno en su paquete bajo `com.osoterra.ososense`:

| Paquete | Bounded context | Tipo | Responsabilidad |
|---|---|---|---|
| `soilmonitoring` | Soil Monitoring | Core | Recibe y guarda las lecturas crudas y compensadas del sensor. |
| `salinityalerting` | Salinity Alerting | Core | Evalúa cada lectura contra el umbral del cultivo y genera la alerta. |
| `farmmanagement` | Farm Management | Supporting | Fincas, parcelas y vinculación de sensores. |
| `analyticsreporting` | Analytics and Reporting | Supporting | Tendencias, historial y reportes. |
| `iam` | Identity and Access Management | Generic | Cuentas, autenticación con JWT o Google y vínculos productor–asesor. |
| `subscriptionbilling` | Subscription and Billing | Generic | Planes, límites de parcelas y pagos con Stripe. |
| `shared` | — | — | Clases base del dominio y soporte REST común. |

Dentro de cada contexto se repiten las capas `domain`, `application`, `infrastructure` e `interfaces`.

## Tecnologías

- Java 17 y Spring Boot 4 (Web MVC, Data JPA, Security, Validation, Mail)
- PostgreSQL con migraciones de Flyway (`src/main/resources/db/migration`)
- JWT (jjwt) y Google Sign-In para la autenticación
- Stripe para las suscripciones
- springdoc-openapi para la documentación en Swagger UI
- JUnit 5, AssertJ, embedded-postgres y Cucumber 8 para las pruebas

## Ejecutar en local

Requisitos: JDK 17 o superior y una base PostgreSQL.

1. Crea la base y el usuario que usa la configuración por defecto:

   ```sql
   CREATE USER ososense WITH PASSWORD 'ososense';
   CREATE DATABASE ososense OWNER ososense;
   ```

2. Copia `.env.example` y ajusta los valores si tu base es distinta.
3. Levanta el API:

   ```bash
   ./mvnw spring-boot:run
   ```

Flyway aplica las migraciones al arrancar. El API queda en `http://localhost:8080` y Swagger UI en `http://localhost:8080/swagger-ui.html`.

## Variables de entorno

Todas tienen un valor por defecto para desarrollo local, salvo las de servicios externos.

| Variable | Uso | Valor por defecto |
|---|---|---|
| `PORT` | Puerto HTTP (Railway lo asigna) | `8080` |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Conexión a PostgreSQL. Si no están, se usan las variables `PG*` que inyecta Railway | base `ososense` en `localhost:5432` |
| `JWT_SECRET` | Clave para firmar los JWT. **Obligatoria fuera de local** | clave de desarrollo |
| `JWT_EXPIRATION_MINUTES` | Vigencia del token | `60` |
| `EDGE_API_KEY` | Clave que el Edge Service envía en la cabecera `X-Edge-Api-Key` | `local-edge-key` |
| `CORS_ALLOWED_ORIGINS` | Orígenes que pueden llamar al API desde el navegador | localhost, GitHub Pages y Vercel |
| `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | Servidor SMTP para los correos de alertas y de recuperación de contraseña | `localhost:1025` |
| `GOOGLE_CLIENT_ID` | Inicio de sesión con Google | vacío |
| `STRIPE_WEBHOOK_SECRET` | Firma de los webhooks de Stripe | vacío |

## Idioma de los mensajes (TS05)

Los mensajes de error que devuelve el API (`{"message": ..., "fieldErrors": {...}}`) salen en el idioma de la cabecera `Accept-Language`:

| `Accept-Language` | Idioma de la respuesta |
|---|---|
| `es`, `es-419`, `es-PE` o cualquier variante de `es` | Español |
| `en`, otro idioma (`fr`, `de`…) o sin cabecera | Inglés (por defecto) |

Los textos están en `src/main/resources/messages.properties` (inglés) y `messages_es.properties` (español), con claves legibles como `error.plot.not-found`. Las excepciones del dominio llevan la clave y sus valores, y `GlobalExceptionHandler` la traduce. Al agregar un mensaje nuevo hay que poner la clave en los dos archivos.

## Invitaciones familiares (US14)

Un agricultor invita por correo a un familiar para que vea sus parcelas. Cuando el familiar acepta con la cuenta registrada con ese correo, obtiene **acceso de solo lectura** a todas las parcelas del agricultor (detalle, lecturas, alertas, dashboard), pero no puede registrar acciones, confirmar alertas, calibrar, generar reportes ni editar nada. La invitación vence a los **7 días** de enviada; después el agricultor debe enviar una nueva.

| Método y ruta | Quién | Cuerpo | Respuesta |
|---|---|---|---|
| `POST /api/v1/family-invitations` | Agricultor | `{"inviteeEmail": "x@y.com"}` | `201` con la invitación. `403` si quien llama es asesor; `409` si es su propio correo o ya hay una invitación pendiente o aceptada para ese correo; `400` si el correo no es válido |
| `GET /api/v1/family-invitations` | Cualquiera | — | `200` con las invitaciones que envió como agricultor y las que recibió en su correo, de la más reciente a la más antigua |
| `POST /api/v1/family-invitations/{id}/acceptance` | Familiar invitado | — | `200` con la invitación en `ACCEPTED`. `403` si el correo de quien llama no es el invitado; `409` si no está `PENDING`; `410` si pasaron más de 7 días; `404` si no existe |
| `DELETE /api/v1/family-invitations/{id}` | Agricultor que la envió | — | `204`; la invitación queda `REVOKED` y, si estaba aceptada, el familiar pierde el acceso. `403` si no es quien la envió; `409` si ya estaba revocada |
| `GET /api/v1/shared-plots` | Familiar | — | `200` con las parcelas que le comparten, con la misma forma que `GET /api/v1/plots/{id}` |

La invitación (`FamilyInvitationResource`) tiene `id`, `farmerId`, `farmerName`, `inviteeEmail`, `status` (`PENDING`, `ACCEPTED`, `REVOKED` o `EXPIRED`), `createdAt` y `expiresAt`.

El acceso se resuelve en `PlotAccessPolicy`, con tres niveles: **lectura** (agricultor, asesor vinculado y familiar), **operación** sobre los datos (agricultor y asesor vinculado) y **escritura** de la estructura de la finca (solo el agricultor). Un familiar que intenta operar recibe `403` con el mensaje de acceso de solo lectura.

## Pruebas

```bash
./mvnw test
```

La suite incluye:

- **Pruebas unitarias del dominio**, por bounded context, en `src/test/java/.../<contexto>/domain`.
- **Pruebas de integración** del flujo principal, del flujo del asesor, del acceso familiar y de los mensajes en español e inglés, que levantan una base PostgreSQL embebida (embedded-postgres).
- **Pruebas de aceptación con Cucumber**: los escenarios en Gherkin están en `src/test/resources/features` y los pasos en el paquete `acceptance`.

## Despliegue

El API está desplegado en **Railway** junto con su base PostgreSQL. Railway asigna `PORT` e inyecta las variables `PG*`, así que basta con definir `JWT_SECRET`, `EDGE_API_KEY` y las credenciales de los servicios externos.

## Flujo de trabajo

Usamos **GitFlow**: cada cambio sale de `develop` en una rama `feature/*`, entra por pull request revisado por otro integrante, y las versiones pasan a `main` mediante ramas `release/*`. Los mensajes de commit siguen **Conventional Commits** (`feat`, `fix`, `docs`, `test`, `refactor`, `chore`).
