# 🚀 Order Gateway — HFT Microservice

> **Microservicio de Ingesta y Routing de Órdenes** para un Sistema de Trading de Alta Frecuencia (HFT).  
> Construido con **Java 21** y **Spring Boot 3.2 (WebFlux)** para I/O completamente non-blocking.

---

## 📋 Tabla de Contenidos

- [Descripción General](#-descripción-general)
- [Arquitectura](#-arquitectura)
- [Stack Tecnológico](#-stack-tecnológico)
- [Estructura del Proyecto](#-estructura-del-proyecto)
- [Requisitos Previos](#-requisitos-previos)
- [Instalación y Ejecución](#-instalación-y-ejecución)
- [API Reference](#-api-reference)
- [Lógica de Routing](#-lógica-de-routing)
- [Modelo de Datos (DTO)](#-modelo-de-datos-dto)
- [Integración con K6](#-integración-con-k6)
- [Logs Esperados](#-logs-esperados)
- [Próximos Pasos](#-próximos-pasos)

---

## 📖 Descripción General

El **Order Gateway** es el punto de entrada del sistema de trading. Su responsabilidad es:

1. **Ingestar** órdenes de compra/venta vía REST API (non-blocking).
2. **Validar** que el payload contenga todos los campos requeridos.
3. **Enrutar** cada orden al shard del matching engine correspondiente según la **categoría del activo**.

> ⚠️ **Estado Actual:** La conexión downstream al Matching Engine aún **no está implementada**. El routing se simula con logs en consola para validar la lógica de ingesta y decisión de routing.

---

## 🏗 Arquitectura

```
┌──────────────┐       ┌──────────────────────────────────────────────────┐
│              │       │              ORDER GATEWAY (WebFlux)             │
│   K6 Load    │ POST  │                                                  │
│   Testing    │──────▶│  OrderController ──▶ RouterService               │
│   Script     │ JSON  │       │                    │                     │
│              │       │   @Valid              switch(category)           │
└──────────────┘       │                   ┌────────┼────────┐            │
                       │                   ▼        ▼        ▼            │
                       │              VEHICLES   STOCKS  REAL_ESTATE     │
                       │              10.0.0.5   10.0.0.6  10.0.0.7      │
                       │              (log)      (log)     (log)          │
                       └──────────────────────────────────────────────────┘
```

**Flujo de una orden:**

```
HTTP Request → Netty (Non-Blocking) → OrderController → Validation (@Valid)
  → RouterService.routeOrder() → Switch por Categoría → Log Simulado
  → HTTP 200 OK + JSON Response
```

---

## 🛠 Stack Tecnológico

| Componente       | Tecnología                          | Versión  |
|------------------|-------------------------------------|----------|
| **Lenguaje**     | Java (Records, Switch Expressions)  | 21       |
| **Framework**    | Spring Boot (WebFlux)               | 3.2.2    |
| **Servidor**     | Netty (Embedded, Non-Blocking)      | —        |
| **Validación**   | Jakarta Bean Validation             | 3.0      |
| **Build Tool**   | Apache Maven                        | 3.9+     |
| **Reactive**     | Project Reactor (Mono/Flux)         | —        |

---

## 📁 Estructura del Proyecto

```
order-gateway/
├── pom.xml                                              # Maven config + dependencias
├── README.md                                            # Este archivo
└── src/
    └── main/
        ├── java/com/hft/ordergateway/
        │   ├── OrderGatewayApplication.java             # Entry point (@SpringBootApplication)
        │   ├── controller/
        │   │   └── OrderController.java                 # POST /api/v1/orders (Reactive)
        │   ├── dto/
        │   │   └── OrderRequest.java                    # Java Record — DTO inmutable
        │   ├── exception/
        │   │   └── GlobalExceptionHandler.java          # Manejo de errores de validación
        │   └── service/
        │       └── RouterService.java                   # Lógica de routing por categoría
        └── resources/
            └── application.properties                   # Puerto 8080 + config de logging
```

---

## ✅ Requisitos Previos

- **Java 21** (JDK) — [Descargar](https://adoptium.net/)
- **Apache Maven 3.9+** — [Descargar](https://maven.apache.org/download.cgi)
- **K6** (opcional, para load testing) — [Descargar](https://k6.io/docs/get-started/installation/)

Verifica tu instalación:

```bash
java -version    # → openjdk 21.x.x
mvn -version     # → Apache Maven 3.9.x
```

---

## 🚀 Instalación y Ejecución

### Opción 1: Línea de Comandos (Maven)

```bash
# Clonar / navegar al proyecto
cd order-gateway

# Compilar
mvn clean compile

# Ejecutar
mvn spring-boot:run
```

### Opción 2: IntelliJ IDEA

1. **File → Open** → Seleccionar la carpeta `order-gateway/`.
2. IntelliJ detectará el `pom.xml` y descargará dependencias automáticamente.
3. Click derecho en `OrderGatewayApplication.java` → **Run**.

### Verificar que está corriendo

```bash
curl http://localhost:8080/actuator/health
# O simplemente enviar una orden de prueba (ver sección API Reference)
```

El servidor iniciará en: `http://localhost:8080`

---

## 📡 API Reference

### `POST /api/v1/orders`

Recibe una orden de trading y la enruta al shard correspondiente.

#### Request

| Header         | Valor              |
|----------------|--------------------|
| Content-Type   | `application/json` |

**Body (JSON):**

```json
{
    "category": "STOCKS",
    "symbol": "ECOPETROL",
    "side": "BUY",
    "price": 2500,
    "quantity": 15,
    "orderType": "LIMIT",
    "timeInForce": "GTC",
    "clientOrderId": "TEST_001",
    "routingStrategy": "DISRUPTOR",
    "timestamp": 1707500000000
}
```

#### Response — `200 OK` (Orden Aceptada)

```json
{
    "status": "ACCEPTED",
    "clientOrderId": "TEST_001",
    "message": "Order routed to STOCKS engine shard"
}
```

#### Response — `400 Bad Request` (Validación Fallida)

```json
{
    "status": "REJECTED",
    "message": "Order validation failed",
    "errors": {
        "price": "price must be positive",
        "symbol": "symbol is required"
    },
    "timestamp": 1707500000000
}
```

#### Ejemplo con cURL

```bash
curl -X POST http://localhost:8080/api/v1/orders \
  -H "Content-Type: application/json" \
  -d '{
    "category": "VEHICLES",
    "symbol": "MAZDA_CX5",
    "side": "SELL",
    "price": 140000000,
    "quantity": 1,
    "orderType": "LIMIT",
    "timeInForce": "GTC",
    "clientOrderId": "MANUAL_TEST_001",
    "routingStrategy": "DISRUPTOR",
    "timestamp": 1707500000000
  }'
```

---

## 🔀 Lógica de Routing

El `RouterService` enruta órdenes usando un **switch expression** (Java 21) sobre el campo `category`:

| Categoría       | Engine Shard             | IP Simulada  | Log                                                                                      |
|-----------------|--------------------------|--------------|------------------------------------------------------------------------------------------|
| `VEHICLES`      | `VEHICLE_ENGINE_SHARD`   | `10.0.0.5`   | `[ROUTER] Dispatching Order {id} for {symbol} to VEHICLE_ENGINE_SHARD (Simulated IP: 10.0.0.5)` |
| `STOCKS`        | `STOCK_ENGINE_SHARD`     | `10.0.0.6`   | `[ROUTER] Dispatching Order {id} for {symbol} to STOCK_ENGINE_SHARD (Simulated IP: 10.0.0.6)`   |
| `REAL_ESTATE`   | `REAL_ESTATE_SHARD`      | `10.0.0.7`   | `[ROUTER] Dispatching Order {id} for {symbol} to REAL_ESTATE_SHARD (Simulated IP: 10.0.0.7)`    |
| **Otro valor**  | —                        | —            | `[ROUTER] ❌ Unknown Category '{category}' for Order {id} - Cannot route!`                |

> La comparación es **case-insensitive** (`toUpperCase()` aplicado internamente).

---

## 📦 Modelo de Datos (DTO)

`OrderRequest` es un **Java Record** inmutable con validaciones Jakarta:

| Campo             | Tipo      | Requerido | Validación                       | Ejemplo                         |
|-------------------|-----------|-----------|----------------------------------|---------------------------------|
| `category`        | `String`  | ✅         | `@NotBlank`                     | `"STOCKS"`, `"VEHICLES"`, `"REAL_ESTATE"` |
| `symbol`          | `String`  | ✅         | `@NotBlank`                     | `"ECOPETROL"`, `"MAZDA_CX5"`   |
| `side`            | `String`  | ✅         | `@NotBlank`                     | `"BUY"`, `"SELL"`              |
| `price`           | `Long`    | ✅         | `@NotNull`, `@Positive`         | `2500`, `140000000`, `450000000` |
| `quantity`        | `Integer` | ✅         | `@NotNull`, `@Positive`         | `10`, `1`, `5`                 |
| `orderType`       | `String`  | ✅         | `@NotBlank`                     | `"LIMIT"`, `"MARKET"`         |
| `timeInForce`     | `String`  | ✅         | `@NotBlank`                     | `"GTC"`, `"IOC"`              |
| `clientOrderId`   | `String`  | ✅         | `@NotBlank`                     | `"K6_AGG_1_0_1707500000000"`  |
| `routingStrategy` | `String`  | ❌         | —                               | `"DISRUPTOR"`                  |
| `timestamp`       | `Long`    | ✅         | `@NotNull`                      | `1707500000000`                |

> **¿Por qué `Long` para `price`?** Los activos de bienes raíces pueden costar hasta 450.000.000 COP, lo cual excede el rango de `Integer` (max ~2.14B). `Long` soporta hasta ~9.2 quintillones.

---

## ⚡ Integración con K6

Este microservicio está diseñado para ser el target del script K6 de load testing (`matching-engine-load-test-aggressive.js`).

### Configuración K6 Compatible

```javascript
// K6 apunta a este gateway
const BASE_URL = 'http://localhost:8080';
const ENDPOINT = '/api/v1/orders';
```

### Ejecutar el Load Test

```bash
# 1. Iniciar el Order Gateway (en una terminal)
cd order-gateway
mvn spring-boot:run

# 2. Ejecutar K6 (en otra terminal)
cd ..
k6 run matching-engine-load-test-aggressive.js
```

### Perfil de Carga Esperado

| Métrica                 | Valor Esperado     |
|-------------------------|--------------------|
| Órdenes/segundo         | ~1,300             |
| Duración                | 10 segundos        |
| Total de órdenes        | ~13,000            |
| Virtual Users (VUs)     | 13                 |
| Latencia Target (p99)   | < 200ms            |

---

## 📊 Logs Esperados

Al ejecutar el gateway y enviar órdenes, verás en la consola:

```
2026-02-12 21:50:01.123 [reactor-http-nio-1] INFO  RouterService -
  [ROUTER] Dispatching Order K6_AGG_1_0_1707500001 for ECOPETROL to STOCK_ENGINE_SHARD (Simulated IP: 10.0.0.6)

2026-02-12 21:50:01.125 [reactor-http-nio-2] INFO  RouterService -
  [ROUTER] Dispatching Order K6_AGG_2_1_1707500002 for MAZDA_CX5 to VEHICLE_ENGINE_SHARD (Simulated IP: 10.0.0.5)

2026-02-12 21:50:01.127 [reactor-http-nio-3] INFO  RouterService -
  [ROUTER] Dispatching Order K6_AGG_3_2_1707500003 for APTO_CHAPINERO to REAL_ESTATE_SHARD (Simulated IP: 10.0.0.7)
```

> Los logs del `OrderController` (nivel `DEBUG`) muestran cada orden recibida con todos sus campos.

---

## 🗺 Próximos Pasos

Una vez validada la lógica de ingesta y routing con K6, las siguientes iteraciones incluyen:

| Fase | Descripción                                                   | Estado       |
|------|---------------------------------------------------------------|--------------|
| 1    | ✅ Order Gateway — Ingesta + Routing simulado (logs)          | **Actual**   |
| 2    | 🔲 Conexión real al Matching Engine vía TCP/gRPC              | Pendiente    |
| 3    | 🔲 LMAX Disruptor como Ring Buffer entre Gateway y Engine     | Pendiente    |
| 4    | 🔲 Métricas con Micrometer + Prometheus                       | Pendiente    |
| 5    | 🔲 Circuit Breaker (Resilience4j) para tolerancia a fallos    | Pendiente    |
| 6    | 🔲 Rate Limiting por cliente                                  | Pendiente    |
| 7    | 🔲 Dockerización + Docker Compose multi-shard                 | Pendiente    |

---

## 📝 Notas Técnicas

- **¿Por qué WebFlux y no Spring MVC?** WebFlux usa Netty con un modelo non-blocking basado en event loops, ideal para manejar miles de conexiones concurrentes con pocos threads. Perfecto para un gateway HFT.
- **¿Por qué Java Record?** Los Records de Java 21 generan automáticamente `equals()`, `hashCode()`, `toString()`, y son inmutables por diseño. Ideales para DTOs en sistemas de alta concurrencia.
- **¿Por qué `Mono<OrderRequest>` en el controller?** Recibir el body como `Mono` permite que la deserialización del JSON sea non-blocking, evitando bloquear el event loop de Netty.

---

*Built for speed. Designed for scale.* ⚡
