# Spring REST Error Handler

## Introduccion
Spring REST Error Handler estandariza las respuestas de error para servicios Spring Boot 3.x usando `ProblemDetail` (RFC 9457). Entrega un payload JSON consistente, mensajes localizados y valores por defecto seguros para que los equipos adopten un modelo comun de errores con poco esfuerzo.

## Requisitos
- Java 21+
- Spring Boot 3.5.16

## Instalacion
Maven:

```xml
<dependency>
    <groupId>it.dlpm</groupId>
    <artifactId>spring-rest-error-handler</artifactId>
    <version>0.1.0-SNAPSHOT</version>
</dependency>
```

Gradle:

```groovy
implementation 'it.dlpm:spring-rest-error-handler:0.1.0-SNAPSHOT'
```

## Quickstart
1. Agrega la dependencia a tu microservicio.
2. No necesitas un `@ControllerAdvice` manual: la libreria auto-configura `RestExceptionHandler` y, si Spring Security esta en el classpath, tambien `SecurityExceptionHandler`.
3. Provoca un error para ver la respuesta `ProblemDetail` estandarizada. Ejemplo:

```java
@RestController
@RequestMapping("/api/pedidos")
class PedidoController {

    @GetMapping("/{id}")
    Pedido getPedido(@PathVariable String id) {
        throw new ResourceNotFoundException("Pedido %s no encontrado".formatted(id));
    }
}
```

Respuesta 404 de ejemplo:

```json
{
  "type": "business.resource.not-found",
  "title": "Resource not found",
  "status": 404,
  "detail": "Pedido 42 no encontrado",
  "code": "business.resource.not-found",
  "path": "/api/pedidos/42",
  "timestamp": "2025-11-13T15:36:00Z"
}
```

## Propiedades de configuracion
Prefijo: `error-handler`

- `error-handler.include-stacktrace` (default: `NEVER`)
  - Controla la exposicion del stacktrace. Valores: `NEVER`, `ALWAYS`, `ON_PARAM`.
- `error-handler.message-localization` (default: `true`)
  - Habilita la resolucion de mensajes mediante `MessageSource` y `Accept-Language`.
- `error-handler.type-base-uri` (default: no configurado)
  - Si se define, el campo `type` se construye como `<base-uri>/<code>`.
- `error-handler.logging-level` (default: `OFF`)
  - Registra excepciones manejadas en `OFF`, `ERROR`, `WARN` o `DEBUG`.
- `error-handler.expose-internal-detail` (default: `false`)
  - Oculta mensajes internos en respuestas 500 genericas salvo activacion explicita.

Por defecto, la libreria no expone stacktraces ni detalles internos en errores 500 genericos. Para depuracion local puedes usar `include-stacktrace=ALWAYS`, `trace=true` con `ON_PARAM`, o activar `expose-internal-detail=true`.

## Mapeo de excepciones
- `MethodArgumentNotValidException` -> 400 con `errors[]`
- `ConstraintViolationException` -> 400 con `errors[]`
- `MissingServletRequestParameterException` -> 400
- `MissingPathVariableException` -> 400
- `MethodArgumentTypeMismatchException` -> 400
- `HttpMessageNotReadableException` -> 400
- `HttpMessageNotWritableException` -> 500
- `HttpRequestMethodNotSupportedException` -> 405
- `HttpMediaTypeNotSupportedException` -> 415
- `HttpMediaTypeNotAcceptableException` -> 406
- `NoHandlerFoundException` -> 404
- `BusinessException` y subclases -> estado definido por la excepcion (409 si `null`) y `code` definido por `getCode()` (default `business.generic`)
- `ResourceNotFoundException` -> 404 con `code = "business.resource.not-found"`
- `EntityNotFoundException` (JPA) -> 404 con `code = "business.resource.not-found"` y la misma shape ProblemDetail usada por `ResourceNotFoundException`
- `ConflictException` -> 409 con `code = "business.conflict"`
- `UnprocessableEntityException` -> 422 con `code = "business.unprocessable-entity"`
- `TooManyRequestsException` -> 429 con `code = "business.too-many-requests"`
- `AuthenticationException` -> 401 si Spring Security esta presente
- `AccessDeniedException` -> 403
- `IllegalArgumentException`, `IllegalStateException`, `NullPointerException` y cualquier otra `Exception` -> 500

Cada payload incluye un `code` estable, `timestamp` en ISO, `path` de la peticion y, de forma opcional, `traceId` y `stacktrace`.

## Excepciones de negocio personalizadas
Extiende `BusinessException` para definir tanto el estado HTTP como el codigo estable:

```java
public class PedidoYaProcesadoException extends BusinessException {

    public PedidoYaProcesadoException(String pedidoId) {
        super("Pedido %s ya procesado".formatted(pedidoId));
    }

    @Override
    public HttpStatus getStatus() {
        return HttpStatus.CONFLICT;
    }

    @Override
    public String getCode() {
        return "business.order.already-processed";
    }
}
```

Si `getCode()` no se redefine, la libreria usa el fallback `business.generic`.

## Notas para produccion
- La libreria no empaqueta `application.yml`; la aplicacion consumidora mantiene el control total de la configuracion.
- Los stacktraces permanecen deshabilitados salvo habilitacion explicita.
- Los mensajes internos de errores 500 genericos permanecen ocultos salvo `error-handler.expose-internal-detail=true`.
- El logging usa `slf4j-api`; proporciona el backend que prefieras en la aplicacion consumidora.

## Build local

```bash
mvn -Dgpg.skip=true clean verify
```
