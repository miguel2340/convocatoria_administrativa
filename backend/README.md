## Prestadores API (Spring Boot)

Endpoints principales:
- `POST /api/auth/login` — valida usuario y contraseña (BCrypt), devuelve `accessToken` (JWT) y set-cookie `refreshToken` HttpOnly.
- `POST /api/auth/refresh` — usa cookie `refreshToken` activa y entrega nuevo `accessToken`.
- `POST /api/auth/logout` — revoca el refresh y limpia cookie.

Variables esperadas:
- `DB_USERNAME`, `DB_PASSWORD` para SQL Server.
- `JWT_SECRET` clave Base64 de 256 bits (ejemplo: `openssl rand -base64 32`).

Consideraciones:
- La columna `clave` de `usuarios` ahora debe guardar BCrypt (cost 12). Convertir contraseñas antes de usar en producción.
- Refresh tokens se guardan en tabla `refresh_tokens` con hash SHA-256 y expiración configurable (`security.jwt.refresh-token-ttl-days`).
- Zona horaria `America/Bogota`.
