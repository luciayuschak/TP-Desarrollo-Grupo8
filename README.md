# Instrucciones de instalación y ejecución

## Requisitos previos

Para ejecutar el sistema, es necesario contar con las siguientes herramientas instaladas:

- Java JDK 25.
- Apache Maven.
- PostgreSQL.
- Node.js y npm.

## 1. Preparación del proyecto

Descomprimir el archivo ZIP en una carpeta y abrirla desde un IDE o una terminal. El proyecto se encuentra dividido en dos carpetas principales: `api` (backend) y `frontend`.

## 2. Configuración de la base de datos

Iniciar el servicio de PostgreSQL y verificar que la base de datos `deso` se encuentre disponible.

En caso de ejecutar el sistema por primera vez, crear la base de datos y ejecutar los scripts de esquema de `api/db` en el siguiente orden:

1. `cu20_schema.sql`
2. `cu21_schema.sql`
3. `cu28_schema.sql`
4. `cu25_schema.sql`
5. `cu26_schema.sql`

Para cargar los datos de demostración en una base nueva, ejecutar luego `cu20_seed.sql`, `cu28_seed.sql`, `cu25_seed.sql` y `cu26_seed.sql`, en ese orden. El script `cu26_ajuste_demo_escala.sql` adecua a la escala 0–10 los datos históricos de demostración del CU28; usarlo únicamente sobre datos de demo. `cu26_verificar_demo.sql` permite revisar la estructura de prueba del CU26.

El backend usa Spring Data JPA con Hibernate y conserva SQL directo para operaciones específicas de PostgreSQL. Hibernate valida las tablas existentes (`ddl-auto=validate`); no crea, modifica ni elimina el esquema automáticamente. Los scripts SQL siguen siendo necesarios en una instalación nueva.

**Importante:** si la base de datos ya cuenta con todos los esquemas necesarios, no es necesario volver a ejecutar los scripts SQL.

## 3. Ejecución del backend

Desde una terminal, ingresar a la carpeta `api`:

```powershell
cd api
```

Configurar los datos de conexión a PostgreSQL:

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/deso'
$env:DB_USER = 'postgres'
$env:DB_PASSWORD = 'TU_CONTRASEÑA'
```

Iniciar el servidor backend mediante el siguiente comando:

```powershell
mvn spring-boot:run
```

El servidor estará disponible en http://localhost:8080.

## 4. Ejecución del frontend

Una vez iniciado el backend, abrir una segunda terminal desde la carpeta raíz del proyecto y ejecutar:

```powershell
cd frontend
npm install
npm run dev
```

## 5. Acceso al sistema

Cuando ambos servidores estén funcionando, acceder desde el navegador a:

**http://localhost:3000**

Desde allí se podrá acceder al menú principal y utilizar las distintas funcionalidades implementadas.

## 6. Pruebas

Desde `api`, ejecutar las pruebas unitarias:

```powershell
mvn clean test
```

Para ejecutar también las pruebas de integración con PostgreSQL, crear una base de pruebas independiente (por ejemplo, `deso_test`) con los cinco scripts de esquema indicados arriba, sin datos de demostración, y configurar:

```powershell
$env:DB_URL = 'jdbc:postgresql://localhost:5432/deso_test'
$env:DB_USER = 'postgres'
$env:DB_PASSWORD = 'TU_CONTRASEÑA'
$env:DAO_INTEGRACION = 'true'
mvn clean test
Remove-Item Env:DAO_INTEGRACION
```

Las pruebas de integración comprueban los flujos existentes, el uso conjunto de Hibernate y JDBC, la validación de preguntas y la reversión de una transacción. Utilizar una base de pruebas, no una base con datos reales.

