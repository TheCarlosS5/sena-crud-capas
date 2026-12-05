# Sistema de Gestión Académica SENA — Arquitectura por Capas

Aplicación web completa organizada en tres capas independientes, migrada desde `json-server` a un backend real en **Java 17 + Spring Boot** conectado a **PostgreSQL en Docker** y consumido desde un cliente web en **HTML, CSS y JavaScript**.

- **Repositorio GitHub:** https://github.com/TheCarlosS5/sena-crud-capas
- **Informe paso a paso:** [Informe_Paso_a_Paso_Arquitectura_Capas.pdf](./Informe_Paso_a_Paso_Arquitectura_Capas.pdf)

---

## 0. Clonar el Repositorio

```bash
git clone https://github.com/TheCarlosS5/sena-crud-capas.git
cd sena-crud-capas
```

---

## 1. Estructura del Proyecto (Arquitectura por Capas)

```text
sena-crud-capas/
├── .env.example                 # Plantilla de variables de entorno (segura para Git)
├── .env                         # Variables reales locales (excluido en .gitignore)
├── .gitignore                   # Excluye .env, target/, node_modules/ y archivos del IDE
├── docker-compose.yml           # Contenedor PostgreSQL 16 con persistencia en volumen
├── README.md                    # Instrucciones de instalación y ejecución
├── backend/                     # Capa de Lógica y API REST (Spring Boot)
│   └── src/main/java/com/sena/crud/
│       ├── config/              # CORS y carga inicial de datos (DataInitializer)
│       ├── controller/          # Endpoints REST (/health, /api/aprendices, /api/programas)
│       ├── exception/           # Manejo global de errores HTTP (400, 404, 500)
│       ├── model/               # Entidades JPA (Aprendiz, Programa)
│       └── repository/          # Repositorios Spring Data JPA y consultas @Query
└── front-end/                   # Capa de Presentación (HTML + CSS + JS)
    ├── index.html
    ├── css/
    └── js/
```

---

## 2. Requisitos Previos

- **Docker Desktop** (con soporte para `docker compose`)
- **Java JDK 17** (`JAVA_HOME` configurado)
- **Visual Studio Code** (con extensión *Live Server*) o **Python 3 / Node.js** para servir el front-end
- **Git**

---

## 3. Configuración Inicial (`.env`)

Antes de encender la base de datos, copia la plantilla `.env.example` para crear tu archivo `.env` local:

**En Windows (PowerShell):**
```powershell
Copy-Item .env.example .env
```

**En Linux / macOS:**
```bash
cp .env.example .env
```

Edita `.env` con tus credenciales locales (por ejemplo):
```env
DB_HOST=localhost
DB_PORT=5433
DB_NAME=sena_crud_db
DB_USER=sena_user
DB_PASSWORD=sena_password_2026

POSTGRES_DB=sena_crud_db
POSTGRES_USER=sena_user
POSTGRES_PASSWORD=sena_password_2026
```

---

## 4. Levantar PostgreSQL en Docker

Desde la raíz del proyecto (`sena-crud-capas/`):

```bash
docker compose up -d
```

Verificar que el contenedor esté corriendo y saludable:
```bash
docker ps
```
Deberías ver el contenedor `sena-postgres-crud` en estado `Up ... (healthy)` escuchando en el puerto `5433`.

---

## 5. Ejecutar el Backend (Spring Boot)

Entra a la carpeta `backend/` y ejecuta el wrapper de Maven (no requiere tener Maven instalado globalmente).

**En Windows (PowerShell o CMD):**
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

**En Linux / macOS:**
```bash
cd backend
chmod +x mvnw
./mvnw spring-boot:run
```

El servidor quedará activo en `http://localhost:8080`. Al arrancar por primera vez, Hibernate crea las tablas `programas` y `aprendices`, y `DataInitializer` inserta datos iniciales si están vacías.

---

## 6. Abrir el Cliente Web (Front-End)

No abras `index.html` con doble clic (`file://`), porque usa módulos ES (`type="module"`). Sírvelo con un servidor local:

**Opción A — VS Code Live Server (recomendado):**
1. Abre la carpeta `sena-crud-capas` en VS Code.
2. Clic derecho en `front-end/index.html` → **Open with Live Server** (se abrirá en `http://127.0.0.1:5500/front-end/` o puerto `5500`).

**Opción B — Con Python (Windows / Linux):**
```bash
cd front-end
python -m http.server 5500
```
Luego abre en el navegador: `http://localhost:5500`.

---

## 7. Endpoints Disponibles

| Método | Ruta | Descripción |
|---|---|---|
| `GET` | `/health` | Verifica estado del servidor y conexión con PostgreSQL |
| `GET` | `/api/aprendices` | Lista todos los aprendices |
| `GET` | `/api/aprendices/{id}` | Consulta un aprendiz por ID (`404` si no existe) |
| `GET` | `/api/aprendices/buscar?texto=...` | Búsqueda personalizada (`@Query` JPQL) por nombre, apellido o documento |
| `POST` | `/api/aprendices` | Crea un nuevo aprendiz (`201 Created`) |
| `PUT` | `/api/aprendices/{id}` | Actualiza un aprendiz existente (`200 OK`) |
| `DELETE` | `/api/aprendices/{id}` | Elimina un aprendiz (`200 OK`) |
| `GET` | `/api/programas` | Lista todos los programas de formación |
| `GET` | `/api/programas/{id}` | Consulta un programa por ID |
| `GET` | `/api/programas/buscar?texto=...` | Búsqueda personalizada (`@Query` JPQL) por nombre, código o nivel |
| `POST` | `/api/programas` | Crea un nuevo programa (`201 Created`) |
| `PUT` | `/api/programas/{id}` | Actualiza un programa existente (`200 OK`) |
| `DELETE` | `/api/programas/{id}` | Elimina un programa (`200 OK`) |

---

## 8. Ejecutar Todo el Stack desde Docker Hub

También tienes las imágenes listas en Docker Hub bajo `thecarlos55`:
- Backend Spring Boot: `thecarlos55/sena-crud-backend:latest` (y `:1.0`)
- Front-End Nginx: `thecarlos55/sena-crud-frontend:latest` (y `:1.0`)

Para levantar las tres capas completas (`postgres` + `backend` + `frontend`) con un solo comando usando [docker-compose.hub.yml](./docker-compose.hub.yml):

```bash
docker compose -f docker-compose.hub.yml up -d
```

Luego abre `http://localhost:5500` para el cliente web y `http://localhost:8080/health` para comprobar la API.
