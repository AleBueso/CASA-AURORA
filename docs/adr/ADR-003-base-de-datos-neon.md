# ADR-003: Guardar los datos de producción en Neon (PostgreSQL)

- **Estado:** Aceptado
- **Fecha:** 2026-12-01
- **Autora:** Alejandra Bueso
- **Reemplaza a:** ADR-001 (solo para producción)

## Contexto

El ADR-001 eligió H2 en memoria para la demo: costo cero, pero los datos se pierden cada vez que Render reinicia, se vuelve a desplegar o se duerme tras 15 minutos sin tráfico.

Con las funcionalidades de registrar lotes (y luego pedidos), Ruth va a usar el sistema para su registro real. Perder lo que anotó sería peor que el cuaderno: el problema que más le afecta, según su cuestionario, es justamente **no llevar registro de los pedidos**.

Opciones evaluadas:

- **Azure SQL Database (SQL Server):** coincide con el stack de la clase, pero requiere cuenta de Azure, reglas de firewall para las IP de Render y más configuración.
- **Postgres gratuito de Render:** la instancia gratuita se elimina a los 30 días.
- **Neon (PostgreSQL) desde el Marketplace de Vercel:** plan gratuito sin tarjeta, los datos no expiran, se crea en minutos desde el mismo panel donde está el proyecto.

## Decisión

Usar **Neon (PostgreSQL serverless, plan Free, región us-east-1)** como base de datos de producción, creada desde **Vercel → Storage**.

- Se activa con el perfil de Spring `prod` (`SPRING_PROFILES_ACTIVE=prod` en Render) y el archivo `application-prod.properties`.
- La conexión se lee de variables de entorno de Render: `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD`. **Ninguna credencial está en el repositorio.**
- Hibernate crea y actualiza las tablas (`ddl-auto=update`) sin borrar datos.
- En producción **no** se cargan los datos de ejemplo (`app.datos-demo=false`): la base arranca vacía para los datos reales de Ruth.
- En desarrollo, pruebas y CI se sigue usando **H2 en memoria con datos de ejemplo**, sin depender de servicios externos.

## Consecuencias

### Positivas
- Los lotes y pedidos de Ruth **se conservan** aunque Render se reinicie o se despliegue una versión nueva.
- **Costo cero** y sin tarjeta.
- Gracias a Spring Data JPA el cambio fue de **configuración** (driver, perfil y variables), no de lógica de negocio: el plan de salida del ADR-001 funcionó.
- Prueba automática (`DatosDemoDesactivadosTest`) que garantiza que la demo no se mezcla con los datos reales.

### Negativas
- **Motor distinto entre ambientes:** H2 en pruebas y PostgreSQL en producción; algún detalle de SQL podría comportarse distinto.
- `ddl-auto=update` no versiona los cambios del esquema; si el modelo crece, conviene pasar a migraciones con **Flyway**.
- El plan Free de Neon suspende la base tras inactividad: la primera consulta después de un rato tarda un poco más (se suma al arranque en frío de Render).
- Se agrega una dependencia externa: si Neon no está disponible, el panel no puede leer ni guardar.

### Seguimiento
- Hacer respaldos periódicos desde la consola de Neon.
- Evaluar Flyway cuando se agreguen pagos y anticipos.