# Traceability service

Standalone recall gRPC app. It stores its own copy of animal, tray, part and product traceability data in the PostgreSQL database named `traceability`.

## Run

Create the database and tables once:

```powershell
psql -U postgres -h localhost -c "CREATE DATABASE traceability"
psql -U postgres -h localhost -d traceability -f database/schema.sql
```

Start RabbitMQ on localhost:5672, set the PostgreSQL password, and run from the repository root:

```powershell
$env:DB_PASSWORD="your postgres password"
.\mvnw.cmd -f traceability-service/pom.xml spring-boot:run
```

The service listens for gRPC on port **9090**. It consumes `animal.registered`, `tray.closed`, and `product.packed` fanout events. Event ids make redelivery safe.

The gRPC methods are `GetAnimalsByProduct(productId)` and `GetProductsByAnimal(registrationNumber)`, using the shared protobuf contract in `src/main/proto/traceability.proto`.

Run the unit tests from the repository root with `.\mvnw.cmd -f traceability-service/pom.xml test`.
