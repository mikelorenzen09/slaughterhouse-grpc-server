# Station 2 - Cutting

Station 2 is where the animals from Station 1 get cut into parts. Every part is weighed and saved
with the registration number of the animal it came from, then it goes into a tray.

Rules for the trays:
- a tray only holds one type of part (for example LEG or RIB)
- a tray has a max weight and we can't go over it
- when the tray is done it gets closed and after that nothing more can go in it

When a tray is closed, Station 2 sends a `TrayClosed` message on RabbitMQ so Station 3 (packing)
and the recall/traceability side know which parts and animals are in that tray.

It is its own Spring Boot app with its own database, so it doesn't need Station 1 or Station 3
to be running. See [docs/architecture.md](docs/architecture.md) for the C1/C2/C3 diagrams.

## How to run

You need JDK 25 and PostgreSQL. RabbitMQ is optional (see below).

1. Create the database and the tables (only the first time):

```powershell
psql -U postgres -h localhost -c "CREATE DATABASE station2"
psql -U postgres -h localhost -d station2 -f database/schema.sql
```

2. Set the database password (it is not in the code on purpose) and start the app from the
   `station2-cutting` folder:

```powershell
$env:DB_PASSWORD="your postgres password"
.\mvnw.cmd spring-boot:run
```

`DB_USERNAME` can be set too, it uses `postgres` if you don't.

The app runs on **http://localhost:8082**. Swagger UI is on http://localhost:8082/swagger-ui.html

### RabbitMQ

The app expects RabbitMQ on `localhost:5672` (guest/guest), but it starts and works fine without it.
Closing a tray only saves `closed = true, published = false` in the station2 database. A scheduled
job (every 5 sec, `station2.publish.delay`) picks up the closed trays that are not sent yet and
sends them. If RabbitMQ can't be reached it just logs a warning and tries again next time.
So the cutting never stops because the network is down, the messages just go out later.

If you want to try it with RabbitMQ, the easiest is docker:

```powershell
docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:4-management
```

## Endpoints

Base url: `http://localhost:8082/api/v1`

| Method | Url | What it does | Status codes |
|---|---|---|---|
| POST | `/trays` | open a new tray | 201, 400 |
| GET | `/trays` | all trays | 200 |
| GET | `/trays/{id}` | one tray | 200, 404 |
| GET | `/trays/{id}/parts` | parts in a tray | 200, 404 |
| POST | `/trays/{id}/close` | close a tray | 200, 404, 409 |
| POST | `/parts` | register a part into a tray | 201, 400, 404, 409 |
| GET | `/parts/{id}` | one part | 200, 404 |
| GET | `/parts/animal/{registrationNumber}` | all parts from one animal (for recall) | 200 |

When the request is wrong:
- 400: missing or blank fields, weight or capacity 0 or less, or the part type doesn't match the tray
- 404: the tray or part doesn't exist
- 409: the tray is closed, the part would make the tray too heavy, or you close an empty / already closed tray

Part types are saved in upper case, so `leg` and `LEG` are the same.

### Examples

Open a tray:

```
POST /api/v1/trays
{
  "partType": "LEG",
  "maxCapacityKg": 20
}
```

```
201 Created
Location: http://localhost:8082/api/v1/trays/1
{"trayId":1,"partType":"LEG","maxCapacityKg":20,"currentWeightKg":0,"closed":false}
```

Register a part:

```
POST /api/v1/parts
{
  "animalRegistrationNumber": "DK-1001",
  "partType": "LEG",
  "weightKg": 12.5,
  "trayId": 1
}
```

```
201 Created
Location: http://localhost:8082/api/v1/parts/1
{"partId":1,"animalRegistrationNumber":"DK-1001","partType":"LEG","weightKg":12.5,"trayId":1}
```

Close the tray:

```
POST /api/v1/trays/1/close
```

```
200 OK
{"trayId":1,"partType":"LEG","maxCapacityKg":20,"currentWeightKg":12.5,"closed":true}
```

Same with curl:

```
curl -X POST http://localhost:8082/api/v1/trays -H "Content-Type: application/json" -d "{\"partType\":\"LEG\",\"maxCapacityKg\":20}"
curl -X POST http://localhost:8082/api/v1/parts -H "Content-Type: application/json" -d "{\"animalRegistrationNumber\":\"DK-1001\",\"partType\":\"LEG\",\"weightKg\":12.5,\"trayId\":1}"
curl -X POST http://localhost:8082/api/v1/trays/1/close
curl http://localhost:8082/api/v1/parts/animal/DK-1001
```

### The TrayClosed message

Exchange `tray.closed` (fanout). It goes to the queues `packing.tray-closed` (Station 3) and
`traceability.tray-closed` (recall). The body is JSON:

```json
{
  "trayId": 1,
  "partType": "LEG",
  "maxCapacityKg": 20,
  "parts": [
    { "partId": 1, "animalRegistrationNumber": "DK-1001", "weightKg": 12.5 }
  ]
}
```

A tray can be sent twice in a rare case (sent ok but the db update after failed), so whoever
reads the queue should ignore a trayId it already has.

## How it is built

Same layers as in class: controller -> service (interface + impl) -> repository -> PostgreSQL.

- `controller` - `TrayController` and `PartController`, the REST endpoints
- `service` - `CuttingService` / `CuttingServiceImpl`, all the tray rules are here
- `repository` - Spring Data JPA repositories for `Tray` and `Part`
- `model` - the JPA entities
- `dto` - `TrayDTO` and `PartDTO` records that the REST api sends and receives
- `messaging` - RabbitMQ setup, the `TrayClosedEvent` and the job that sends it

Some choices:
- A part only stores the animal registration number, there is no foreign key to Station 1's
  database. Station 2 has its own database and doesn't call Station 1, so it can keep working alone.
- When a part is registered the tray row is locked (`PESSIMISTIC_WRITE`), so two parts at the
  same time can't overfill a tray. The database also has a CHECK so the weight can't go over max.
- Weights are `BigDecimal` like in Station 1.

## Tests

From the `station2-cutting` folder:

```powershell
.\mvnw.cmd test
```

| Test class | What it tests |
|---|---|
| `CuttingServiceTests` | the tray rules with Mockito (wrong type, too heavy, closed tray, exact max, close empty tray...) |
| `CuttingControllerTests` | the endpoints and status codes with MockMvc and a mocked service |
| `TrayEventPublisherTests` | closed trays get sent and marked, and nothing is lost when RabbitMQ is down |
| `CuttingIntegrationTests` | the whole flow over HTTP against the real station2 database, with RabbitMQ turned off |

`CuttingIntegrationTests` is skipped unless you point it to a database. It deletes what it
creates after itself.

```powershell
$env:DB_PASSWORD="your postgres password"
$env:STATION2_TEST_DATABASE_URL="jdbc:postgresql://localhost:5432/station2"
.\mvnw.cmd test
```

Last run: 21 tests, 0 failures (with the database test on).

There is also a Postman collection in `postman/collections/tray-cutting` in the repo root
(same format as the Station 1 one). Start the app and run the collection, it uses `base_url`
`http://localhost:8082`.
