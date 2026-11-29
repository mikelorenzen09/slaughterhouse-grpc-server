# Station 3 - Packing

Station 3 packs the parts from Station 2's closed trays into products. There are two kinds:

- `SAME_TYPE`: a package with one or more parts of the same type, for example LEG, for supermarkets
- `HALF_ANIMAL`: exactly one part of each type in the half-animal recipe, the parts can come from different animals

Every product keeps a reference to the parts it holds, and every part keeps its tray and its animal's
registration number, so a product can be traced back to trays and animals for a recall.

It is its own Spring Boot app with its own database. It doesn't call Station 1 or Station 2.

## How it works

1. **Receive.** Station 2 sends a `TrayClosed` message on RabbitMQ (exchange `tray.closed`).
   Station 3 reads it from the queue `packing.tray-closed` and saves the tray and its parts in the
   `station3` database. A tray it already has is ignored, so a message sent twice does no harm.
2. **Pack.** A worker sends `POST /api/v1/products` with the product type and the ids of the parts
   they packed. The service checks the rules, saves the product with `published = false` and marks the
   parts as used. Nothing goes over the network here.
3. **Send later.** Every 5 sec (`station3.publish.delay`) `ProductEventPublisher` sends the products
   that are not published yet to the exchange `product.packed` and sets `published = true`. If
   RabbitMQ can't be reached it logs a warning and tries again next time.

So packing never stops because the network is down. While RabbitMQ is down, new trays wait in the
durable queue and products wait in the database.

## How to run

You need JDK 25 and PostgreSQL. RabbitMQ is optional.

1. Create the database and the tables (only the first time):

```powershell
psql -U postgres -h localhost -c "CREATE DATABASE station3"
psql -U postgres -h localhost -d station3 -f database/schema.sql
```

2. Set the database password and start the app from the `station3-packing` folder:

```powershell
$env:DB_PASSWORD="your postgres password"
.\mvnw.cmd spring-boot:run
```

The app runs on **http://localhost:8083**. Swagger UI is on http://localhost:8083/swagger-ui.html

Without RabbitMQ the app still starts and works; it logs connection warnings. Trays can then be
added by hand with `POST /api/v1/trays`. To try the whole flow with RabbitMQ:

```powershell
docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:4-management
```

The half-animal recipe is set in `application.properties`:

```properties
station3.half-animal.parts=LEG,SHOULDER,LOIN,BELLY,RIB
```

## Endpoints

Base url: `http://localhost:8083/api/v1`

| Method | Url | What it does | Status codes |
|---|---|---|---|
| POST | `/trays` | add a closed tray by hand, same body as the `TrayClosed` message | 201 new, 200 already received, 400 |
| GET | `/trays` | all received trays | 200 |
| GET | `/trays/{id}` | one tray, with how many parts are still free | 200, 404 |
| GET | `/parts/available?partType=LEG` | parts not packed yet, `partType` is optional | 200 |
| POST | `/products` | pack a product | 201, 400, 404, 409 |
| GET | `/products` | all products | 200 |
| GET | `/products/{id}` | one product with its trays, animals and parts | 200, 404 |
| GET | `/products/animal/{registrationNumber}` | all products with a part from this animal (recall) | 200 |

When the request is wrong:
- 400: unknown product type, empty or repeated part ids, mixed types in a `SAME_TYPE` product, a
  half animal that doesn't match the recipe, or a tray message with missing fields
- 404: a part id that Station 3 hasn't received
- 409: a part that is already in another product

### Examples

Add a tray by hand:

```
POST /api/v1/trays
{
  "trayId": 1,
  "partType": "LEG",
  "maxCapacityKg": 20,
  "parts": [
    { "partId": 1, "animalRegistrationNumber": "DK-1001", "weightKg": 9.5 },
    { "partId": 2, "animalRegistrationNumber": "DK-1002", "weightKg": 8.25 }
  ]
}
```

Pack a LEG package:

```
POST /api/v1/products
{
  "productType": "SAME_TYPE",
  "partIds": [1, 2]
}
```

```
201 Created
Location: http://localhost:8083/api/v1/products/1
{"productId":1,"productType":"SAME_TYPE","name":"LEG package","packagedDate":"2026-11-29",
 "totalWeightKg":17.75,"trayIds":[1],"animalRegistrationNumbers":["DK-1001","DK-1002"],"parts":[...]}
```

Pack a half animal (`name` is optional):

```
POST /api/v1/products
{
  "productType": "HALF_ANIMAL",
  "name": "Half pig",
  "partIds": [11, 21, 31, 41, 51]
}
```

### The ProductPacked message

Exchange `product.packed` (fanout) to the queue `traceability.product-packed`. The body is JSON:

```json
{
  "productId": 2,
  "productType": "HALF_ANIMAL",
  "name": "Half pig",
  "packagedDate": "2026-11-29",
  "trayIds": [10, 20],
  "parts": [
    { "partId": 11, "trayId": 10, "animalRegistrationNumber": "DK-1001", "partType": "LEG", "weightKg": 9 }
  ]
}
```

A product can be sent twice in a rare case (sent ok but the db update after failed), so whoever reads
the queue should ignore a productId it already has.

## Architecture

### C1 - System context

```mermaid
flowchart TB
    worker1[Registration worker]
    worker2[Cutting worker]
    worker3[Packing worker]
    authority[Food authority / shop<br/>outside the slaughterhouse]
    system[Slaughterhouse system<br/>register, cut, pack, recall]

    worker1 -->|registers animals| system
    worker2 -->|registers parts and trays| system
    worker3 -->|packs products| system
    authority -->|asks for a recall| system
```

### C2 - Containers

```mermaid
flowchart LR
    w3[Packing worker<br/>Postman / curl]
    s2[Station 2 Cutting<br/>REST :8082]
    s3[Station 3 Packing<br/>REST :8083]
    root[Station 1 Registration<br/>REST :8080]
    mq[(RabbitMQ)]
    db2[(station2 DB)]
    db3[(station3 DB)]
    db1[(slaughterhouse DB)]

    s2 --> db2
    s2 -->|TrayClosed| mq
    mq -->|packing.tray-closed| s3
    w3 -->|HTTP JSON| s3
    s3 --> db3
    s3 -->|ProductPacked| mq
    mq -->|traceability queues| recall
    recall[Traceability gRPC :9090] --> dbt[(traceability DB)]
    root --> db1
```

The traceability app consumes animal, tray and product messages and serves recall lookups on gRPC port 9090.

### C3 - Components of Station 3

```mermaid
flowchart TB
    client[REST client]
    mqIn[(RabbitMQ<br/>packing.tray-closed)]
    mqOut[(RabbitMQ<br/>product.packed)]

    subgraph s3[Station 3 Packing]
        tc[TrayController]
        pac[PartController]
        prc[ProductController]
        lis[TrayClosedListener]
        svc[PackingService<br/>PackingServiceImpl]
        tr[TrayRepository]
        pr[PartRepository]
        prr[ProductRepository]
        pub[ProductEventPublisher<br/>scheduled]
        cfg[MessagingConfig]
    end

    db[(station3 DB<br/>tray, part, product)]

    client --> tc
    client --> pac
    client --> prc
    mqIn --> lis
    tc --> svc
    pac --> svc
    prc --> svc
    lis --> svc
    svc --> tr
    svc --> pr
    svc --> prr
    tr --> db
    pr --> db
    prr --> db
    pub -->|not published| prr
    pub -->|ProductPackedEvent| mqOut
    cfg -.->|exchanges, queues| mqIn
```

Same layers as the other stations: controller -> service (interface + impl) -> repository -> PostgreSQL.

Some choices:
- Trays and parts keep Station 2's ids, so the same tray can't be stored twice.
- Station 3 has its own copy of `TrayClosedEvent`. Only the JSON has to match Station 2's, not the
  Java class.
- A message with bad data is dropped instead of being retried forever. Other errors (like the database
  being down) are retried.

## Tests

From the `station3-packing` folder:

```powershell
.\mvnw.cmd test
```

| Test class | What it tests |
|---|---|
| `PackingServiceTests` | receiving trays and the packing rules with Mockito (mixed types, half animal recipe, unknown and already packed parts) |
| `PackingControllerTests` | the endpoints and status codes with MockMvc and a mocked service |
| `ProductEventPublisherTests` | packed products get sent and marked, and nothing is lost when RabbitMQ is down |
| `TrayClosedListenerTests` | the listener, dropping bad messages, and that Station 2's JSON becomes Station 3's event |

There is also a Postman collection in `postman/collections/product-packing` in the repo root. Start the
app and run the collection, it uses `base_url` `http://localhost:8083`. RabbitMQ doesn't have to run.
