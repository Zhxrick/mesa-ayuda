# Mesa de Ayuda — Proyecto ACA Calidad del Software

Sistema multiplataforma para registrar y dar seguimiento a tickets de soporte de software.
Corporación Unificada Nacional de Educación Superior (CUN) · Calidad del Software (55543) · 2026.

| Entorno | Tecnología | Carpeta | Estado |
|---|---|---|---|
| API REST + sitio web | Python 3.12, FastAPI, SQLAlchemy, Jinja2 | `backend/` | Funcional, con pruebas |
| Aplicación de escritorio | Java 21, JavaFX 21 (ejecutable `.jar`) | `desktop/` | Funcional, con pruebas |
| Aplicación móvil | Kotlin, Jetpack Compose (`.apk`, Android 8 o superior) | `mobile/` | Funcional, con pruebas |
| Base de datos | SQLite (desarrollo) o PostgreSQL (`MESA_DATABASE_URL`) | — | — |

Los tres clientes consumen la misma API, así que las reglas de negocio están en un solo lugar (`backend/app/services`).

## Arquitectura

```
[Web (navegador)] ─┐
[Escritorio Java] ─┼──> API REST FastAPI ──> Servicios (reglas) ──> SQLAlchemy ──> SQLite / PostgreSQL
[Móvil Kotlin]   ──┘
```

## Instalación y ejecución del backend y la web

Requisitos: Python 3.12.

```powershell
cd backend
python -m venv .venv
.\.venv\Scripts\python -m pip install -r requirements-dev.txt
$env:MESA_SECRET_KEY = "una-clave-larga-y-aleatoria"
.\.venv\Scripts\python -m app.seed          # datos de demostración
.\.venv\Scripts\python -m uvicorn app.main:app --port 8800
```

- Sitio web: http://127.0.0.1:8800
- Documentación interactiva de la API: http://127.0.0.1:8800/docs
- Usuarios de demostración: `ana@mesaayuda.test` (agente) y `sara@mesaayuda.test` (supervisora). La clave de demostración es el valor de `MESA_CLAVE_DEMO`, o `Demo-Mesa-2026` si no se define. Son datos ficticios solo para pruebas.

Para usar PostgreSQL (la base del ACA de Bases de Datos):

```powershell
$env:MESA_DATABASE_URL = "postgresql+psycopg://USUARIO:CLAVE@localhost:5432/mesa_ayuda"
```

## Aplicación de escritorio (Java)

Requisitos: JDK 21.

```powershell
cd desktop
.\gradlew test shadowJar                       # pruebas y ejecutable
java -jar build\libs\mesa-ayuda-escritorio-1.0.0.jar
```

Se conecta a `http://127.0.0.1:8800`; para otro servidor, definir la variable `MESA_API_URL`.

## Aplicación móvil (Kotlin)

Requisitos: JDK 21 y Android SDK (Android Studio). Crear `mobile/local.properties` con `sdk.dir=` apuntando al SDK.

```powershell
cd mobile
.\gradlew testDebugUnitTest assembleDebug     # pruebas y .apk
```

El instalador queda en `mobile/app/build/outputs/apk/debug/app-debug.apk`. En el emulador, el servidor por defecto es `http://10.0.2.2:8800` (el equipo anfitrión). Si el emulador no lo alcanza, ejecutar `adb reverse tcp:8800 tcp:8800` y escribir `http://127.0.0.1:8800` en la pantalla de ingreso. Por seguridad, la app solo permite HTTP sin cifrar hacia el emulador (`res/xml/seguridad_red.xml`); para un celular real el servidor debe publicarse con HTTPS y su dirección se escribe en la pantalla de ingreso.

## Endpoints principales

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/auth/login` | Devuelve un token de sesión |
| GET | `/api/tickets?estado=` | Lista tickets (filtro opcional) |
| POST | `/api/tickets` | Crea un ticket |
| GET | `/api/tickets/{id}` | Detalle |
| PATCH o POST | `/api/tickets/{id}/estado` | Cambia el estado según el flujo permitido |
| GET | `/api/catalogos` | Clientes y categorías |
| GET | `/api/metricas` | Conteo por estado y horas promedio de resolución |

Flujo de estados: `abierto → en_proceso → resuelto → cerrado` (un ticket resuelto puede volver a `en_proceso`).

## Calidad

```powershell
cd backend
.\.venv\Scripts\python -m pytest --cov=app --cov-report=term-missing   # pruebas y cobertura
.\.venv\Scripts\python -m flake8 app tests                             # estilo
.\.venv\Scripts\python -m radon cc app -a -s                           # complejidad ciclomática
.\.venv\Scripts\python -m radon mi app -s                              # índice de mantenibilidad
```

La integración continua (`.github/workflows/ci.yml`) ejecuta estas verificaciones en cada cambio y exige al menos 80 % de cobertura.

## Estructura

```
backend/   API, web, pruebas
desktop/   aplicación de escritorio (Java)
mobile/    aplicación móvil (Kotlin)
docs/      diagramas UML, evidencias de pruebas y reportes métricos
```
