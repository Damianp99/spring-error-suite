# Spring REST Error Handler

## Introduzione
Spring REST Error Handler standardizza le risposte di errore per servizi Spring Boot 3.x usando `ProblemDetail` (RFC 9457). Fornisce payload JSON coerenti, messaggi localizzati e default sicuri, per adottare velocemente un modello di errore comune.

## Requisiti
- Java 21+
- Spring Boot 3.5.16

## Installazione
Coordinate Maven:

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
1. Aggiungi la dipendenza al tuo microservizio.
2. Non è richiesto alcun `@ControllerAdvice` manuale: la libreria auto-configura `RestExceptionHandler` e, se Spring Security e presente nel classpath, anche `SecurityExceptionHandler`.
3. Genera un errore per vedere la risposta ProblemDetail standardizzata. Controller di esempio:

```java
@RestController
@RequestMapping("/api/ordini")
class OrdiniController {

    @GetMapping("/{id}")
    Ordine getOrdine(@PathVariable String id) {
        throw new ResourceNotFoundException("Ordine %s non trovato".formatted(id));
    }
}
```

Esempio di risposta 404:

```json
{
  "type": "business.resource.not-found",
  "title": "Resource not found",
  "status": 404,
  "detail": "Ordine 42 non trovato",
  "code": "business.resource.not-found",
  "path": "/api/ordini/42",
  "timestamp": "2025-11-13T15:36:00Z"
}
```

Gli errori di validazione includono automaticamente il dettaglio dei campi:

```json
{
  "type": "validation.failed",
  "title": "Validation failed",
  "status": 400,
  "detail": "Uno o più campi non sono validi",
  "code": "validation.failed",
  "errors": [
    {
      "field": "quantita",
      "object": "OrdineRequest",
      "rejectedValue": -5,
      "message": "deve essere maggiore o uguale a 0"
    }
  ]
}
```

## Proprietà di configurazione
Prefisso: `error-handler`

- `error-handler.include-stacktrace` (default: `NEVER`)
  - Controlla l’esposizione dello stacktrace. Valori: `NEVER`, `ALWAYS`, `ON_PARAM` (aggiunge lo stacktrace solo quando la query `trace=true` è presente).
- `error-handler.message-localization` (default: `true`)
  - Abilita la risoluzione dei messaggi tramite `MessageSource` e `Accept-Language`. Imposta a `false` per usare sempre i messaggi di default.
- `error-handler.type-base-uri` (default: non impostato)
  - Se configurato, il campo `type` diventa `<base-uri>/<code>`.
- `error-handler.logging-level` (default: `OFF`)
  - Registra le eccezioni gestite a livello `OFF`, `ERROR`, `WARN` o `DEBUG`.
- `error-handler.expose-internal-detail` (default: `false`)
  - Mantiene i 500 generici privi di messaggi interni salvo abilitazione esplicita.

Per evitare fughe di informazioni, stacktrace e dettagli interni dei 500 generici sono disabilitati di default. In locale puoi impostare `include-stacktrace=ALWAYS`, mantenere `ON_PARAM` e usare `?trace=true`, oppure attivare esplicitamente `expose-internal-detail=true`.

## Mappature delle eccezioni
Il gestore produce payload ProblemDetail per le eccezioni Spring MVC e di dominio più comuni, tra cui:

- `MethodArgumentNotValidException` → 400 con `errors[]`
- `ConstraintViolationException` → 400 con `errors[]`
- `MissingServletRequestParameterException` → 400
- `MissingPathVariableException` → 400
- `MethodArgumentTypeMismatchException` → 400
- `HttpMessageNotReadableException` → 400
- `HttpMessageNotWritableException` → 500
- `HttpRequestMethodNotSupportedException` → 405
- `HttpMediaTypeNotSupportedException` → 415
- `HttpMediaTypeNotAcceptableException` → 406
- `NoHandlerFoundException` → 404
- `BusinessException` e sottoclassi → stato definito dall’eccezione (predefinito 409 se `null`) e `code` definito da `getCode()` (predefinito `business.generic`)
- `ResourceNotFoundException` → 404 con `code = "business.resource.not-found"`
- `EntityNotFoundException` (JPA) → 404 con `code = "business.resource.not-found"` e stessa shape ProblemDetail usata da `ResourceNotFoundException`
- `ConflictException` → 409 con `code = "business.conflict"`
- `UnprocessableEntityException` → 422 con `code = "business.unprocessable-entity"`
- `TooManyRequestsException` → 429 con `code = "business.too-many-requests"`
- `AuthenticationException` → 401 (quando è presente Spring Security)
- `AccessDeniedException` → 403
- Fallback per `IllegalArgumentException`, `IllegalStateException`, `NullPointerException` e qualsiasi altra `Exception` → 500

Ogni payload include un `code` stabile, un `timestamp` ISO, opzionalmente `traceId`, e il `path` della richiesta.

## Eccezioni di business personalizzate
Estendi `BusinessException` per associare sia stato HTTP sia codice applicativo stabile:

```java
public class OrdineGiaProcessatoException extends BusinessException {

    public OrdineGiaProcessatoException(String orderId) {
        super("Ordine %s gia processato".formatted(orderId));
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

Se `getCode()` non viene ridefinito, la libreria usa il fallback `business.generic`.

## Eseguire i build localmente

```bash
mvn -Dgpg.skip=true clean verify
```

## Note operative
- Nessun `application.yml` è distribuito con la libreria: le applicazioni consumatrici mantengono il pieno controllo della configurazione.
- Lo stacktrace resta disabilitato a meno che non venga esplicitamente abilitato.
- I messaggi interni per i 500 generici restano nascosti a meno che non venga impostato `error-handler.expose-internal-detail=true`.
- Il logging si appoggia a `slf4j-api`; fornisci il backend preferito (es. Logback) nell’applicazione che consuma la libreria.

## Licenza
Questo progetto è distribuito secondo i termini del file LICENSE incluso nel repository.
