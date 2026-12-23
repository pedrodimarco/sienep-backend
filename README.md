# SIENEP - Backend API (Seguimiento Integral de Estudiantes con Necesidades Educativas Personalizadas)

Este es el repositorio del backend para el sistema **SIENEP** de la Universidad Tecnológica (UTEC). La API está desarrollada en Java con Spring Boot y utiliza PostgreSQL como motor de base de datos administrado a través de Docker.

> [!NOTE]
> Este es un proyecto académico desarrollado con fines educativos y de demostración. No está diseñado para su uso en producción. Todos los usuarios, credenciales y datos incluidos son ficticios.

---

## 📋 Requisitos Previos

Antes de levantar la aplicación y la base de datos, asegúrate de tener instalado en tu sistema:

*   **Java JDK 21** o superior.
*   **Docker** y **Docker Compose**.
*   Un gestor de base de datos compatible con PostgreSQL (como pgAdmin, DBeaver, o la pestaña Database de IntelliJ IDEA).
*   **Maven** (opcional, ya que se incluye el wrapper `./mvnw` en el proyecto).

---

## 🛠️ Tecnologías y Dependencias Principales

La aplicación está construida sobre las siguientes tecnologías:

*   **Java 21** (Versión LTS del lenguaje).
*   **Spring Boot 4.0.6**:
    *   `spring-boot-starter-web`: Para el desarrollo de la API RESTful.
    *   `spring-boot-starter-data-jpa`: Para la persistencia de datos mediante Hibernate/JPA.
    *   `spring-boot-starter-security`: Seguridad (Spring Security + JWT).
    *   `spring-boot-devtools`: Herramientas de desarrollo para recarga rápida en caliente (Hot Swap).
*   **PostgreSQL Driver**: Driver JDBC oficial para la conexión con la base de datos Postgres.
*   **JJWT (`io.jsonwebtoken`)**: Generación, firma y validación de tokens JWT para autenticación.
*   **Project Lombok**: Biblioteca para reducir el código repetitivo (*boilerplate*) mediante anotaciones como `@Data`, `@Getter`, `@Setter`, etc.
*   **MapStruct**: Mapeo automático entre entidades y DTOs.
*   **AspectJ (`aspectjweaver`)**: Soporte para la auditoría con aspectos (`@Auditable`).
*   **iTextPDF**: Generación de reportes en formato PDF (RF30).
*   **Springdoc OpenAPI UI (Swagger)**: Para la generación y visualización interactiva de la documentación de la API en el navegador.

---

## 🗄️ Configuración y Despliegue de la Base de Datos (Docker)

La base de datos se ejecuta de forma aislada dentro de un contenedor Docker mediante Docker Compose.

### Estructura de Scripts SQL
Los scripts de inicialización de la base de datos están organizados directamente en el directorio `./db`:
*   **[db/01_init.sql](db/01_init.sql)**: Crea el esquema `proyecto` y el rol `sienep_user`.
*   **[db/02_tables_creation.sql](db/02_tables_creation.sql)**: Crea las tablas del modelo (16 tablas: usuarios, estudiantes, catálogos, instancias, recordatorios, archivos, involucrados, rol/permiso, etc.).
*   **[db/03_seed_data.sql](db/03_seed_data.sql)**: Carga datos iniciales (estudiantes de prueba).
*   **[db/04_auditoria.sql](db/04_auditoria.sql)**: Tabla de auditoría/bitácora.
*   **[db/05_roles_seed.sql](db/05_roles_seed.sql)**: Roles preexistentes (ADMIN, FUNCIONARIO, ESTUDIANTE e INVITADO).
*   **[db/06_permisos_seed.sql](db/06_permisos_seed.sql)**: Permisos y mapeo Rol ↔ Permiso (idempotente).
*   **[db/07_recordatorios.sql](db/07_recordatorios.sql)**: Recurrencia (`frecuencia`, `fecha_fin`) y tipo en los recordatorios.
*   **[db/08_tipos_recordatorio.sql](db/08_tipos_recordatorio.sql)**: Tipos de recordatorio configurables (catálogo editable, RF38-RF40).
*   **[db/10_rol_en_usuarios.sql](db/10_rol_en_usuarios.sql)**: El rol pasa a vivir en `usuarios` (en lugar de `estudiantes`).
*   **[db/11_version_credenciales.sql](db/11_version_credenciales.sql)**: Versión persistente de credenciales para invalidar sesiones al cambiar contraseña (AUTH-02).
*   **[db/12_roles_base_y_acceso.sql](db/12_roles_base_y_acceso.sql)**: Rol obligatorio y protección de roles del sistema (AUTH-05).
*   **[db/13_tokens_revocados.sql](db/13_tokens_revocados.sql)**: Tabla e índice de revocaciones persistentes del logout (AUTH-04).
*   **[db/14_normalizar_cedulas.sql](db/14_normalizar_cedulas.sql)**: Normalización idempotente de cédulas al formato canónico de solo dígitos (EST-04).
*   **[db/97_demo_reset.sql](db/97_demo_reset.sql)** y **[db/99_demo_seed.sql](db/99_demo_seed.sql)**: Reset total y datos de demostración (actores con contraseña conocida `Cambiar123`).

Docker ejecutará estos scripts de forma alfabética al inicializar el contenedor gracias al montaje configurado en tu `docker-compose.yml`:
```yaml
    volumes:
      - postgres_data:/var/lib/postgresql/data
      - ./db:/docker-entrypoint-initdb.d:ro
```

### 🚀 Levantar la Base de Datos
Abre tu terminal en la raíz del proyecto y ejecuta el siguiente comando:
```bash
docker compose up -d
```
*(El parámetro `-d` levanta el contenedor en segundo plano).*

### 🧹 Reiniciar la Base de Datos (Desde Cero)
Si realizas modificaciones en los scripts de inicialización SQL dentro de `./db` y necesitas que Docker los vuelva a ejecutar desde cero limpiando los datos existentes:
```bash
docker compose down -v
docker compose up -d
```
*(El flag `-v` destruye el volumen de datos de Postgres y fuerza la reinicialización completa al volver a subir).*

### Datos de Conexión (Docker Host)
*   **Host**: `localhost`
*   **Puerto**: `5432` *(Mapeado a través de `docker-compose.yml`)*
*   **Base de Datos**: `sienep`
*   **Esquema**: `proyecto`

---

## ⚙️ Configuración de la Aplicación (`application.yml`)

La sección `spring.datasource` de `src/main/resources/application.yml` ya está sincronizada con las configuraciones expuestas por Docker:

```yaml
server:
  port: 8080
spring:
  datasource:
    driver-class-name: org.postgresql.Driver
    # Conectándose al puerto expuesto (5432) y apuntando al esquema 'proyecto'
    url: jdbc:postgresql://localhost:5432/sienep?currentSchema=proyecto
    username: sienep_user
    password: admin
  jpa:
    hibernate:
      # Exigencia académica del proyecto UTEC
      ddl-auto: validate
```

### Variables de Entorno Opcionales
*   `JWT_SECRET`: Clave de firma de los tokens JWT (por defecto `dev-secret-key-...`).
*   `JWT_EXPIRATION_MINUTES`: Tiempo de expiración del token (por defecto `120`).
*   `google.calendar.enabled`: Habilita la integración con Google Calendar (por defecto `false`).
*   `app.notificaciones.enabled`: Habilita el envío real de notificaciones (por defecto `false`).

---

## 🏃 Cómo Ejecutar la Aplicación Backend

Una vez que la base de datos en Docker esté en ejecución, puedes levantar la aplicación Java:

1.  **Compilar y empaquetar el proyecto (con Maven Wrapper):**
    ```bash
    ./mvnw clean install
    ```
2.  **Iniciar la aplicación de Spring Boot:**
    ```bash
    ./mvnw spring-boot:run
    ```

La aplicación comenzará a ejecutarse en el puerto **`8080`**.

---

## 📖 Acceso a la Documentación (Swagger UI)

Una vez que la aplicación backend esté corriendo, puedes acceder a la consola interactiva de **Swagger UI** desde tu navegador para probar todos los endpoints REST desarrollados:

🔗 **[http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)**

Los controllers y DTOs están documentados con anotaciones `@Tag`, `@Operation` y `@ApiResponse`.

### Probar autenticación desde Swagger (AUTH-07)

El esquema de seguridad se llama **`BearerAuth`** en toda la documentación. El login es público; los candados de `me`, cambio de contraseña y logout permiten enviar el token con **Authorize**. Los ejemplos usan datos ficticios y el token de ejemplo no es válido.

1. Abrir **Autenticación → POST /api/auth/v1/login → Try it out**. Reemplazar email y contraseña de ejemplo por los de una cuenta de pruebas activa y ejecutar. La respuesta **200** contiene `token` y `nombre`.
2. Copiar únicamente el valor de `token`, abrir **Authorize**, pegarlo en `BearerAuth` y confirmar. Swagger agrega `Authorization: Bearer …`; no escribir el prefijo ni agregar otro parámetro Authorization.
3. Ejecutar **GET /api/auth/v1/me**: debe responder **200** con la cuenta propia y un único rol. Está disponible también para INVITADO; este rol obtiene **403** al consultar datos de estudiantes.
4. Para cambiar la contraseña de esa cuenta de pruebas, ejecutar **PUT /api/auth/v1/password** con `currentPassword` y `newPassword`. La nueva debe tener entre 8 y 20 caracteres y ser distinta de la actual. Un **204** no tiene cuerpo e invalida todas las sesiones anteriores de esa cuenta. Repetir el login con la nueva contraseña y reemplazar el token en Authorize; el anterior responde **401** en rutas protegidas.
5. Ejecutar **POST /api/auth/v1/logout**: responde **200** con el texto `Sesión cerrada correctamente.`. Solo revoca el token enviado y conserva la revocación en PostgreSQL hasta su vencimiento. Repetir `me` con ese token debe devolver **401**. El logout repetido, o con un token firmado ya vencido, también responde **200**. Quitar la autorización con **Authorize → Remove authorization** al finalizar; este botón limpia Swagger, no llama al endpoint de logout.

Los errores de autenticación son JSON: **400** para datos inválidos, **401** para credenciales o sesión inválidas y **403** para falta de permiso. Login, cambio de contraseña y logout documentan también **500**: un fallo de auditoría impide entregar el token o confirmar el cambio/cierre, respectivamente. Los ejemplos de respuesta muestran `status`, `message` y `path` acordes a cada operación.

---

## 🔐 Autenticación

La API usa **JWT Bearer tokens** y contraseñas cifradas con **BCrypt**. Excepto los endpoints públicos, todas las rutas exigen el header `Authorization: Bearer <token>`.

*   **`POST /api/auth/v1/login`**: Inicia sesión con `email` + `password` y devuelve el token JWT.
*   **`POST /api/auth/v1/logout`**: Revoca el token enviado en el header en PostgreSQL, aunque no haya expirado. Responde **200** al completar el cierre; se puede repetir con el mismo token.
*   **`GET /api/auth/v1/me`**: Consulta exclusivamente la cuenta autenticada. Devuelve `id`, `nombre`, `apellido`, `email` y `rol` (un único nombre); no recibe un ID de usuario ni devuelve credenciales.
*   **`PUT /api/auth/v1/password`** (AUTH-01 / RF03): Cambia la contraseña propia. Requiere un JWT válido para cualquier tipo de cuenta activa; la identidad se toma del token.

El cambio de contraseña recibe únicamente estos campos:

```json
{
  "currentPassword": "Cambiar123",
  "newPassword": "NuevaClave456"
}
```

La nueva contraseña debe tener entre 8 y 20 caracteres y ser distinta de la actual. Se verifica la contraseña actual, se guarda el nuevo hash BCrypt y se registra la modificación del usuario sin incluir credenciales en el detalle de auditoría, incluso ante errores. Respuestas: **204** sin cuerpo al completar el cambio, **400** para datos inválidos o contraseña actual incorrecta y **401** sin autenticación válida. Después del cambio, el login acepta la nueva contraseña y rechaza la anterior.

**AUTH-02:** cada JWT incluye `userId` y `credentialVersion`. En cada petición se comparan con la cuenta activa cargada de PostgreSQL. El cambio de contraseña incrementa `usuarios.version_credenciales` en la misma transacción que guarda el hash; todos los tokens anteriores, incluido el usado para cambiarla, pasan a responder **401** en rutas protegidas. Es necesario iniciar sesión nuevamente. Las sesiones de otras cuentas siguen vigentes.

La edición de datos del estudiante (`PUT /api/estudiante/v1/{id}`) no modifica la contraseña ni incrementa `version_credenciales` (EST-03); el cambio de credenciales se realiza únicamente mediante `PUT /api/auth/v1/password`. Las modificaciones de cuentas se serializan con un bloqueo de la fila de usuario para evitar actualizaciones concurrentes que restauren una versión o contraseña anterior. La versión se conserva al reiniciar el backend. El logout individual usa las revocaciones persistentes de AUTH-04.

### Migración de credenciales para bases existentes

Antes de iniciar esta versión con un volumen PostgreSQL existente, ejecutar desde la raíz del backend:

```bash
docker exec -i postgres_sienep psql -U sienep_user -d sienep -v ON_ERROR_STOP=1 < db/11_version_credenciales.sql
```

La migración es re-ejecutable: agrega una columna `BIGINT NOT NULL DEFAULT 0`, conserva las contraseñas y las versiones existentes y mantiene `ddl-auto=validate`. Las bases nuevas la reciben en la inicialización de Docker. Los JWT emitidos antes de AUTH-02, sin los nuevos claims, se rechazan y requieren un nuevo login.

### Logout persistente (AUTH-04)

`proyecto.tokens_revocados` guarda exclusivamente el **hash SHA-256 del `jti` y su vencimiento**, sin almacenar el JWT ni el identificador en claro. Cada petición autenticada consulta esta tabla; una revocación se comparte entre instancias conectadas a la misma base y sigue vigente después de reiniciar el backend. El logout afecta únicamente al token enviado: otras sesiones del usuario y de otras cuentas siguen vigentes.

La inserción es atómica e idempotente, también ante peticiones simultáneas. Un reintento nunca acorta el vencimiento ya registrado. Revocación y auditoría exitosa se confirman en la misma transacción: si falla cualquiera de ellas, responde **500** y no confirma el logout. Si falla la consulta de revocaciones, el filtro no autentica la petición; una ruta protegida responde **401**.

Las revocaciones vencidas dejan de bloquear inmediatamente y una tarea las elimina cada 15 minutos, configurable con `app.scheduler.limpieza-tokens-ms`. Esto no habilita el JWT vencido: la validación de su expiración se mantiene. Cerrar una sesión con un token firmado ya vencido responde **200** sin agregarlo a la tabla.

En una base existente, después de las migraciones 11 y 12 y antes de iniciar esta versión, ejecutar:

```bash
docker exec -i postgres_sienep psql -U sienep_user -d sienep -v ON_ERROR_STOP=1 < db/13_tokens_revocados.sql
```

La migración agrega tabla e índice y puede repetirse sin perder revocaciones. Las bases nuevas la reciben al inicializar Docker. Las revocaciones que solo existían en memoria antes de AUTH-04 no pueden recuperarse al actualizar; la persistencia se aplica a los logout realizados con esta versión.

### Roles obligatorios y protegidos (AUTH-05)

Cada usuario tiene **un único rol explícito** en `usuarios.id_rol`, con FK y `NOT NULL`. Para acceder, tanto el usuario como su rol deben estar activos. Un rol ausente o inactivo no se convierte en ESTUDIANTE: el login lo rechaza y registra un intento anónimo. Las peticiones con JWT cargan el rol actual de PostgreSQL y rechazan con **401** si ya no está habilitado; los claims antiguos no conservan privilegios retirados.

**ADMIN, FUNCIONARIO, ESTUDIANTE e INVITADO** son roles del sistema: no se pueden renombrar, desactivar ni eliminar. Los nombres se reservan sin distinguir espacios exteriores ni mayúsculas. La API valida estas reglas y PostgreSQL protege la identidad/estado de esos roles incluso frente a UPDATE/DELETE directos. Los roles personalizados mantienen su nombre al autenticar; no heredan autoridades de ESTUDIANTE. Sus permisos funcionales siguen pendientes de ADM-01, por lo que por ahora solo acceden a su propia cuenta y contraseña.

`TransactionConfig` establece explícitamente que la transacción de negocio envuelva al aspecto de auditoría. En los servicios transaccionales, el cambio y su auditoría exitosa se confirman juntos: si falla la auditoría, también se revierte el cambio. Los intentos fallidos se registran mediante `registrarFallo` con `REQUIRES_NEW`, para conservar su evidencia aunque la operación principal se revierta. Si también falla ese registro, se conserva la excepción original y se emite un error técnico sin incluir credenciales.

**INVITADO es una cuenta autenticada**, con acceso a `GET /api/auth/v1/me`, cambio de contraseña y logout. No puede consultar estudiantes, instancias, archivos, catálogos, reportes ni auditoría. Esas peticiones responden **403**. La administración del rol de otros usuarios corresponde a ADM-02 y no se incorpora en este cambio. El alta existente de estudiantes asigna ESTUDIANTE explícitamente.

En una base existente, después de la migración 11 y antes de iniciar esta versión, ejecutar:

```bash
docker exec -i postgres_sienep psql -U sienep_user -d sienep -v ON_ERROR_STOP=1 < db/12_roles_base_y_acceso.sql
```

La migración es transaccional y re-ejecutable. Conserva roles asignados, hashes y versiones de credenciales; completa solo cuentas sin rol: ESTUDIANTE si tienen ficha y, en los demás casos, INVITADO. Se detiene ante nombres duplicados al normalizar o roles del sistema inactivos, para revisar esas inconsistencias sin reactivar privilegios implícitamente. En una base nueva, Docker la aplica y los seeds de demo ya insertan los roles explícitos. No usar `97_demo_reset.sql` para migrar datos existentes: es un reset destructivo destinado exclusivamente a demostraciones.

### Usuarios de Demostración (seed `99_demo_seed.sql`)
| Rol | Email | Contraseña |
|-----|-------|------------|
| ADMIN | `admin@example.com` | `Cambiar123` |
| FUNCIONARIO | `funcionario@example.com` | `Cambiar123` |
| ESTUDIANTE | `estudiante@example.com` | `Cambiar123` |

### Control de Acceso (RBAC)
Roles del sistema: **ADMIN**, **FUNCIONARIO**, **ESTUDIANTE** e **INVITADO**. La autorización actual se aplica por rol; los permisos configurados en `rol_permiso` se harán efectivos en ADM-01. Resumen de reglas en `SecurityConfig`:

| Recurso | Acceso |
|---------|--------|
| `POST /api/auth/v1/login`, `POST /api/auth/v1/logout`, Swagger | Público |
| `PUT /api/auth/v1/password` | Usuario autenticado; solo su propia contraseña |
| `GET /api/auth/v1/me` | Usuario autenticado con rol activo; solo su propia cuenta |
| `/api/estudiante/v1/**` (GET) | ADMIN, FUNCIONARIO, ESTUDIANTE |
| `/api/estudiante/v1/**` (POST/PUT/DELETE) | ADMIN, FUNCIONARIO |
| `/api/instancia/v1/**` (GET) | ADMIN, FUNCIONARIO, ESTUDIANTE |
| `/api/instancia/v1/**` (POST/PUT/DELETE) | ADMIN, FUNCIONARIO |
| `/api/archivo/v1/**`, `/api/reporte/v1/**` | ADMIN, FUNCIONARIO |
| Catálogos (`/api/rol`, `/api/carrera`, `/api/grupo`, `/api/categoria`, `/api/recordatorio`, `/api/tipo-recordatorio`, `/api/telefono`) | ADMIN, FUNCIONARIO |
| `/api/auditoria/v1/**` | ADMIN |

Además, `ControlAccesoSensible` **enmascara los datos sensibles** del estudiante (documentos, direcciones, etc.) según el rol del usuario autenticado.

---

## 🧩 Módulos y Endpoints Principales

### Estudiantes (`/api/estudiante/v1`)
| Método | Ruta | Acción |
|--------|------|--------|
| GET | `/api/estudiante/v1` | Listar estudiantes activos |
| GET | `/api/estudiante/v1/buscar?q=` | Búsqueda por nombre/apellido/cédula |
| GET | `/api/estudiante/v1/{id}` | Buscar por id |
| GET | `/api/estudiante/v1/cedula/{cedula}` | Buscar por cédula |
| POST | `/api/estudiante/v1` | Alta (con cifrado BCrypt de la contraseña) |
| PUT | `/api/estudiante/v1/{id}` | Modificación de datos del perfil (sin alterar contraseña ni invalidar sesiones, EST-03) |
| DELETE | `/api/estudiante/v1/{id}` | Baja lógica (`activo=false`) |
| POST | `/api/estudiante/v1/{id}/instancias` | Crear instancia desde la ficha del estudiante |

**Validación y normalización de cédula uruguaya (EST-04):** el alta exige de 6 a 8 dígitos sin puntos ni guión (con validación de dígito verificador y rechazo controlado con `400` y `fieldErrors` en `cedula`). En cambio, las búsquedas (`/buscar` y `/cedula/{cedula}`) normalizan entradas numéricas formateadas (por ejemplo `5.000.003-3` → `50000033`) para coincidir con el formato canónico de solo dígitos almacenado en la base. Para bases existentes, ejecutar la migración idempotente `db/14_normalizar_cedulas.sql` (`ON_ERROR_STOP=1`).

### Archivos Adjuntos (`/api/archivo/v1`) — RF09
CRUD de archivos adjuntos a la ficha del estudiante (informes médicos y otros documentos).

### Instancias (`/api/instancia/v1`)
| Método | Ruta | Acción |
|--------|------|--------|
| GET | `/api/instancia/v1` | Listar instancias |
| GET | `/api/instancia/v1/{id}` | Buscar por id |
| GET | `/api/instancia/v1/estudiante/{id}` | Instancias de un estudiante |
| GET | `/api/instancia/v1/incidencias` | Incidencias |
| POST | `/api/instancia/v1` | Crear instancia |
| POST | `/api/instancia/v1/{id}/clonar` | Clonar instancia |
| PUT | `/api/instancia/v1/{id}` | Modificación |
| DELETE | `/api/instancia/v1/{id}` | Baja lógica |

### Involucrados (`/api/involucrado/v1`)
CRUD de involucrados en incidencias.

### Recordatorios (`/api/recordatorio/v1`)
| Método | Ruta | Acción |
|--------|------|--------|
| GET | `/api/recordatorio/v1` | Listar recordatorios |
| POST | `/api/recordatorio/v1` | Crear recordatorio (con recurrencia y tipo) |
| PUT | `/api/recordatorio/v1/{id}` | Modificación |
| DELETE | `/api/recordatorio/v1/{id}` | Baja lógica |
| POST | `/api/recordatorio/v1/{id}/instancia` | Generar instancia a partir de un recordatorio |

### Tipos de Recordatorio (`/api/tipo-recordatorio/v1`) — RF38-RF40
CRUD del catálogo editable de tipos de recordatorio.

### Catálogos
`/api/carrera/v1`, `/api/categoria/v1`, `/api/grupo/v1`, `/api/telefono/v1`, `/api/rol/v1`, `/api/permiso/v1`: CRUD de catálogos, con **administración de roles** y asignación de permisos (`PUT /api/rol/v1/{id}/permisos`).

### Reportes (`/api/reporte/v1`) — RF30
*   `GET /api/reporte/v1`: Reporte en JSON con métricas consolidadas de instancias, incidencias y recordatorios (filtros opcionales: `desde`, `hasta`, `idCarrera`, `idGrupo`, `idEstudiante`).
*   `GET /api/reporte/v1/pdf`: El mismo reporte descargable en PDF.

### Auditoría (`/api/auditoria/v1`)
`GET /api/auditoria/v1`: Listado de la bitácora con **filtro por período** (`desde`/`hasta`). Los campos sensibles aparecen **enmascarados**. Las operaciones anotadas de ALTA, MODIFICACIÓN, BAJA y LOGOUT se auditan vía AOP (`@Auditable`).

**AUTH-03:** el LOGIN se registra explícitamente después de verificar las credenciales. Cada éxito guarda el email y el ID de la cuenta autenticada, fecha/hora, acción, resultado e IP resuelta por el servidor; una sesión Bearer previa no determina esa identidad. Los rechazos por credenciales o cuenta inactiva generan un LOGIN fallido con actor `ANÓNIMO`, sin ID de usuario, y detalle JSON limitado al `emailIntentado` (no verificado) y el motivo genérico `CREDENCIALES_INVALIDAS`. No se guardan contraseñas, hashes ni JWT.

La escritura de LOGIN usa una transacción independiente. Si falla, la petición responde **500** sin entregar el token. Una petición con datos inválidos se rechaza en la validación HTTP y no genera un intento de autenticación en la bitácora. Desde AUTH-06, los rechazos de credenciales responden **401** con un mensaje genérico. AUTH-03 no requiere migración de base de datos.

---

## ⚠️ Manejo de Errores

`GlobalExceptionHandler` centraliza las respuestas de error (`ErrorResponse`) devolviendo códigos HTTP consistentes: **400** (validación), **401** (credenciales/token inválido), **403** (sin permisos), **404** (no encontrado) y **409** (conflictos como duplicados).

**AUTH-06:** los rechazos de Spring Security usan el mismo JSON que los errores de los controllers: `timestamp`, `status`, `error`, `message` y `path`; las validaciones por campo agregan `fieldErrors`. Los 401 incluyen `WWW-Authenticate: Bearer`.

| Caso | Respuesta |
|------|-----------|
| Login con campos inválidos o JSON mal formado | **400** |
| Login con cuenta inexistente/inactiva, contraseña incorrecta o rol no habilitado | **401**, siempre `Credenciales inválidas.` |
| Recurso protegido sin token válido, incluido un token vencido, revocado o de credenciales anteriores | **401**, `Autenticación ausente o inválida.` |
| Sesión válida sin permiso sobre el recurso | **403**, `No tiene permisos para acceder a este recurso` |
| Logout sin token, con token inválido o sin identificador/vencimiento | **401**, `Credenciales inválidas.` |
| Logout con token firmado ya vencido o ya revocado | **200**, cierre idempotente |
| Cambio de contraseña con sesión válida y contraseña actual incorrecta o nueva inválida | **400** |

El frontend debe interpretar el estado HTTP y el JSON, sin depender de respuestas HTML o cuerpos vacíos en 401/403. El rechazo de login no informa si la cuenta existe, está activa o tiene un rol habilitado. No cambia la auditoría genérica de esos intentos. AUTH-06 no requiere migración de base de datos.

---

## ✅ Pruebas

El proyecto incluye pruebas unitarias e integración (Mockito + Spring Boot Test) para controllers, services, seguridad (JWT, blacklist, acceso a datos sensibles) y exportación de reportes PDF. Ejecútalas con:

```bash
./mvnw test
```

Para incluir todas las integraciones en una base PostgreSQL exclusiva de pruebas, preparada con `db`, configurar tanto las pruebas opt-in como el datasource de Spring:

```bash
SIENEP_INTEGRATION_JDBC_URL='jdbc:postgresql://localhost:5432/base_de_pruebas?currentSchema=proyecto' \
  ./mvnw '-Dspring.datasource.url=jdbc:postgresql://localhost:5432/base_de_pruebas?currentSchema=proyecto' \
  -Dspring.datasource.username=sienep_user -Dspring.datasource.password=admin \
  -Dspring.devtools.restart.enabled=false test
```

Adaptar usuario y contraseña a esa base; si difieren de los valores de demostración, indicar también `SIENEP_INTEGRATION_DB_USER` y `SIENEP_INTEGRATION_DB_PASSWORD`. No ejecutar estas integraciones sobre una base con datos reales.

Para verificar AUTH-01 sin ejecutar las integraciones que requieren PostgreSQL:

```bash
./mvnw -Dtest=ChangePasswordSecurityTest,AuthServiceTest,AuthControllerTest,AuditAspectTest test
```

`ChangePasswordSecurityTest` usa HTTP simulado con la cadena real de Spring Security, JWT, BCrypt, el servicio y el aspecto de auditoría; simula persistencia, consulta de revocaciones y escritura de auditoría. Cubre los tres roles preexistentes, cambio de contraseña y login posterior, validación, cuenta inactiva, tokens ausentes/inválidos/vencidos/revocados y ausencia de credenciales en respuestas y auditoría.

`JwtServiceTest` y `ChangePasswordSecurityTest` verifican la invalidación de varias sesiones, tokens sin versión, identidad estable de cuenta y aceptación de tokens nuevos. Para probar AUTH-02 contra PostgreSQL real, indicar explícitamente una base de pruebas preparada con los scripts de `db`:

```bash
SIENEP_INTEGRATION_JDBC_URL='jdbc:postgresql://localhost:5432/base_de_pruebas?currentSchema=proyecto' \
  ./mvnw -Dtest=CredentialVersionIntegrationTest test
```

Opcionalmente configurar `SIENEP_INTEGRATION_DB_USER` y `SIENEP_INTEGRATION_DB_PASSWORD` (por defecto, los valores de Docker del proyecto). Sin `SIENEP_INTEGRATION_JDBC_URL`, esta prueba se omite. Crea cuentas ficticias propias y las elimina al finalizar; arranca el backend en un puerto local libre, prueba sesiones simultáneas y cambios concurrentes, lo reinicia y verifica la persistencia. También comprueba que la edición ordinaria de perfil conserva hash, `version_credenciales` y sesiones vigentes (EST-03), y la re-ejecución de la migración.

Para verificar AUTH-03 por HTTP y consultar los registros persistidos con conexiones JDBC independientes:

```bash
SIENEP_INTEGRATION_JDBC_URL='jdbc:postgresql://localhost:5432/base_de_pruebas?currentSchema=proyecto' \
  ./mvnw -Dtest=LoginAuditIntegrationTest test
```

Usar una **base exclusiva de pruebas**, preparada con `db`, sin tráfico concurrente. La prueba crea y elimina sus cuentas ficticias, verifica éxitos y rechazos (también con una sesión de otra cuenta), ausencia de duplicados y secretos, persistencia pese al rollback del invocador y ausencia de token cuando PostgreSQL impide guardar la auditoría. Para este último caso agrega una restricción temporal a la tabla y la elimina al finalizar. Usa las mismas variables de conexión opcionales y se omite sin `SIENEP_INTEGRATION_JDBC_URL`.

Para verificar AUTH-04 con HTTP y PostgreSQL reales:

```bash
SIENEP_INTEGRATION_JDBC_URL='jdbc:postgresql://localhost:5432/base_de_pruebas?currentSchema=proyecto' \
  ./mvnw -Dtest=PersistentLogoutIntegrationTest test
```

Requiere una **base exclusiva de pruebas sin tráfico concurrente**, con todos los scripts de `db` aplicados y permisos para modificar su esquema. Comprueba revocación entre dos instancias y después de reiniciarlas, sesiones no afectadas, logout repetido y concurrente, almacenamiento sin JWT ni `jti` en claro, re-ejecución de la migración y limpieza de vencidos. Provoca fallos reales de persistencia y auditoría para verificar **500 sin revocación parcial**, y luego recupera el logout. Crea y elimina sus cuentas y revocaciones; los eventos anónimos de logout repetidos/vencidos pueden permanecer en esta base descartable. Usa las mismas variables opcionales de conexión y se omite sin `SIENEP_INTEGRATION_JDBC_URL`.

Para verificar AUTH-05 con HTTP y PostgreSQL reales:

```bash
SIENEP_INTEGRATION_JDBC_URL='jdbc:postgresql://localhost:5432/base_de_pruebas?currentSchema=proyecto' \
  ./mvnw -Dtest=RoleAccessIntegrationTest test
```

Requiere una **base exclusiva de pruebas sin tráfico concurrente**, con todos los scripts de `db` aplicados y permisos para modificar su esquema. Comprueba protección de roles vía API y SQL, alcance de INVITADO, alta de estudiantes con rol explícito, cambio de contraseña/logout y pérdida de acceso de tokens existentes tras desactivar/cambiar el rol. Simula cuentas antiguas sin rol dentro de una transacción que revierte por completo, ejecutando la migración dos veces y verificando asignaciones y credenciales. Sin `SIENEP_INTEGRATION_JDBC_URL`, se omite. Usa las mismas variables opcionales de conexión.

La regresión `AuditAtomicityIntegrationTest` usa la misma configuración y base aislada. Para ejecutarla junto con roles, usar `-Dtest=RoleAccessIntegrationTest,AuditAtomicityIntegrationTest`. Provoca fallos reales del INSERT de auditoría exitosa y, en otro caso, de ambas auditorías; verifica **500 sin cambios de hash/versión, sesión anterior vigente**, persistencia independiente del fallo cuando la base lo permite y recuperación normal al quitar la restricción.

### Verificación integral de autenticación (AUTH-08)

Verificación del 11/12/2026: **223 pruebas aprobadas con Maven/Surefire**, sin fallos ni omisiones, contra PostgreSQL 17.6 temporal inicializado desde `db/`, con `ddl-auto=validate`. Se reutilizan las pruebas existentes; se amplió `RoleAccessIntegrationTest` para comprobar que desactivar una cuenta en PostgreSQL rechaza su JWT todavía vigente y un nuevo login, conservando la sesión de otra cuenta.

| Criterio | Evidencia existente |
|----------|--------------------|
| Login, recurso permitido, logout y rechazo tras reinicio | `PersistentLogoutIntegrationTest`: HTTP real, dos instancias, reinicio, otras sesiones no afectadas, limpieza y fallos de persistencia/auditoría |
| Cambio de contraseña e invalidación de varias sesiones | `CredentialVersionIntegrationTest`: HTTP/PostgreSQL reales, concurrencia, reinicio y edición administrativa |
| Roles, INVITADO y cuentas/roles inactivos | `RoleAccessIntegrationTest` y `LoginAuditIntegrationTest`: autorización y revalidación en DB, login genérico y auditoría persistida |
| JSON 400/401/403 y validaciones | `ChangePasswordSecurityTest`: cadena real de filtros/servicio con persistencia simulada; las integraciones anteriores verifican también 401 JSON por HTTP real |
| Rollback ante fallo de auditoría | `AuditAtomicityIntegrationTest` y `PersistentLogoutIntegrationTest`: cambios/revocaciones sin confirmaciones parciales |

Para repetir la verificación del backend, usar el comando de suite completa con una base aislada indicado al inicio de esta sección. Las integraciones son opt-in: no considerar una ejecución con pruebas omitidas como evidencia equivalente.

**Contrato con el frontend:** se ejecutó una copia del commit `928072dd1e3b17336b04ffc1f0d8fe724ce617f3` de `sienep-frontend`, con Next.js 16.4.6, Node 24.22.2 y `next dev --webpack`, conectada al backend y PostgreSQL temporales mediante `BACKEND_API_URL`. El repositorio frontend original quedó intacto. Pasaron **26 comprobaciones HTTP** sobre los Route Handlers reales:

- Login `{email,password}`: 200 del backend `{token,nombre}` se adapta a `{user:{email,nombre,roles}}` y cookies HttpOnly. Credenciales incorrectas, cuenta inexistente/inactiva: 401 genérico; email inválido: 400 con `fieldErrors`.
- Acceso permitido: 200; INVITADO sin permiso: 403 conservando su sesión.
- Cambio de contraseña: 400 conserva sesión, 204 limpia cookies; solo se reenvían `currentPassword` y `newPassword`, y los JWT anteriores de la cuenta quedan rechazados. Otra cuenta conserva su acceso.
- Logout: limpia cookies y el backend rechaza el JWT revocado; el cierre local repetido funciona. Por diseño del Route Handler, el frontend también limpia cookies si el backend falla: su 200 confirma la salida local y, en ese caso, no acredita una revocación persistida.
- Un 401 al consultar datos protegidos limpia las cookies del frontend y permite volver a iniciar sesión.

En navegador se verificaron el mensaje genérico del login incorrecto, el acceso al panel con credenciales correctas y la vuelta a `/login?notice=session-expired` al recibir 401 del recurso de estudiantes.

**Hallazgo pendiente del frontend — [AUTH-10](https://trello.com/c/erJY0TFf):** tras invalidar una sesión desde otra sesión, el backend responde 401 pero `GET /api/auth/session` del frontend todavía devuelve 200 con `authenticated:true`. En pantalla, una cuenta desactivada sigue viendo su panel y `/login` la redirige de vuelta allí hasta consultar un recurso protegido. `getSession` y el Proxy de Next solo comprueban el contenido y vencimiento local del JWT. El backend sigue rechazando los datos protegidos; queda pendiente sincronizar la vista de sesión/redirecciones del frontend con `/api/auth/v1/me`. La verificación identifica este defecto, no lo presenta como corregido.

---

## 🗂️ Estructura del Proyecto

```
src/main/java/uy/topcat/pd_backend/
├── annotation/       # Anotaciones de auditoría (@Auditable, @Operacion)
├── config/           # Configuración (Security, OpenAPI, Scheduling, AuditAspect)
├── controller/       # Endpoints REST
├── dto/              # DTOs de entrada/salida
├── exception/        # Excepciones y GlobalExceptionHandler
├── mapper/           # Mappers MapStruct
├── model/            # Entidades JPA
├── repository/       # Repositorios Spring Data JPA
├── security/         # JWT, filtros, blacklist y control de datos sensibles
├── service/          # Lógica de negocio (incluye schedulers y exportación PDF)
├── utils/            # Utilidades
└── validation/       # Validaciones personalizadas (@ValidCI, @ValidAge)
```

---

## Licencia

Este proyecto académico no declara una licencia de uso o redistribución propia. La dependencia iText 5 se distribuye bajo los términos de la licencia AGPL v3.
