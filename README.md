# Casa Aurora · Control de lotes y pedidos

**Código de verificación:** `LEARN-CAP-1E72416E`

Sistema web para **Casa Aurora**, emprendimiento de vino artesanal de flor de Jamaica en Danlí, El Paraíso (Honduras), activo desde 2019. Proyecto de la clase **Ingeniería de Software 1**.

## Cliente

- **Clienta:** Ruth Daniela Rodríguez, dueña de Casa Aurora.
- **Producción:** micro lotes de 5 galones (19 litros, unas 24 botellas de 750 ml), con hasta 6 lotes al mismo tiempo. Cada lote fermenta 8 días y reposa 3.
- **Ventas:** unas 90 botellas al mes (más de 150 esperadas en noviembre) por WhatsApp, Instagram, Facebook y ferias de emprendedores. Precio: L.300 la unidad y L.280 por mayoreo (más de 6 botellas).

## Problema

Los pedidos y reservas se anotan en un cuaderno o en el celular solo cuando hay uno cerca, así que se olvidan encargos y fechas de entrega. Al no llevar el orden de llegada, a veces se entregan botellas a quien pidió después y quedan sin vino clientes que pidieron antes. Además, no hay un control claro de cuántas botellas hay disponibles, y revisarlo toma unos 20 minutos.

## Feature

**Registro de pedidos y reservas conectado a los lotes de producción.**

- Registro de lotes con cálculo automático de días y estado (fermentando, reposando, listo, embotellado).
- Ajuste de la fecha estimada cuando la temperatura alarga la fermentación.
- Registro de pedidos con cliente, cantidad, canal y fecha de entrega.
- Asignación de pedidos por orden de llegada a botellas disponibles o al próximo lote.
- Vista de botellas disponibles y comprometidas.

## Tecnologías

| Capa | Tecnología |
|---|---|
| Backend | Java, Spring Boot |
| Base de datos | SQL Server |
| Frontend | HTML, CSS y JavaScript |
| Tests | JUnit 5 |
| Integración continua | GitHub Actions |

## Estado del proyecto

- [x] Definición del cliente y del problema
- [ ] Proyecto base en Spring Boot
- [ ] Módulo de lotes
- [ ] Módulo de pedidos
- [ ] Interfaz web para celular
## Flujo de trabajo con Git

El proyecto usa **GitHub Flow**: `main` siempre está estable y desplegado (Render + Vercel), y todo cambio entra por un pull request desde una rama de trabajo.

### Ramas
| Prefijo | Para qué | Ejemplo |
|---|---|---|
| `feat/` | Funcionalidad nueva | `feat/registrar-lotes` |
| `fix/` | Corrección de errores | `fix/login-proxy` |
| `docs/` | Documentación | `docs/plantilla-pr` |
| `test/` | Pruebas | `test/pedidos` |
| `ci/` | Pipeline y configuración | `ci/pruebas-en-pr` |

### Commits
Se usa el formato de **Conventional Commits**: `tipo: descripción en presente`.
Ejemplos: `feat: permite registrar un lote nuevo desde el panel`, `fix: corrige el estado de un lote embotellado`.

### Antes de mergear un pull request
1. `./mvnw verify` pasa sin errores y GitHub Actions está en verde.
2. La cobertura se mantiene arriba del 60 % y SonarCloud no reporta bugs ni vulnerabilidades.
3. El cambio no incluye contraseñas, tokens ni archivos `.env`.
4. Se probó en el panel con datos de prueba.
5. Se mergea con **Rebase and merge** para mantener un historial lineal.

## Registrar lotes desde el panel

Desde la sección **Lotes** del panel (`/admin`), Ruth puede:

1. **Registrar un lote nuevo**: indica la fecha de inicio, los litros y observaciones opcionales. El sistema aplica la receta estándar (8 días de fermentación y 3 de reposo) y estima las botellas con la regla real del negocio: **19 L rinden 24 botellas**.
2. **Alargar la fermentación**: cuando baja la temperatura, agrega días extra y la fecha de "listo" se recalcula sola.
3. **Embotellar**: el botón aparece solo cuando el lote está **LISTO**; se registran las botellas que realmente salieron.

### Reglas del negocio
- Los litros deben ser mayores que 0 (máximo 1000) y la fecha de inicio no puede ser futura.
- No se puede alargar ni volver a embotellar un lote que ya está embotellado.
- Solo se embotella un lote LISTO; si todavía fermenta o reposa, el sistema avisa la fecha en que estará listo.

### API
| Método | Ruta | Respuesta |
|---|---|---|
| `POST` | `/api/lotes` | `201` con el lote creado |
| `PUT` | `/api/lotes/{id}/fermentacion` | `200` con la nueva fecha de listo |
| `PUT` | `/api/lotes/{id}/embotellar` | `200` con el lote embotellado |

Todas requieren sesión de administradora y el token CSRF (`/api/csrf`, enviado en el encabezado `X-CSRF-TOKEN`). Los errores responden en JSON con un mensaje claro, por ejemplo `{"error": "Los litros deben ser mayores que 0"}` (400) o `{"error": "No existe el lote #9999"}` (404).
## Anotar pedidos y reservas

Desde la sección **Pedidos** del panel, Ruth puede:

1. **Anotar un pedido o reserva**: cliente, teléfono, canal (WhatsApp, Instagram, Facebook, Recomendación, Feria o En persona), botellas y fecha de entrega.
   - El **precio se calcula solo**: L.300 por botella, o **L.280 desde 7 botellas** (mayoreo).
   - Si el cliente ya existe, el sistema lo reconoce por el nombre (sin importar mayúsculas) y completa su teléfono y canal; si es nuevo, lo registra.
2. Ver al instante si el pedido quedó **CUBIERTO** (botellas en bodega), **RESERVADO** (sale de un lote en proceso, con la fecha en que estará disponible) o **SIN PRODUCCIÓN** (hay que iniciar un lote), respetando el **orden de llegada**.
3. **Marcar como entregado** un pedido cubierto: las botellas salen de la bodega.
4. **Escribir por WhatsApp** al cliente con un mensaje listo sobre su pedido (agrega el código 504 a los números de 8 dígitos).

### Reglas del negocio
- Solo se entrega un pedido **CUBIERTO**; no se puede entregar dos veces.
- La fecha de entrega no puede ser pasada y un pedido lleva entre 1 y 500 botellas.

### API
| Método | Ruta | Respuesta |
|---|---|---|
| `POST` | `/api/pedidos` | `201` con el pedido y su estado |
| `PUT` | `/api/pedidos/{id}/entregar` | `200` con el pedido entregado |
| `GET` | `/api/clientes` | Lista de clientes en orden alfabético |

## Pedidos de clientes desde la página pública

Los clientes pueden pedir sin iniciar sesión en **https://casa-aurora-eta.vercel.app/pedir** (enlace para Instagram, Facebook, WhatsApp Business y el código QR de ferias).

1. El cliente escribe su nombre, su WhatsApp, cuántas botellas (1 a 60), la fecha de entrega (hasta 90 días) y un comentario opcional; ve el precio en vivo (L.300, o L.280 desde 7 botellas).
2. La solicitud llega al panel como **"Por confirmar"**. **No entra a la fila de pedidos** hasta que Ruth la revisa.
3. Ruth la **acepta** (se crea el pedido con canal *Página web* y entra por orden de llegada) o la **rechaza**. También puede escribirle al cliente por WhatsApp desde la tarjeta.

### Protecciones del formulario público
| Riesgo | Protección |
|---|---|
| Pedidos falsos o de broma que quiten botellas a clientes reales | Confirmación manual de Ruth antes de entrar a la fila |
| Robots que llenan formularios | Campo trampa (*honeypot*) invisible: si llega con texto, se responde "gracias" pero no se guarda |
| Envíos masivos | Máximo **5 solicitudes por hora** por visitante (responde `429`) y **3 pendientes** por teléfono |
| Datos inválidos | Validaciones en el servidor (Bean Validation) además de las del navegador |
| Ataques desde otros sitios | Token **CSRF** obligatorio; solo `POST /api/publico/solicitudes` es público, el resto de `/api/` exige sesión |
| Exposición de datos | El cliente nunca ve la lista ni los datos de otros clientes |

### API
| Método | Ruta | Acceso |
|---|---|---|
| `POST` | `/api/publico/solicitudes` | Público (con CSRF) |
| `GET` | `/api/solicitudes` | Administradora |
| `PUT` | `/api/solicitudes/{id}/aceptar` | Administradora |
| `PUT` | `/api/solicitudes/{id}/rechazar` | Administradora |

## Anticipos, pagos y saldos

En cada pedido del panel, Ruth puede **registrar pagos** (anticipos o el pago completo) indicando el monto y la forma de pago: Efectivo, Transferencia o Depósito.

- Cada pedido muestra **"Pagado L.X · Debe L.Y"** o **"Pagado completo ✓"**.
- La tarjeta **Por cobrar** del resumen suma lo que le deben a Casa Aurora entre todos los pedidos.
- Si un pedido ya fue **entregado y todavía debe**, aparece una alerta con el saldo pendiente.

### Reglas
- Se permiten pagos parciales (anticipos); el saldo se actualiza con cada pago.
- No se puede pagar más de lo que se debe ni registrar pagos en un pedido ya pagado.
- La fecha del pago no puede ser futura ni anterior a la del pedido.

### API
| Método | Ruta | Respuesta |
|---|---|---|
| `POST` | `/api/pedidos/{id}/pagos` | `201` con la cuenta del pedido (total, pagado, saldo) |
| `GET` | `/api/pedidos/{id}/pagos` | Pagos del pedido |
| `GET` | `/api/cobros` | Total por cobrar, cuenta de cada pedido y alertas |

## Entregas del día

Arriba del panel, el recuadro **Entregas** agrupa los pedidos pendientes según su fecha de entrega:

-  **Atrasadas**: la fecha ya pasó y el pedido no se ha entregado.
-  **Hoy**: hay que entregarlos hoy.
-  **Mañana**: para ir preparándolos.

Cada entrega muestra el cliente, las botellas, si está cubierta con botellas de bodega y si el cliente **debe** algo, con los botones **Marcar entregado**, **Registrar pago** y **Escribir por WhatsApp** para avisarle que su vino va en camino.

## Corregir errores: editar, cancelar y borrar

Ruth puede corregir desde el panel lo que anotó mal:

| Acción | Dónde | Reglas |
|---|---|---|
| **Editar pedido** | Botón *Editar* en Pedidos y Entregas | Cambia botellas y fecha de entrega; el precio se recalcula (L.300, o L.280 desde 7). No se puede si ya fue entregado ni si el nuevo total queda por debajo de lo ya pagado. |
| **Cancelar pedido** | Botón *Cancelar pedido* | Sus botellas quedan libres para los siguientes de la fila. No se puede si ya fue entregado o si tiene pagos registrados. Si vino de la página `/pedir`, su solicitud queda como rechazada. |
| **Borrar lote** | Botón *Borrar lote* en Lotes | Solo para lotes registrados por error que todavía no se embotellaron. |

Endpoints: `PUT /api/pedidos/{id}`, `DELETE /api/pedidos/{id}` y `DELETE /api/lotes/{id}`.
Pruebas: `CorreccionesTest`.

## Aviso por Telegram

Cada vez que un cliente envía un pedido desde `/pedir`, a Ruth le llega un mensaje de Telegram con el cliente, las botellas, el total, la fecha de entrega, el comentario y el enlace al panel.

- **Configuración:** variables de entorno en Render, `TELEGRAM_BOT_TOKEN` (token de @BotFather) y `TELEGRAM_CHAT_ID` (chat de Ruth o de un grupo). El token nunca está en el código ni en el repositorio.
- **Si faltan las variables**, no se envía nada y la app funciona igual (así pasa en desarrollo y en las pruebas).
- **Envío asíncrono:** el cliente no espera a Telegram, y si Telegram falla la solicitud igual queda guardada.
- **¿Por qué Telegram y no correo?** Render gratis bloquea los puertos SMTP (25, 465 y 587); Telegram se usa por HTTPS, es gratis y llega al instante al celular.
- **Diseño:** `SolicitudService` depende de la interfaz `AvisoNuevasSolicitudes`, no de Telegram (principio de inversión de dependencias). Para cambiar a otro canal solo se agrega otra implementación.
- Pruebas: `AvisoTelegramTest`.