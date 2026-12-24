# Food Delivery Backend

A REST API for a food delivery app, built with Spring Boot. Restaurant owners manage restaurants and menus, customers place orders, and access is protected with JWT authentication and role-based authorization.


**Live demo:** [Swagger UI](https://food-delivery-backend-17fw.onrender.com/swagger-ui/index.html)


*Hosted on a free plan: the first load may take a minute, and data resets when the app restarts.*


## Tech Stack

Java 21, Spring Boot, Spring Data JPA (Hibernate), Spring Security, JWT (jjwt), BCrypt, H2 (default), MySQL (with Docker Compose), Swagger/OpenAPI (springdoc), JUnit 5, Mockito, Maven, Docker

## Features

- Register and login, with passwords hashed using BCrypt
- JWT authentication (stateless) with roles: `CUSTOMER`, `RESTAURANT_OWNER`, `ADMIN`
- Restaurant and menu CRUD, with pagination, city filter and sorting by `id`, `name` or `city`
- Ownership checks: an owner can change only their own restaurants and menus
- Orders with a price snapshot and stock check, inside one `@Transactional` method (if any item fails, nothing is saved)
- Order status flow (`PLACED` -> `PREPARING` -> `OUT_FOR_DELIVERY` -> `DELIVERED`) with validated transitions. Cancelling restores stock: customers can cancel while `PLACED`, the restaurant owner or admin while `PLACED` or `PREPARING`
- Optimistic locking (`@Version`) so two orders cannot buy the same last item
- DTOs and mappers, request validation, global exception handling
- Unit tests for the order service (JUnit 5 and Mockito)
- Docker support

## Project Structure

```text
controller -> service -> repository -> database
     |           |
    dto       mapper / entity

security  : JWT filter, security config, ownership check
exception : custom exceptions and global handler
config    : password encoder, Swagger
```

## Configuration

The app reads these environment variables:

| Variable | Required | Description |
|----------|----------|-------------|
| `JWT_SECRET` | **Yes** | Secret used to sign JWT tokens. Must be at least 32 characters. The app will not start without it. |
| `DB_URL` | No | JDBC URL. Default: in-memory H2 (`jdbc:h2:mem:foodapp`) |
| `DB_USERNAME` | No | Database username. Default: `sa` |
| `DB_PASSWORD` | No | Database password. Default: empty |
| `PORT` | No | Server port. Default: `8080` |
| `H2_CONSOLE` | No | Set to `true` to enable the H2 console at `/h2-console`. Local use only. Default: `false` |

Generate a strong secret with:

```bash
openssl rand -base64 48
```


## How to Run

### Option 1: With Maven

1. Install Java 21.
2. Clone the repository and open the folder.
3. Set the `JWT_SECRET` environment variable.

Linux / macOS:

```bash
export JWT_SECRET="replace-with-a-long-random-string-32-chars-min"
./mvnw spring-boot:run
```

Windows (PowerShell):

```powershell
$env:JWT_SECRET="replace-with-a-long-random-string-32-chars-min"
.\mvnw.cmd spring-boot:run
```

4. Open Swagger UI: http://localhost:8080/swagger-ui/index.html


### Option 2: With Docker Compose (app + MySQL)

1. Start Docker Desktop.
2. Create a `.env` file in the project folder:

```
DB_PASSWORD=choose-a-password
JWT_SECRET=a-long-random-string-32-chars-min
```

3. Run `docker compose up --build`
4. Open Swagger UI: http://localhost:8080/swagger-ui/index.html
5. To stop, press Ctrl+C, then run `docker compose down`


### Option 3: With Docker only

1. Install Docker.

2. Start Docker (on Windows, open Docker Desktop), then build the image:

```bash
docker build -t foodapp .
```

3. Run the container:

```bash
docker run -p 8080:8080 -e JWT_SECRET="replace-with-a-long-random-string-32-chars-min" foodapp
```

4. Open Swagger UI: http://localhost:8080/swagger-ui/index.html

To use an external database such as MySQL, pass the database variables too. If MySQL runs on your own computer with Docker Desktop, use `host.docker.internal` as the host.

```bash
docker run -p 8080:8080 \
  -e JWT_SECRET="replace-with-a-long-random-string-32-chars-min" \
  -e DB_URL="jdbc:mysql://<host>:3306/foodapp" \
  -e DB_USERNAME="<user>" \
  -e DB_PASSWORD="<password>" \
  foodapp
```

By default data is stored in memory (H2), so it resets every time the app restarts.

## Run the Tests

Tests need Java 21 and a correct `JAVA_HOME`. They use a test-only JWT secret, so you do not need to set `JWT_SECRET`.

```bash
./mvnw test
```

On Windows use:

```powershell
.\mvnw.cmd test
```

## How to Test with Swagger or Postman

1. Register an owner: `POST /api/auth/register` with `"role":"RESTAURANT_OWNER"`.
2. Login: `POST /api/auth/login`, then copy the token.
3. Send the token as `Authorization: Bearer <token>` (in Swagger, use the Authorize button).
4. Create a restaurant, add menu items, then register and login as a customer to place an order.

## Admin Account

Registering as `ADMIN` is blocked on purpose. The app does not create an admin automatically, so one has to be set directly in the database (change the user's `role` to `ADMIN`, then log in again).

## API Endpoints

| Method | URL | Access |
|--------|-----|-------|
| POST | `/api/auth/register` | Public |
| POST | `/api/auth/login` | Public (returns a JWT) |
| GET | `/api/restaurants?city=&page=&size=&sortBy=` | Public |
| GET | `/api/restaurants/{id}` | Public |
| POST | `/api/restaurants` | Owner, Admin |
| PUT, DELETE | `/api/restaurants/{id}` | That restaurant's owner, Admin |
| GET | `/api/restaurants/{id}/menu` | Public |
| POST | `/api/restaurants/{id}/menu` | That restaurant's owner, Admin |
| PUT, DELETE | `/api/restaurants/{id}/menu/{menuId}` | That restaurant's owner, Admin |
| POST | `/api/orders` | Customer |
| GET | `/api/orders/my` | Logged-in user |
| PATCH | `/api/orders/{id}/cancel` | The customer who placed it (only while `PLACED`) |
| PATCH | `/api/orders/{id}/status` | That restaurant's owner, Admin |

## Error Responses

| Status | Meaning |
|--------|---------|
| 400 | Invalid input, not enough stock or invalid status change |
| 401 | Missing or invalid token, or wrong email or password |
| 403 | Not allowed (wrong role or not the owner) |
| 404 | Resource not found |
| 409 | Email already registered, record in use, or stock changed during an order |

## Design Decisions

- **DTOs and mappers:** entities are never returned directly, so password hashes and internal fields do not leak, and the API does not depend on the table design.
- **Transactions:** placing an order runs in one `@Transactional` method, so if one item is out of stock, the earlier stock changes are rolled back.
- **Optimistic locking:** if two orders change the same menu item at once, one succeeds and the other gets a 409.
- **Price snapshot:** each order item stores the price at the time of the order, so later price changes do not alter old orders.
- **Two levels of authorization:** roles decide what kind of user you are, and an ownership check decides whose data you may change.
- **Secrets from the environment:** the JWT secret and database credentials are read from environment variables, so nothing sensitive is stored in the repository.

