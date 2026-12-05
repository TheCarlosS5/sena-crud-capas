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
| `PATCH` | `/api/aprendices/{id}` | Actualiza solamente los campos enviados (`200 OK`) |
| `DELETE` | `/api/aprendices/{id}` | Elimina un aprendiz (`200 OK`) |
| `GET` | `/api/programas` | Lista todos los programas de formación |
| `GET` | `/api/programas/{id}` | Consulta un programa por ID |
| `GET` | `/api/programas/buscar?texto=...` | Búsqueda personalizada (`@Query` JPQL) por nombre, código o nivel |
| `POST` | `/api/programas` | Crea un nuevo programa (`201 Created`) |
| `PUT` | `/api/programas/{id}` | Actualiza un programa existente (`200 OK`) |
| `PATCH` | `/api/programas/{id}` | Actualiza solamente los campos enviados (`200 OK`) |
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

---

## 9. Ejemplos de payload

Envía un objeto JSON con `Content-Type: application/json`. La API devuelve `400` si el objeto contiene claves repetidas o campos desconocidos. El `id` es de solo lectura y el servidor lo asigna al crear un registro. Guarda los ejemplos como `programa.json` y `aprendiz.json`.

**Crear un programa con `POST /api/programas`**

```json
{
  "nombre": "Análisis y Desarrollo de Software",
  "codigo": "9101",
  "nivel": "Tecnólogo",
  "duracion": 24,
  "estado": true
}
```

**Crear un aprendiz con `POST /api/aprendices`**

```json
{
  "documento": "9900000101",
  "nombres": "Lucía Elena",
  "apellidos": "Rojas Castro",
  "correo": "lucia.rojas@example.com",
  "telefono": "+573000000001",
  "fechaNacimiento": "2000-04-15",
  "ciudad": "Neiva",
  "estado": "Activo"
}
```

Desde la carpeta donde guardaste los archivos, ejecuta estos comandos. En Windows, usa `curl.exe`.

```bash
curl -i -X POST http://localhost:8080/api/programas -H "Content-Type: application/json" --data-binary @programa.json
curl -i -X POST http://localhost:8080/api/aprendices -H "Content-Type: application/json" --data-binary @aprendiz.json
```

Las altas devuelven `201` con el registro y su `id`. Usa el identificador devuelto para consultar, editar o eliminar el recurso. `PUT` recibe todos los campos obligatorios. `PATCH` acepta solo los campos que quieras editar. Por ejemplo, para `PATCH /api/programas/{id}` puedes enviar `{"duracion": 36, "estado": false}`. Si omites el estado al crear un registro, el programa queda en `true` y el aprendiz en `Activo`. En las actualizaciones, el estado que omitas conserva su valor.

| Recurso | Validaciones principales |
|---|---|
| Programas | Nombre de 4 a 120 caracteres, código único de 2 a 20 dígitos, nivel en `Tecnólogo`, `Técnico`, `Especialización` o `Curso Corto`, duración entera de 1 a 48 meses y estado booleano. |
| Aprendices | Documento único de 5 a 15 dígitos, nombres y apellidos de 2 a 60 caracteres, correo único sin distinguir mayúsculas de hasta 150 caracteres, teléfono de 7 a 15 dígitos con `+` opcional, fecha `AAAA-MM-DD` para edades de 14 a 120 años en Colombia, ciudad de 2 a 60 caracteres y estado `Activo` o `Inactivo`. |

El documento y el teléfono deben contener algún dígito distinto de cero. Envía el documento, el código y el teléfono como texto para conservar los ceros iniciales. Los errores de validación o duplicados devuelven `400` con `message` y, cuando corresponde, `fields`. Un identificador válido sin registro devuelve `404`.

```json
{
  "message": "Este correo ya está registrado.",
  "fields": {
    "correo": "Este correo ya está registrado."
  }
}
```

---

## 10. Pruebas automatizadas y de carga

Con Docker activo, ejecuta desde la raíz del repositorio:

```powershell
cd backend
.\mvnw.cmd verify
```

En Linux o macOS, usa `./mvnw verify` en `backend/`. La suite levanta un PostgreSQL temporal con Testcontainers y verifica la API mediante MockMvc.

Las pruebas cubren el CRUD de ambos recursos, la búsqueda, los límites, los tipos JSON, las actualizaciones parciales, la unicidad de los correos en PostgreSQL y el acceso del cliente web por CORS.

Para la carga, arranca la API en local con una base PostgreSQL desechable. Desde la raíz del repositorio, ejecuta:

```bash
python prueba_estres.py --puerto 8080 --ciclos 1200 --trabajadores 48
```

Cada ciclo crea, consulta, busca, actualiza y elimina un registro sintético. El script comprueba rechazos esperados, altas simultáneas con datos duplicados y dos cambios concurrentes al mismo registro. Al terminar informa códigos HTTP, latencias p50/p95/p99 y fallos. Solo conecta a `127.0.0.1` e intenta limpiar los registros que creó.

La suite actual tiene 51 pruebas automatizadas. La primera ejecución de carga con Spring Boot y PostgreSQL 16 procesó 9.754 solicitudes en 37,32 s con 48 trabajadores y cero fallos. El percentil 95 fue de 451,6 ms en ese equipo.

En la segunda revisión, 32 trabajadores completaron 4.106 solicitudes con cero fallos y un percentil 95 de 317,8 ms.

Al arrancar, el backend crea un índice único para el correo sin distinguir mayúsculas. Si una base antigua contiene correos duplicados que solo difieren en mayúsculas, concilia esos registros antes de arrancar la versión nueva.
