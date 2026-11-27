# ms-digitalfix-notify

**Proyecto:** DigitalFix - Gestion de ordenes de trabajo para una red de 20 empresas de mantenimiento electrico
**Componente:** Microservicio de notificaciones
**Asignatura:** DSY1107 Desarrollo Cloud Native I - Duoc UC

## Descripcion

Consume los eventos de orden que publica `ms-digitalfix-workorders` y genera
**avisos de cambio de estado** al cliente y el **ticket de despacho** al tecnico.
Tambien avisa al supervisor cuando report detecta una orden atrasada o sin
tecnico (alertas de SLA por Kafka).

## Tecnologias

Java 21, Spring Boot 3.3.5, Spring AMQP (RabbitMQ), Spring for Apache Kafka, Actuator.

## Variables de entorno

| Variable | Defecto | Uso |
|---|---|---|
| `RABBITMQ_HOST` | `localhost` | Host de RabbitMQ |
| `RABBITMQ_PORT` | `5672` | Puerto de RabbitMQ |
| `RABBITMQ_USER` | `guest` | Usuario |
| `RABBITMQ_PASSWORD` | `guest` | Clave |
| `PUERTO` | `8084` | Puerto HTTP del servicio |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Brokers de Kafka |
| `KAFKA_HABILITADO` | `true` | `false` para trabajar sin Kafka |

## Mensajeria (RabbitMQ)

Nombres en `application.yml` (`amqp.*`); beans en `config/RabbitMQConfig` (ordenes) y
`config/StockRabbitConfig` (stock); consumidores agrupados por dominio en `mensajeria`.

| Dominio | Exchange | Routing key | Cola | DLQ | Consumidor |
|---|---|---|---|---|---|
| Ordenes | `ordenes.negocio.exchange` (topic) | `ordenes.eventos.*` | `ordenes.avisos.queue` | `ordenes.avisos.dlq` | `mensajeria.ordenes.AvisoEventoConsumer` |
| Stock | `catalogo.stock.exchange` (direct) | `stock.bajo-minimo` | `notify.stock.queue` | `notify.stock.dlq` | `mensajeria.stock.StockAlertaConsumer` |

Cada evento de orden genera el aviso al cliente (con el comentario del cambio, si
lo hubo) y, si es una asignacion, el ticket de despacho al tecnico. Una
reasignacion (con el tecnico anterior en camino o despues de que liberara la
orden) emite un ticket nuevo para el tecnico que la recibe. Si el tecnico libera
la orden, el cliente sabe que se le asignara otro, sin el motivo, que es interno.

| Situacion | Decision (`mensajeria.ProcesadorDeMensajes`) |
|---|---|
| Procesado | `ACK` |
| Mensaje invalido (JSON ilegible o sin orden, tipo o empresa) | `NACK` sin reencolar: a la DLQ de inmediato |
| Falla transitoria (red, servicio externo) | Hasta `amqp.reintentos.maximo` intentos (1 s, 2 s, 4 s...), luego a la DLQ |
| Otro error | `NACK` a la DLQ sin reintentar |

## Streaming (Kafka)

| Topico | Grupo | Consumidor | Dead letter topic |
|---|---|---|---|
| `digitalfix.sla.alertas` | `notify-avisos-sla` | `mensajeria.sla.AlertaSlaListener` | `digitalfix.sla.alertas.DLT` |

- Todas las instancias de notify comparten el grupo: cada alerta la procesa una
  sola y el supervisor recibe un aviso, no uno por instancia.
- El valor llega como texto (`StringDeserializer`) y se convierte en el listener;
  un JSON roto o una alerta sin orden, empresa o tipo es `MensajeInvalido` y va al
  .DLT sin reintentar. Otra falla: 3 reintentos (1 s, 2 s, 4 s) y luego al .DLT
  (`config/KafkaNotifyConfig`).
- El aviso (`service.AvisoSlaService`) es idempotente: una alerta repetida no se
  avisa dos veces. Tambien se avisa cuando la alerta se resuelve.

## API

| Ruta | Que devuelve |
|---|---|
| `GET /api/avisos` | Avisos de orden de la empresa (`X-Company-Id`) |
| `GET /api/avisos/stock` | Alertas de stock de la empresa |
| `GET /api/avisos/despachos` | Tickets de despacho emitidos a los tecnicos |
| `GET /api/avisos/sla` | Avisos al supervisor por alertas de SLA (activas y resueltas) |
| `GET /actuator/health` | Estado del servicio |

## Integrantes

| Integrante | GitHub |
|---|---|
| Kevin Rojas | @khrojasdev |
| Christopher Perez | @ChrisPerezV |
| Diego Lopez | @DiegoLopez-f |
