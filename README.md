## Equipo

**Nombre del equipo:** DataLogic

| Integrante | Correo institucional | GitHub |
| --- | --- | --- |
| Felipe Droguett | fel.droguett@duocuc.cl | Felipe-Droguett-Q, Ubuntu |
| Felipe Perez | fb.perez@duocuc.cl | Pipe-25a |
| Benjamin Venegas | ben.venegasc@duocuc.cl | Benja-patano |

# Backend Veterinaria San Marcos

API REST para la gestión de una veterinaria: autenticación con JWT, roles de usuario y base de datos PostgreSQL. Funciona junto al frontend [Veterinaria_parte2](https://github.com/Pipe-25a/Veterinaria_parte2).

## Stack

| Componente | Tecnología |
| --- | --- |
| Lenguaje | Java 21 |
| Framework | Spring Boot 4.1.2 |
| Base de datos | PostgreSQL (perfil `postgres`, por defecto) o H2 en memoria (perfil `dev`) |
| Seguridad | JWT + contraseñas con BCrypt |
| Documentación | Swagger UI / OpenAPI |
| Build | Maven (incluye Maven Wrapper, no necesitas instalar Maven) |

## Contenido

- [Requisitos](#requisitos)
- [Inicio rápido](#inicio-rápido)
- [Variables de entorno](#variables-de-entorno)
- [Perfiles: PostgreSQL y H2](#perfiles-postgresql-y-h2)
- [API y documentación](#api-y-documentación)
- [Usuarios y roles](#usuarios-y-roles)
- [CORS](#cors)
- [Levantar backend y frontend juntos](#levantar-backend-y-frontend-juntos)
- [Pruebas](#pruebas)
- [Limitaciones conocidas](#limitaciones-conocidas)
- [Problemas comunes](#problemas-comunes)

## Requisitos

- **JDK 21**
- **Git**
- **PostgreSQL** instalado y corriendo (solo para el perfil por defecto)
- **Node.js y npm** (solo si vas a levantar el frontend)

## Inicio rápido

1. Clona el repositorio:

   ```bash
   git clone https://github.com/Pipe-25a/Veterinaria_Backend.git
   cd Veterinaria_Backend
   ```

2. Crea la base de datos en PostgreSQL. El nombre por defecto es `backend`:

   ```sql
   CREATE DATABASE backend;
   ```

3. Copia el archivo de ejemplo y completa tus valores (mínimo `DB_USERNAME`, `DB_PASSWORD` y `JWT_SECRET`):

   ```bash
   cp .env.example .env
   ```

4. Carga las variables y arranca la app. Spring **no** lee el `.env` automáticamente, así que hay que exportarlo en la terminal:

   ```bash
   set -a
   . ./.env
   set +a
   ./mvnw spring-boot:run
   ```

5. Comprueba que levantó abriendo Swagger: <http://localhost:8080/swagger-ui/index.html>

> **Sin PostgreSQL:** si solo quieres probar rápido, usa el [perfil H2](#perfil-dev-h2).

## Variables de entorno

| Variable | Requerida | Valor por defecto | Descripción |
| --- | :---: | --- | --- |
| `DB_USERNAME` | Sí | — | Usuario de PostgreSQL |
| `DB_PASSWORD` | Sí | — | Contraseña de PostgreSQL |
| `JWT_SECRET` | Sí | — | Secreto para firmar los JWT. Mínimo **32 bytes** |
| `DB_HOST` | No | `localhost` | Host de la base de datos |
| `DB_PORT` | No | `5432` | Puerto de la base de datos |
| `DB_NAME` | No | `backend` | Nombre de la base de datos |
| `JWT_EXPIRATION_SECONDS` | No | `3600` | Duración del token en segundos |
| `PORT` | No | `8080` | Puerto del servidor |
| `APP_CORS_ALLOWED_ORIGINS` | No | — | Orígenes permitidos extra, separados por comas (ver [CORS](#cors)) |
| `ADMIN_EMAIL` | No | — | Email del ADMIN inicial (se usa también como username) |
| `ADMIN_PASSWORD` | No | — | Contraseña del ADMIN inicial (se guarda con BCrypt) |
| `ENCARGADO_EMAIL` / `ENCARGADO_PASSWORD` | No | — | Cuenta de prueba con rol ENCARGADO para la app Kaiju (solo se crea si ambas están definidas) |
| `VENDEDOR_EMAIL` / `VENDEDOR_PASSWORD` | No | — | Cuenta de prueba con rol VENDEDOR para la app Kaiju (solo se crea si ambas están definidas) |

## Perfiles: PostgreSQL y H2

### Perfil `postgres` (por defecto)

`application.properties` lo activa automáticamente. Con `ddl-auto=update`, al iniciar la app se crean las tablas que falten y se actualiza el esquema. Lo que **no** hace es crear la base de datos: debe existir y tu usuario necesita permisos sobre ella.

Al arrancar, el inicializador crea los **roles** y los **estados de cita** base.

### Perfil `dev` (H2)

Base de datos en memoria, útil para desarrollo rápido sin instalar PostgreSQL. Se activa de forma explícita:

```bash
JWT_SECRET='secreto-aleatorio-de-al-menos-32-bytes' SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
```

- Los datos **se pierden** al detener la aplicación.
- La consola H2 está disponible en `/h2-console` mientras el perfil esté activo.

## API y documentación

| Recurso | URL |
| --- | --- |
| API base | `http://localhost:8080/api/v1` (o el puerto que definas en `PORT`) |
| Swagger UI | `http://localhost:8080/swagger-ui/index.html` |
| OpenAPI (JSON) | `http://localhost:8080/v3/api-docs` |

### Endpoints principales

| Endpoint | Descripción | Acceso |
| --- | --- | --- |
| `POST /api/v1/auth/register` | Registro público (crea usuario con rol CLIENTE) | Público |
| `POST /api/v1/auth/login` | Inicio de sesión, devuelve un JWT | Público |
| `GET /api/v1/auth/me` | Valida el JWT y devuelve el usuario actual | JWT válido |
| `/api/v1/users` | Gestión de usuarios | Solo ADMIN |

## Usuarios y roles

- El registro público siempre crea usuarios con rol **CLIENTE**.
- **No hay credenciales de prueba.** Para tener un ADMIN, define `ADMIN_EMAIL` y `ADMIN_PASSWORD` antes del primer arranque; el inicializador creará la cuenta con username igual al email y contraseña BCrypt.
- El seed del ADMIN se omite si falta alguna de las dos variables o si ya existe un usuario con ese email/username.
- Roles disponibles: `ADMIN`, `RECEPCIONISTA`, `VETERINARIO`, `CLIENTE` y, para la app Kaiju, `ENCARGADO` y `VENDEDOR` (se crean al arrancar).
- Cuentas de prueba de Kaiju: define `ENCARGADO_EMAIL`/`ENCARGADO_PASSWORD` y `VENDEDOR_EMAIL`/`VENDEDOR_PASSWORD` antes del primer arranque. Si falta alguna variable del par, esa cuenta no se crea.

## Uso desde la app móvil Kaiju

Este backend también atiende a la app Android **Kaiju** (inventario, DSY1105). La app usa:

| Endpoint | Uso en Kaiju | Acceso |
| --- | --- | --- |
| `POST /api/v1/auth/login` | Inicio de sesión (correo y contraseña) y obtención del JWT | Público |
| `GET /api/v1/users` | Listar usuarios | Solo ADMIN |
| `POST /api/v1/users` | Crear usuario con rol | Solo ADMIN |
| `PUT /api/v1/users/{id}` | Editar usuario o rol | Solo ADMIN |
| `DELETE /api/v1/users/{id}` | Eliminar usuario | Solo ADMIN |
| `GET /api/v1/roles` | Catálogo de roles | Solo ADMIN |

Perfiles de Kaiju: `ADMIN` → Administrador, `ENCARGADO` → Encargado, `VENDEDOR` → Vendedor.
El inventario (productos y movimientos) se guarda localmente en la app con Room; el backend solo gestiona autenticación y usuarios.

## CORS

Por defecto se permiten los puertos locales **3000, 4200 y 5173**. Para un frontend desplegado (u otro origen), define `APP_CORS_ALLOWED_ORIGINS` con el origen exacto, o varios separados por comas:

```bash
APP_CORS_ALLOWED_ORIGINS=https://mi-frontend.com,http://localhost:5173
```

CORS usa credenciales, por lo tanto **no admite comodines** (`*`).

## Levantar backend y frontend juntos

1. Deja el backend corriendo siguiendo el [Inicio rápido](#inicio-rápido).
2. Clona y configura el frontend:

   ```bash
   git clone https://github.com/Pipe-25a/Veterinaria_parte2.git
   cd Veterinaria_parte2
   cp .env.example .env
   npm ci
   npm run dev -- --host 0.0.0.0
   ```

3. En el `.env` del frontend, `VITE_API_URL` debe apuntar al backend: `http://<host-del-backend>:8080/api/v1`. Si backend y navegador no comparten `localhost`, cambia el host.
4. En el backend, agrega el origen del frontend a `APP_CORS_ALLOWED_ORIGINS` (con Vite local normalmente es `http://localhost:5173`).
5. Para verificar el frontend:

   ```bash
   npm run build
   npm run test:run
   ```

Para probar el flujo de autenticación, registra un usuario desde el frontend o Swagger (será CLIENTE). Si configuraste `ADMIN_EMAIL` y `ADMIN_PASSWORD`, puedes entrar como ADMIN con esos datos.

## Pruebas

```bash
./mvnw test
```

## Limitaciones conocidas

- No hay `docker-compose` ni script SQL de inicialización: PostgreSQL se instala y configura por separado.
- El seed ADMIN está desactivado si falta `ADMIN_EMAIL` o `ADMIN_PASSWORD`. Defínelas en el primer arranque si necesitas administración.
- **Mascotas, citas y fichas veterinarias** todavía usan datos de ejemplo y/o `localStorage` en el navegador. Esos datos no se comparten ni migran entre equipos y **no son persistencia del backend**.
- La URL por defecto del frontend apunta a `localhost`. En otro computador hay que configurar `VITE_API_URL` con una dirección alcanzable desde el navegador y permitir ese origen en CORS.

## Problemas comunes

| Síntoma | Causa probable |
| --- | --- |
| La app no arranca y reclama `JWT_SECRET` | La variable no está exportada o tiene menos de 32 bytes |
| Error de conexión a la base de datos | PostgreSQL apagado, la base `backend` no existe, o `DB_USERNAME`/`DB_PASSWORD` incorrectos |
| Las variables del `.env` no se aplican | Spring no carga `.env`: ejecuta `set -a; . ./.env; set +a` en la misma terminal antes de `./mvnw spring-boot:run` |
| El frontend recibe errores de CORS | Falta agregar su origen exacto en `APP_CORS_ALLOWED_ORIGINS` (sin comodines) |
| No puedo entrar como ADMIN | `ADMIN_EMAIL` y `ADMIN_PASSWORD` no estaban definidas en el primer arranque, o ya existía ese usuario |
