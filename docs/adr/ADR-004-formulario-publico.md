# ADR-004: Formulario público de pedidos con confirmación manual

- **Estado:** Aceptado
- **Fecha:** 2026-12-05
- **Autora:** Alejandra Bueso

## Contexto

Los pedidos le llegan a Ruth por WhatsApp, Instagram, Facebook, recomendaciones y ferias, y su mayor problema es olvidar anotarlos. Se propuso que los clientes registren su propio pedido en una página pública.

Es la primera parte del sistema que **escribe en la base de datos sin iniciar sesión**. Cualquier persona o robot de internet puede usarla, y la fila de pedidos asigna botellas **por orden de llegada**: un pedido falso podría dejar sin vino a clientes reales.

Opciones evaluadas:
- **Pedido directo a la fila:** simple, pero expuesto a spam y bromas que alteran la asignación de botellas.
- **Solo un botón "Pedir por WhatsApp":** sin riesgo, pero Ruth sigue anotando todo a mano.
- **Solicitud con confirmación manual:** el cliente registra su pedido y Ruth lo acepta o rechaza.

## Decisión

Usar **solicitudes con confirmación manual** (tabla `solicitud_pedido`, estados `POR_CONFIRMAR`, `ACEPTADA`, `RECHAZADA`), con defensa en capas:
- Solo `POST /api/publico/solicitudes` es público; ver, aceptar y rechazar exige sesión de administradora.
- Token CSRF obligatorio, validaciones en el servidor y límites estrictos (1 a 60 botellas, hasta 90 días).
- Campo trampa (*honeypot*) contra robots, sin CAPTCHA, para no complicar a los clientes en el celular.
- Límite de 5 solicitudes por hora por visitante (`429 Too Many Requests`) y 3 pendientes por teléfono.

## Consecuencias

### Positivas
- Los clientes piden solos, a cualquier hora, y el pedido no se olvida.
- Ningún pedido falso altera la fila: solo Ruth decide qué entra.
- Ruth conserva el control y puede escribir al cliente por WhatsApp antes de aceptar.

### Negativas
- Ruth tiene que revisar las solicitudes; el cliente no recibe confirmación inmediata.
- El límite por visitante vive en memoria: se reinicia si Render se reinicia y no sirve con varias instancias.
- La IP del visitante viene de los encabezados del proxy (Vercel/Render); detrás de una misma red (por ejemplo, un café) varios clientes comparten el límite.

### Seguimiento
- Si el spam aumenta, agregar CAPTCHA o verificación del teléfono por WhatsApp.
- Avisar a Ruth (correo o notificación) cuando llegue una solicitud nueva.