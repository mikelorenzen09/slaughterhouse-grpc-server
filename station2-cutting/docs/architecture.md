# Station 2 - architecture

The C4 views for the cutting station. C1 and C2 show where Station 2 sits in the whole
slaughterhouse system, C3 shows what is inside Station 2.

Station 1 (registration), Station 2 (cutting), Station 3 (packing), and the traceability gRPC service run as separate apps with separate databases.

## C1 - System context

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

## C2 - Containers

Station 2 is its own app with its own database. It doesn't call the other stations,
it only sends a message when a tray is closed.

```mermaid
flowchart LR
    w2[Cutting worker<br/>Postman / curl]
    authority[Recall client<br/>outside]

    root[Station 1 Registration<br/>REST :8080]
    s2[Station 2 Cutting<br/>Spring Boot REST :8082]
    s3[Station 3 Packing<br/>REST :8083]
    mq[(RabbitMQ<br/>tray.closed exchange)]

    db1[(slaughterhouse DB)]
    trace[Traceability<br/>gRPC :9090]
    dbt[(traceability DB)]
    db2[(station2 DB)]

    root --> db1
    trace --> dbt
    authority -->|gRPC| trace
    w2 -->|HTTP JSON| s2
    s2 --> db2
    s2 -->|TrayClosed| mq
    mq -.->|packing.tray-closed| s3
    mq -->|traceability.tray-closed| trace
    mq -->|traceability.product-packed| trace
    root -->|animal.registered| mq
```

RabbitMQ fanout events let traceability build a local copy of animals, trays, parts and products.

## C3 - Components of Station 2

```mermaid
flowchart TB
    client[REST client]

    subgraph s2[Station 2 Cutting]
        tc[TrayController]
        pc[PartController]
        svc[CuttingService<br/>CuttingServiceImpl]
        tr[TrayRepository]
        pr[PartRepository]
        pub[TrayEventPublisher<br/>scheduled]
        cfg[MessagingConfig]
    end

    db[(station2 DB<br/>tray, part)]
    mq[(RabbitMQ)]

    client --> tc
    client --> pc
    tc --> svc
    pc --> svc
    svc --> tr
    svc --> pr
    tr --> db
    pr --> db
    pub -->|closed, not published| tr
    pub -->|TrayClosedEvent| mq
    cfg -.->|exchange, queues| mq
```

How a tray goes through it:

1. `POST /trays` - the controller calls the service, it saves an open tray.
2. `POST /parts` - the service locks the tray, checks type, closed and weight, saves the part
   and adds the weight to the tray.
3. `POST /trays/{id}/close` - the service sets `closed = true`. Nothing is sent yet.
4. Every 5 sec `TrayEventPublisher` looks for closed trays with `published = false`, sends a
   `TrayClosedEvent` and sets `published = true`. If RabbitMQ is down it tries again later.
