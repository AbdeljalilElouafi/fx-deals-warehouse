# FX Deals Warehouse

`fx-deals-warehouse`

---

## Tech Stack

* **Framework:** Spring Boot 3 (Java 17)
* **Database:** PostgreSQL
* **Data Access:** Spring Data JPA
* **Deployment:** Docker & Docker Compose
* **Build:** Apache Maven
* **Utilities:**
    * Lombok (for boilerplate reduction)
    * MapStruct (for DTO mapping)
    * Jakarta Validation (for bean validation)
* **Testing:**
    * JUnit 5 & Mockito (Unit Tests)
    * Testcontainers (Integration Tests)
* **API Docs:** SpringDoc OpenAPI (Swagger UI)

---

## Core Features

* **Batch Deal Import:** Accepts a JSON array of FX deals via a single REST endpoint.
* **Robust Validation:** Validates each deal for required fields, correct formats (ISO codes), and positive amounts.
* **Atomic Per-Deal Transactions:** If one deal in a batch fails (e.g., duplicate ID, invalid data), it is skipped, and an error is logged. **Valid deals are still saved.** The overall batch *does not* roll back.
* **Duplicate Prevention:** Uses database-level unique constraints on `dealUniqueId` to prevent duplicate entries.
* **Detailed Import Summary:** The API returns a JSON report detailing how many deals were imported, how many were skipped, and a list of specific errors for each failed deal.
* **API Documentation:** Includes Swagger UI for live API testing and documentation.

---

##  Architecture

The application follows a clean, service-oriented architecture. To meet the "no rollback on error" requirement, the import logic uses two services:

1.  **`FxDealService`**: The main (non-transactional) service that iterates through the batch, performs programmatic validation using `jakarta.validation.Validator`, and orchestrates the import.
2.  **`FxDealTransactionService`**: An "inner" service whose `saveDeal()` method is marked with `@Transactional(propagation = Propagation.REQUIRES_NEW)`. This ensures each deal is saved in its own, isolated transaction. A failure in one transaction (like a `DataIntegrityViolationException`) does not affect any other.

---

## Getting Started

### Prerequisites

* Java 17 (or newer) JDK
* Apache Maven
* Docker and Docker Compose

### 1. Running with Docker Compose (Recommended)

This is the simplest and most reliable way to run the entire stack (application + database).

1.  Ensure Docker Desktop is running.
2.  Open a terminal in the project root.
3.  Run the following `make` command:

    ```bash
    make run
    ```

This command will:
* Build the application JAR (`make build`).
* Build the Docker image.
* Start the `fx-deals-app` and `postgres` containers.

The application will be available at `http://localhost:8080`.

### 2. Running Locally (for Development)

1.  **Start a PostgreSQL Database:** You must have a local PostgreSQL instance running. The `application.yml` (default profile) is configured to connect to:
    * **URL:** `jdbc:postgresql://localhost:5432/fxdeals`
    * **User:** `user`
    * **Password:** `password`

    *(You can easily start just the database from the Docker setup by running: `docker-compose up postgres`)*

2.  **Run the Application:** Start the app from your IDE (e.g., by running the `FxDealsWarehouseApplication.java` main method).

---

## API Documentation

The API is documented using SpringDoc (OpenAPI). Once the application is running, you can access the interactive Swagger UI here:

**[http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)**

### Import FX Deals

Imports a batch of FX deals. Each deal is processed individually.

* **Endpoint:** `POST /api/v1/deals/import`
* **Content-Type:** `application/json`

#### Example Request (`sample_deals.json`)

```json
[
  {
    "dealUniqueId": "FX100",
    "fromCurrencyIsoCode": "USD",
    "toCurrencyIsoCode": "CAD",
    "dealTimestamp": "2025-11-13T10:30:00Z",
    "dealAmount": 1500.00
  },
  {
    "dealUniqueId": "FX101",
    "fromCurrencyIsoCode": "EUR",
    "toCurrencyIsoCode": "GBP",
    "dealTimestamp": "2025-11-13T10:31:00Z",
    "dealAmount": 5000.50
  },
  {
    "dealUniqueId": "FX102",
    "fromCurrencyIsoCode": "JPY",
    "toCurrencyIsoCode": "USD",
    "dealTimestamp": "2025-11-13T10:32:00Z",
    "dealAmount": 1000000
  }
]
