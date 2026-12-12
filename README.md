# Backend veterinario

API REST con Spring Boot 4.1.2, Java 21, PostgreSQL por defecto y autenticación JWT.
Las contraseñas se almacenan con BCrypt.

## Requisitos

- JDK 21.
- PostgreSQL instalado y ejecutándose para el perfil predeterminado.
- Node.js y npm para levantar el frontend, disponible en el repositorio
  [Veterinaria_parte2](https://github.com/Pipe-25a/Veterinaria_parte2).

El proyecto incluye Maven Wrapper (`./mvnw`), así que no hace falta instalar Maven.

## PostgreSQL (perfil predeterminado)

`application.properties` activa el perfil `postgres`. Crea previamente la base de
datos configurada (por defecto `backend`) y configura las variables requeridas:

| Variable | Requerida | Valor predeterminado |
| --- | --- | --- |
| `DB_HOST` | No | `localhost` |
| `DB_PORT` | No | `5432` |
| `DB_NAME` | No | `backend` |
| `DB_USERNAME` | Sí | Sin valor |
| `DB_PASSWORD` | Sí | Sin valor |
| `JWT_SECRET` | Sí | Sin valor; debe tener al menos 32 bytes |
| `JWT_EXPIRATION_SECONDS` | No | `3600` |
| `PORT` | No | `8080` |
| `APP_CORS_ALLOWED_ORIGINS` | No | Sin orígenes extra; se permiten los puertos locales 3000, 4200 y 5173 |
| `ADMIN_EMAIL` | No | Sin valor; si se define junto a `ADMIN_PASSWORD`, crea el ADMIN inicial |
| `ADMIN_PASSWORD` | No | Sin valor; se almacena con BCrypt |

Copia `.env.example` a `.env`, completa las credenciales de PostgreSQL y los
secretos y exporta sus valores en la
terminal desde la que ejecutarás Spring Boot. Spring no carga `.env`
automáticamente. En Bash puedes cargarlo así:

```bash
cp .env.example .env
# Edita .env y define DB_PASSWORD y un JWT_SECRET aleatorio de al menos 32 bytes.
set -a
. ./.env
set +a
./mvnw spring-boot:run
```

Para permitir llamadas desde un frontend desplegado, define
`APP_CORS_ALLOWED_ORIGINS` con el origen exacto del frontend (o varios orígenes
separados por comas). CORS usa credenciales y no admite comodines.
`ddl-auto=update` crea las tablas que falten y actualiza el esquema al iniciar
(la base de datos PostgreSQL en sí debe existir y el usuario necesita permisos).
El inicializador crea los roles y estados de cita base. Si `ADMIN_EMAIL` y
`ADMIN_PASSWORD` están ambas definidas, también crea un usuario ADMIN inicial
con username igual al email y contraseña BCrypt; omite el seed si faltan o si ya
existe ese email/username.

## H2 para desarrollo

El perfil alternativo `dev` usa una base H2 en memoria y la consola H2. Se activa
explícitamente con:

```bash
JWT_SECRET='secreto-aleatorio-de-al-menos-32-bytes' SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
```

Los datos H2 se pierden al detener la aplicación. La consola está disponible en
`/h2-console` mientras corre ese perfil.

## API y documentación

- API base: `http://localhost:8080/api/v1` (o el puerto definido en `PORT`).
- Swagger UI: `http://localhost:8080/swagger-ui/index.html`.
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`.
- Usuarios: `/api/v1/users`; solo ADMIN.
- Autenticación: `/api/v1/auth/register`, `/api/v1/auth/login` y `/api/v1/auth/me`.

El registro público crea usuarios con rol CLIENTE. No hay credenciales de prueba.
Configura `ADMIN_EMAIL` y `ADMIN_PASSWORD` para que el inicializador cree la cuenta
administradora inicial. El endpoint de validación `/auth/me` requiere un JWT válido.

## Verificación en un equipo limpio

1. Instala JDK 21, Git, PostgreSQL y Node.js/npm.
2. Clona este repositorio y el frontend:

   ```bash
   git clone https://github.com/Pipe-25a/Veterinaria_Backend.git
   git clone https://github.com/Pipe-25a/Veterinaria_parte2.git
   ```

3. Inicia PostgreSQL y crea una base llamada `backend` (o configura `DB_NAME`).
   No se incluye `docker-compose` ni un script SQL de inicialización.
4. En el backend, copia `.env.example` a `.env`, configura `DB_PASSWORD`,
   `JWT_SECRET` (mínimo 32 bytes) y, si necesitas el panel admin,
   `ADMIN_EMAIL`/`ADMIN_PASSWORD`; exporta las variables y ejecuta
   `./mvnw spring-boot:run` como se indica arriba.
5. Comprueba Swagger en `http://localhost:8080/swagger-ui/index.html`. Para probar
   el registro/inicio de sesión, registra un usuario; será CLIENTE. Si configuraste
   `ADMIN_EMAIL` y `ADMIN_PASSWORD`, puedes iniciar sesión como ADMIN con esos datos.
6. En el frontend, configura y arranca Vite:

   ```bash
   cd Veterinaria_parte2
   cp .env.example .env
   # Si backend y navegador no comparten localhost, cambia el host en VITE_API_URL.
   npm ci
   npm run dev -- --host 0.0.0.0
   ```

   `VITE_API_URL` debe apuntar a `http://<host-del-backend>:8080/api/v1`.
   Añade el origen del frontend a `APP_CORS_ALLOWED_ORIGINS` en el backend. Para
   Vite local normalmente será `http://localhost:5173`.

7. En el frontend, ejecuta `npm run build` y `npm run test:run` para verificar la
   compilación y los tests.

### Pendientes de despliegue identificados

- No hay `docker-compose` ni script SQL de inicialización; PostgreSQL debe
  instalarse/configurarse por separado.
- El seed ADMIN está desactivado si `ADMIN_EMAIL` o `ADMIN_PASSWORD` no están
  definidas; habilítalas durante el primer arranque si necesitas administración.
- Mascotas, citas y fichas veterinarias todavía usan datos de ejemplo y/o
  `localStorage` en el navegador; esos datos no se comparten ni migran entre
  equipos. No deben considerarse persistencia central del backend.
- La URL predeterminada del frontend apunta a localhost para desarrollo. En otro
  computador debe configurarse `VITE_API_URL` con una dirección alcanzable desde
  el navegador y permitir el origen del frontend en CORS.

## Pruebas

```bash
./mvnw test
```

El test de contexto usa el perfil H2 para no depender de una instancia PostgreSQL
externa.
