## Flash Sale System - High Availability & Scalabilit
A high-performance Flash Sale system designed to handle massive traffic spikes (High Traffic) leveraging Event-Driven Architecture and Cache-Aside strategies. The system ensures data consistency, prevents duplicate purchases (Idempotency), and protects the primary Database (MySQL) using Redis and Kafka as buffering layers.

### 🏗 Tech Stack & Architecture
* **Language**: Java 17 (Spring Boot 3.x).
* **Database**: MySQL 8.0 (Utilizing Table Partitioning by sale_date to optimize storage and historical data queries).
* **Caching & Concurrency**: Redis + Lua Scripts (Ensures Atomic inventory decrement, effectively preventing Overselling).
* **Message Broker**: Apache Kafka (Asynchronous order processing to offload Web Server resources).
* **Virtualization**: Docker & Docker Compose.
* **Build Tool**: Maven 3.8+

### 🚀 Execution Steps
**1. Start Infrastructure:**
> Bash

``` docker-compose up -d ```

**2. Build Application:**
> Bash

> mvn clean install

**3. Initialize Database:**
Execute the SQL script to create structures and seed data:
> resources/sql/init.sql

**4. Run with Feature Profiles (Multi-instance configuration):**
Configure the following in ***application.yml*** to scale specific components:

> YAML
``` app:
   features:
      preloader: true   # Sync data from DB to Redis on startup (Enabled for 1 instance only)
      consumer: false    # Enable Kafka message listener
      scheduler: true    # Runs cleanup/sync tasks every 3 mins (Enabled for 1 instance only)
```

### 🔑 Core APIs
### 1. User Registration
   Registers a new user. Default balance is set to 5000.

* Endpoint: POST /api/v1/auth/register

> Bash
``` curl --location 'http://localhost:8080/api/v1/auth/register' \
--header 'Content-Type: application/json' \
--data '{
"identity": "0902345679",
"password": "pass1234"
}'
```
### 2. User Login
   Authenticates user and returns a JWT Token.

* Endpoint: POST /api/v1/auth/login

> Bash
``` curl --location 'http://localhost:8080/api/v1/auth/login' \
--header 'Content-Type: application/json' \
--data '{
"identity": "0902345679",
"password": "pass1234"
}'
```
### 3. Flash Sale Purchase
   Submits a purchase request for a specific product.

* Endpoint: POST /api/v1/flash-sale/purchase

> Bash
```curl --location 'http://localhost:8080/api/v1/flash-sale/purchase' \
--header 'Content-Type: application/json' \
--header 'Authorization: Bearer YOUR_JWT_TOKEN' \
--data '{
"productId": 1
}'
```
 
### 💡 Implementation Highlights
* Atomic Inventory: Using Lua scripts to ensure "check-and-decrement" is an indivisible operation in Redis.
* Database Protection: MySQL is never hit directly during peak traffic; all valid orders are queued in Kafka and processed at a steady pace.
* Distributed System Ready: The feature-toggle configuration allows running separate instances for API, Consumer, and Background Tasks.
