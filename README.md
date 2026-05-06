## Flash Sale System - High Availability & Scalability
A high-performance Flash Sale system designed to handle massive traffic spikes (High Traffic) leveraging Event-Driven Architecture and Cache-Aside strategies. The system ensures data consistency, prevents duplicate purchases (Idempotency), and protects the primary Database (MySQL) using Redis and Kafka as buffering layers.

### 🏗 Tech Stack & Architecture
* **Language**: Java 17 (Spring Boot 3.x).
* **Database**: MySQL 8.0 (Utilizing Table Partitioning by sale_date to optimize storage and historical data queries).
* **Caching & Concurrency**: Redis + Lua Scripts (Ensures Atomic inventory decrement, effectively preventing Overselling).
* **Message Broker**: Apache Kafka (Asynchronous order processing to offload Web Server resources).
* **Virtualization**: Docker & Docker Compose.
* **Build Tool**: Gradle 8.x

***

### 🚀 Execution Steps
**1. Infrastructure Setup:**
The project requires MySQL, Redis, and Kafka. You can spin up all required services instantly using Docker:
> docker-compose up -d

*Note: Ensure Docker Desktop is running before executing the command.*

**2. Build & Execution**
This project uses the Gradle Wrapper, so you don't need to have Gradle installed globally on your machine.
| Platform | Build (Create JAR) | Run (Hot Start) |
| :--- | :--- | :--- |
| **macOS / Linux** | `./gradlew clean build -x test` | `./gradlew bootRun` |
| **Windows** | `gradlew.bat clean build -x test` | `gradlew.bat bootRun` |

**3. Running the Artifact**
If you prefer to run the compiled .jar file directly after building:
> java -jar build/libs/flashsaledemo-0.0.1-SNAPSHOT.jar

*Note: Verify the filename in build/libs/ as the version number might differ based on your build.gradle configuration.*

**4. Initialize Database:**
Execute the SQL script to create structures and seed data:
> resources/sql/init.sql

**5. Run with Feature Profiles (Multi-instance configuration):**
Configure the following in ***application.yml*** to scale specific components:

``` app:
   features:
      preloader: true   # Sync data from DB to Redis on startup (Enabled for 1 instance only)
      consumer: false    # Enable Kafka message listener
      scheduler: true    # Runs cleanup/sync tasks every 3 mins (Enabled for 1 instance only)
```

***

### 🔑 Core APIs
### 1. User Registration
   Registers a new user. Default balance is set to 5000.

* Endpoint: POST /api/v1/auth/register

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