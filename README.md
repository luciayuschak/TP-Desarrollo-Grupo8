# Instrucciones de instalación y ejecución

Trabajo práctico de Desarrollo de Software 2026 — Grupo 8.
Sistema de gestión de evaluaciones de perfiles.

El proyecto se encuentra dividido en dos carpetas principales: `api` (backend Java con Spring Boot) y `frontend` (Next.js). La persistencia se realiza mediante DAO y PostgreSQL.

Diagramas de diseño: [Diagrama de clases](diagramas/DiagramaDeClases.pdf), [Diagramas de secuencia](diagramas/DiagramasDeSecuencia.pdf) y [DER](diagramas/DER.pdf).

## 1. Ejecución con Docker

Para ejecutar el sistema mediante Docker, instalar Docker Desktop (Windows o macOS) o Docker Engine con Docker Compose v2 (Linux). Iniciar Docker antes de ejecutar los comandos. No es necesario instalar Java, Maven, Node.js ni PostgreSQL por separado.

Desde una terminal en la carpeta raíz del repositorio, donde se encuentra `compose.yaml`, ejecutar:

```bash
docker compose config --quiet
docker compose up -d --build --wait
```

La primera ejecución requiere conexión a Internet para descargar las imágenes y dependencias. Los puertos locales 3000 y 8080 deben estar disponibles. Docker Compose inicia tres contenedores: PostgreSQL almacena los datos en un volumen persistente, el backend se conecta a PostgreSQL mediante la red interna de Compose y el frontend consume la API desde el navegador. Los archivos Dockerfile construyen las imágenes del backend y del frontend; `compose.yaml` configura los servicios, sus puertos y el orden de inicio. En la primera instalación de la base, el archivo `docker/postgres/01-init.sql` ejecuta `api/db/01_creacion_bdd.sql` y luego `api/db/02_poblar_bdd.sql` automáticamente. Si alguno falla, la base no se declara saludable. El backend espera la inicialización completa de PostgreSQL y el frontend espera al backend.

Para verificar los servicios:

```bash
docker compose ps
```

Acceder desde el navegador a **http://localhost:3000**. El backend estará disponible en http://localhost:8080. La base de datos de Docker es independiente de una instalación local de PostgreSQL.

Para consultar los registros o detener el sistema (ejecutar cada comando por separado):

```bash
docker compose logs --tail=100 db api frontend
docker compose down
```

`docker compose down` conserva los datos. Para volver a iniciar el sistema, repetir `docker compose up -d --build --wait`. Los scripts de creación y población solo se ejecutan automáticamente cuando el volumen de PostgreSQL está vacío. No se aplican migraciones automáticamente sobre un volumen existente. La comprobación de salud de PostgreSQL requiere la marca de inicialización de los dos scripts definitivos (v2).

Si se utilizó una configuración anterior de Docker o falló la inicialización inicial, no borrar datos que se quieran conservar. Para probar una instalación nueva en un volumen independiente, detener primero la ejecución anterior y usar otro nombre de proyecto:

```bash
docker compose down
docker compose -p deso-grupo8-final up -d --build --wait
docker compose -p deso-grupo8-final ps
```

Para consultar logs o detener esa instalación, utilizar el mismo parámetro `-p deso-grupo8-final`. Si un servicio no está saludable, ejecutar `docker compose logs --tail=100 db api frontend` (con `-p` si corresponde). No reiniciar la base eliminando el volumen sin revisar primero los registros.

Opcionalmente, establecer `DESO_DB_PASSWORD` en un archivo `.env` en la raíz antes de la primera instalación. Cambiar ese valor después no modifica la contraseña que PostgreSQL ya almacenó.

**Importante:** `docker compose down -v` elimina el volumen de la base de datos de Docker y todos sus datos. Utilizar únicamente si se desea reiniciar una base de demostración descartable o si se cuenta con un respaldo.

## 2. Requisitos previos para la ejecución sin Docker

- Java JDK 25.
- Apache Maven.
- PostgreSQL.
- Node.js 22 y npm.

Clonar el repositorio o descomprimir el ZIP y abrir una terminal en la carpeta raíz del proyecto.

## 3. Configuración de la base de datos

Iniciar PostgreSQL y crear una base de datos vacía llamada `deso` desde pgAdmin o mediante:

```bash
createdb -h localhost -p 5432 -U postgres deso
```

Desde pgAdmin, abrir Query Tool sobre `deso` y ejecutar los archivos ubicados en `api/db`, en el siguiente orden:

1. `01_creacion_bdd.sql`: crea el esquema definitivo, las restricciones y los datos básicos.
2. `02_poblar_bdd.sql`: incorpora los datos adicionales de demostración.

Alternativamente, desde la raíz del repositorio y con `psql` disponible en la terminal, ejecutar:

```bash
psql -h localhost -p 5432 -U postgres -d deso -v ON_ERROR_STOP=1 -f api/db/01_creacion_bdd.sql
psql -h localhost -p 5432 -U postgres -d deso -v ON_ERROR_STOP=1 -f api/db/02_poblar_bdd.sql
```

**Importante:** los únicos scripts de instalación manual son `01_creacion_bdd.sql` y `02_poblar_bdd.sql`, en ese orden. Si la base ya contiene el esquema definitivo, no volver a ejecutar el script de creación. El backend no crea ni modifica las tablas automáticamente.

## 4. Ejecución del backend

Desde PowerShell, ingresar a la carpeta `api` y configurar los datos de conexión a PostgreSQL:

```powershell
cd api
$env:DB_URL = 'jdbc:postgresql://localhost:5432/deso'
$env:DB_USER = 'postgres'
$env:DB_PASSWORD = 'TU_CONTRASEÑA'
mvn spring-boot:run
```

Reemplazar `TU_CONTRASEÑA` por la contraseña de la instalación local. En Linux o macOS utilizar `export DB_URL=...`, `export DB_USER=...` y `export DB_PASSWORD=...` antes de iniciar Maven.

El servidor estará disponible en http://localhost:8080.

## 5. Ejecución del frontend

Una vez iniciado el backend, abrir una segunda terminal desde la raíz del proyecto y ejecutar:

```bash
cd frontend
npm ci
npm run dev
```

## 6. Acceso al sistema

Acceder desde el navegador a **http://localhost:3000**. Utilizar `localhost` para respetar la configuración de CORS.

Consultor de demostración:

- Usuario: `CONSULTOR`.
- Contraseña: `Demo2026!`.

Candidato de demostración para completar un cuestionario (CU26): tipo DNI, documento `40260026`, clave `PRUEBA12`. Con el segundo script también se puede utilizar el DNI `99000005` con la misma clave. Los accesos están sujetos al vencimiento, la cantidad máxima de ingresos y el estado del cuestionario. Si ya no se encuentran disponibles, generar una nueva evaluación y utilizar las claves de la planilla Excel.

Para probar la importación (CU06), utilizar `api/db/ejemplos/demo_final_importacion.csv`. En esa misma carpeta, `cu06_candidatos.csv` y `cu06_candidatos_actualizacion.csv` permiten probar el alta y luego la actualización y baja. También se puede preparar un CSV UTF-8 separado por punto y coma con los encabezados indicados en la pantalla. El número de candidato identifica registros existentes, que pueden ser actualizados o dados de baja lógicamente. Utilizar números y documentos libres para realizar altas de prueba.

Las credenciales y datos suministrados son exclusivamente de demostración local. Para un directorio LDAP real, configurar `LDAP_DEMO=false`, `LDAP_URL` (ldaps://), `LDAP_BASE_CONSULTORES` y `LDAP_ATRIBUTO_USUARIO`. No incluir credenciales reales en el repositorio.

## 7. Pruebas unitarias y cobertura

Desde `api`, ejecutar:

```bash
mvn clean verify
```

El comando compila el backend, ejecuta las pruebas unitarias y genera el informe JaCoCo en `api/target/site/jacoco/index.html` (desde la raíz del proyecto). Se comprueba un mínimo del 80 % de cobertura de líneas en cada uno de los gestores `GestorCompetencia`, `GestorFactor` y `GestorOpcionesRespuesta`.

Para ejecutar las pruebas de validación del frontend, desde `frontend`:

```bash
node --test tests/*.test.mjs
```

También se pueden ejecutar las pruebas del backend sin instalar Maven, desde la raíz del proyecto:

```bash
docker compose -f compose.test.yaml run --rm --build pruebas
```

El informe JaCoCo se guarda en `reportes-docker/jacoco/index.html` y los resultados de Surefire en `reportes-docker/unitarias/`. El comando devuelve el resultado de Maven y conserva los informes generados incluso si alguna prueba falla. Las pruebas unitarias utilizan Mockito y no requieren una base de datos; esta composición no inicia PostgreSQL. El build normal de Docker también ejecuta `mvn clean verify` y las pruebas JavaScript.

## 8. Endpoints de ejemplo

La URL base de la API es `http://localhost:8080`. Los endpoints de gestión requieren una sesión de consultor. Las operaciones de respuesta a cuestionarios utilizan la sesión del candidato. En Postman o en otro cliente HTTP, conservar la cookie `JSESSIONID` obtenida al autenticar. Para las solicitudes JSON, enviar `Content-Type: application/json`.

| Caso de uso | Método | Endpoint de ejemplo |
|---|---|---|
| CU01 - Autenticar usuario | POST | `/api/autenticacion/consultor` |
| CU06 - Importar candidatos | POST | `/api/candidatos/importar/preparar`, luego `/api/candidatos/importar` |
| CU09 - Dar de alta puesto | POST | `/api/puestos` |
| CU13 - Dar de alta competencia | POST | `/api/competencias` |
| CU17 - Dar de alta factor | POST | `/api/factores` |
| CU20 - Gestionar preguntas | GET | `/api/preguntas?nombrePregunta=J1` |
| CU21 - Dar de alta pregunta | POST | `/api/preguntas/alta` |
| CU22 - Modificar pregunta | PUT | `/api/preguntas/{id}` |
| CU23 - Dar de baja pregunta | DELETE | `/api/preguntas/{id}` |
| CU24 - Gestionar opciones de respuesta | GET | `/api/opciones-respuesta?nombre=SI_NO` |
| CU29 - Dar de alta opción de respuesta | POST | `/api/opciones-respuesta` |
| CU25 - Evaluar candidatos | POST | `/api/evaluar-candidatos/preparar`, `/api/evaluar-candidatos/finalizar`, `/api/evaluar-candidatos/exportar` |
| CU26 - Completar cuestionario | POST | `/api/cuestionario/autenticar`, `/api/cuestionario/iniciar`, `/api/cuestionario/responder` |
| CU28 - Emitir orden de mérito | POST | `/api/orden-merito/emitir` |

### Ejemplos de solicitudes

**CU01:** POST `/api/autenticacion/consultor`

```json
{"usuario":"CONSULTOR","contrasena":"Demo2026!"}
```

Consultar la sesión con GET `/api/autenticacion/sesion`.

**CU06:** POST `/api/candidatos/importar/preparar` sin cuerpo. Recuperar el valor `operacion` y enviarlo junto al archivo CSV mediante POST `/api/candidatos/importar` con `multipart/form-data`, campos `operacion` y `archivo`.

**CU09:** consultar GET `/api/puestos/opciones` para obtener empresas y competencias disponibles. Ejemplo de cuerpo para POST `/api/puestos`:

```json
{"codigo":9201,"nombre":"Puesto de prueba","descripcion":"Ejemplo","idEmpresa":10,"caracteristicas":[{"idCompetencia":1,"ponderacion":6}]}
```

**CU13:** POST `/api/competencias`

```json
{"codigo":92001,"nombre":"Competencia de prueba","descripcion":"Ejemplo"}
```

**CU17:** consultar GET `/api/factores/competencias` y GET `/api/factores/ordenes?idCompetencia=92001`. Ejemplo para POST `/api/factores` después de crear la competencia anterior:

```json
{"codigo":92002,"nombre":"Factor de prueba","descripcion":"Ejemplo","idCompetencia":92001,"nroOrden":1}
```

**CU20, CU21, CU22 y CU23:** obtener los identificadores mediante GET `/api/preguntas/alta/competencias`, GET `/api/preguntas/alta/factores?idCompetencia=1`, GET `/api/preguntas/alta/tipos-respuesta` y GET `/api/preguntas/alta/tipos-respuesta/1/items`. Ejemplo para POST `/api/preguntas/alta`:

```json
{"idCompetencia":1,"idFactor":1,"nombrePregunta":"Pregunta de prueba","pregunta":"¿Java distingue mayúsculas de minúsculas?","descripcion":"Ejemplo","idTipoRespuesta":1,"ponderaciones":[{"idItemRespuesta":1,"ponderacion":10},{"idItemRespuesta":2,"ponderacion":0}]}
```

Para modificar, consultar GET `/api/preguntas/{id}` y enviar PUT `/api/preguntas/{id}` con los campos `nombrePregunta`, `pregunta`, `descripcion`, `idTipoRespuesta` y `ponderaciones`. Para dar de baja, enviar DELETE `/api/preguntas/{id}`. Utilizar un identificador de una pregunta de prueba creada para ese fin.

**CU29:** POST `/api/opciones-respuesta`

```json
{"nombre":"Opción de prueba","descripcion":"Ejemplo","opciones":[{"orden":1,"descripcion":"Sí"},{"orden":2,"descripcion":"No"}]}
```

**CU25:** consultar GET `/api/evaluar-candidatos/candidatos?nroCandidato=910001` y GET `/api/evaluar-candidatos/puestos/9101`. En una base recién poblada, el siguiente cuerpo permite preparar una evaluación:

```json
{"codigoPuesto":9101,"candidatos":[{"nroCandidato":910001}]}
```

Para finalizar, utilizar `codigoPuesto`, el arreglo `candidatos` completo devuelto por `/preparar` (incluidas las claves), `nombre` obligatorio y `descripcion` opcional. Para exportar, enviar la respuesta completa de `/finalizar` a `/exportar`; el formato predeterminado es XLS. También se admite `/exportar?formato=csv`.

**CU26:** cerrar la sesión de consultor y autenticar al candidato mediante POST `/api/cuestionario/autenticar`:

```json
{"tipoDocumento":"DNI","documento":"40260026","clave":"PRUEBA12"}
```

Consultar GET `/api/cuestionario/actual` y enviar POST `/api/cuestionario/iniciar` cuando el estado lo permita. Para responder o guardar un borrador, utilizar `numeroBloque` y `respuestas`, con los identificadores reales `idPreguntaCuestionario` e `idItem` devueltos en el bloque. Endpoints: POST `/api/cuestionario/responder` y POST `/api/cuestionario/borrador`.

**CU28:** consultar GET `/api/orden-merito/puestos?codigo=9101` y GET `/api/orden-merito/puestos/9101/evaluaciones`. Ejemplo de cuerpo para POST `/api/orden-merito/emitir`:

```json
{"codigoPuesto":9101,"todas":true,"idsEvaluacion":[],"emitidoPor":"CONSULTOR"}
```

Los códigos, nombres e identificadores de ejemplo deben ajustarse a los datos disponibles y no repetirse en las altas. Para los ejemplos que utilizan los códigos 9101 o 910001 es necesario haber ejecutado `02_poblar_bdd.sql`.
