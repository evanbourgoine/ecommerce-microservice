# E-Commerce Microservices Architecture

A Spring Boot microservices-based e-commerce backend demonstrating service-to-service communication, Docker containerization, and distributed database management.

## Architecture Overview
```
┌─────────────────────────────────────────────────────────┐
│                   Docker Network                        │
│                                                          │
│  ┌─────────────────┐         ┌─────────────────┐       │
│  │ Product Service │◄────────┤ Order Service   │       │
│  │   (Port 8081)   │  REST   │   (Port 8082)   │       │
│  └────────┬────────┘  API    └────────┬────────┘       │
│           │                            │                 │
│           │    ┌───────────────────────┴──┐             │
│           └────► PostgreSQL               │             │
│                │  - productdb             │             │
│                │  - orderdb               │             │
│                └──────────────────────────┘             │
└─────────────────────────────────────────────────────────┘
```

## Features

### Product Service
- **CRUD Operations**: Create, read, update, delete products
- **Search & Filter**: Search by name, filter by category
- **Stock Management**: Real-time inventory tracking
- **REST API**: RESTful endpoints with proper HTTP methods

### Order Service
- **Order Creation**: Place orders with automatic stock validation
- **Service Communication**: Synchronous REST calls to Product Service
- **Order Tracking**: View orders by customer email or status
- **Status Management**: Update order lifecycle (PENDING → CONFIRMED → SHIPPED → DELIVERED)
- **Transaction Handling**: Automatic rollback on inventory update failures

### Microservices Architecture
- **Database Per Service**: Separate PostgreSQL database for each microservice
- **Loose Coupling**: Services communicate only through REST APIs
- **Independent Deployment**: Each service can be deployed separately
- **Horizontal Scalability**: Services can scale independently based on load

## Tech Stack

- **Framework:** Spring Boot 3.2.1
- **Language:** Java 17
- **Build Tool:** Maven 3.9+
- **Databases:** PostgreSQL 17
- **ORM:** Spring Data JPA / Hibernate
- **API Style:** RESTful
- **Containerization:** Docker & Docker Compose

## Prerequisites

- Java 17 or higher
- Maven 3.9+
- Docker & Docker Compose
- PostgreSQL 17 (for local development without Docker)

## Quick Start with Docker (Recommended)
```bash
# Clone the repository
git clone https://github.com/YOUR_USERNAME/ecommerce-microservices.git
cd ecommerce-microservices

# Start all services
docker compose up --build

# Services will be available at:
# Product Service: http://localhost:8081
# Order Service: http://localhost:8082
# PostgreSQL: localhost:5432
```

Wait for services to start (look for "Started [Service]Application" in logs), then test:
```bash
# Create a product
curl -X POST http://localhost:8081/api/products \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Laptop",
    "description": "High-performance laptop",
    "price": 1299.99,
    "stock": 50,
    "category": "Electronics"
  }'

# Place an order (automatically reduces stock)
curl -X POST http://localhost:8082/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "productId": 1,
    "customerName": "John Doe",
    "customerEmail": "john@example.com",
    "quantity": 2
  }'
```

## Local Development Setup

### 1. Setup PostgreSQL
```bash
# Start PostgreSQL
brew services start postgresql@17

# Create databases
psql postgres
CREATE DATABASE productdb;
CREATE DATABASE orderdb;
\q
```

### 2. Configure Services

Update `application.properties` in each service with your database credentials:
```properties
spring.datasource.username=your_username
spring.datasource.password=your_password
```

### 3. Start Services

**Terminal 1 - Product Service:**
```bash
cd product-service
./mvnw spring-boot:run
```

**Terminal 2 - Order Service:**
```bash
cd order-service
./mvnw spring-boot:run
```

## API Documentation

### Product Service API

**Base URL:** `http://localhost:8081/api/products`

#### Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/health` | Health check |
| GET | `/` | Get all products |
| GET | `/{id}` | Get product by ID |
| GET | `/search?query={query}` | Search products by name |
| GET | `/category/{category}` | Get products by category |
| POST | `/` | Create new product |
| PUT | `/{id}` | Update product |
| DELETE | `/{id}` | Delete product |
| PUT | `/{id}/stock?quantity={qty}` | Update stock (reduce) |

#### Example Requests
```bash
# Create product
curl -X POST http://localhost:8081/api/products \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Gaming Laptop",
    "description": "High-end gaming laptop with RTX 4080",
    "price": 2499.99,
    "stock": 10,
    "category": "Electronics"
  }'

# Search products
curl "http://localhost:8081/api/products/search?query=laptop"

# Get products by category
curl http://localhost:8081/api/products/category/Electronics
```

### Order Service API

**Base URL:** `http://localhost:8082/api/orders`

#### Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/health` | Health check |
| GET | `/` | Get all orders |
| GET | `/{id}` | Get order by ID |
| GET | `/customer/{email}` | Get orders by customer email |
| GET | `/status/{status}` | Get orders by status |
| POST | `/` | Create new order |
| PUT | `/{id}/status?status={status}` | Update order status |
| DELETE | `/{id}` | Cancel order |

#### Order Status Values
- `PENDING` - Order created, awaiting confirmation
- `CONFIRMED` - Order confirmed
- `SHIPPED` - Order shipped
- `DELIVERED` - Order delivered
- `CANCELLED` - Order cancelled

#### Example Requests
```bash
# Create order
curl -X POST http://localhost:8082/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "productId": 1,
    "customerName": "Jane Smith",
    "customerEmail": "jane@example.com",
    "quantity": 2
  }'

# Get customer orders
curl http://localhost:8082/api/orders/customer/jane@example.com

# Update order status
curl -X PUT "http://localhost:8082/api/orders/1/status?status=CONFIRMED"
```

## Complete Order Flow Example
```bash
# Step 1: Create a product
curl -X POST http://localhost:8081/api/products \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Gaming Laptop",
    "description": "High-end gaming laptop",
    "price": 2499.99,
    "stock": 10,
    "category": "Electronics"
  }'
# Response: {"id":1, "stock":10, ...}

# Step 2: Place an order (Order Service calls Product Service)
curl -X POST http://localhost:8082/api/orders \
  -H "Content-Type: application/json" \
  -d '{
    "productId": 1,
    "customerName": "Jane Smith",
    "customerEmail": "jane@example.com",
    "quantity": 2
  }'
# Response: {"id":1, "totalPrice":4999.98, "status":"PENDING", ...}

# Step 3: Verify stock was reduced
curl http://localhost:8081/api/products/1
# Response: {"id":1, "stock":8, ...}  <- Stock reduced from 10 to 8!

# Step 4: Update order status
curl -X PUT "http://localhost:8082/api/orders/1/status?status=SHIPPED"

# Step 5: Check order status
curl http://localhost:8082/api/orders/1
# Response: {"id":1, "status":"SHIPPED", ...}
```

## Project Structure
```
ecommerce-microservices/
├── product-service/
│   ├── src/
│   │   └── main/
│   │       ├── java/com/ecommerce/product/
│   │       │   ├── controller/
│   │       │   │   └── ProductController.java
│   │       │   ├── model/
│   │       │   │   └── Product.java
│   │       │   ├── repository/
│   │       │   │   └── ProductRepository.java
│   │       │   ├── service/
│   │       │   │   └── ProductService.java
│   │       │   └── ProductServiceApplication.java
│   │       └── resources/
│   │           └── application.properties
│   ├── Dockerfile
│   └── pom.xml
├── order-service/
│   ├── src/
│   │   └── main/
│   │       ├── java/com/ecommerce/order/
│   │       │   ├── config/
│   │       │   │   └── AppConfig.java
│   │       │   ├── controller/
│   │       │   │   └── OrderController.java
│   │       │   ├── dto/
│   │       │   │   ├── OrderRequest.java
│   │       │   │   └── Product.java
│   │       │   ├── model/
│   │       │   │   ├── Order.java
│   │       │   │   └── OrderStatus.java
│   │       │   ├── repository/
│   │       │   │   └── OrderRepository.java
│   │       │   ├── service/
│   │       │   │   └── OrderService.java
│   │       │   └── OrderServiceApplication.java
│   │       └── resources/
│   │           └── application.properties
│   ├── Dockerfile
│   └── pom.xml
├── docker-compose.yml
├── init-db.sql
├── .gitignore
└── README.md
```

## Configuration

### Environment Variables

**Product Service:**
```properties
SERVER_PORT=8081
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/productdb
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=postgres
```

**Order Service:**
```properties
SERVER_PORT=8082
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/orderdb
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=postgres
PRODUCT_SERVICE_URL=http://localhost:8081/api/products
```

### Docker Environment Variables

When running with Docker Compose, services use these environment variables:
```yaml
SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/productdb
PRODUCT_SERVICE_URL: http://product-service:8081/api/products
```

## Database Schema

### Products Table
```sql
CREATE TABLE products (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description VARCHAR(1000),
    price DECIMAL(10,2) NOT NULL,
    stock INTEGER NOT NULL,
    category VARCHAR(100)
);
```

### Orders Table
```sql
CREATE TABLE orders (
    id BIGSERIAL PRIMARY KEY,
    product_id BIGINT NOT NULL,
    customer_name VARCHAR(255) NOT NULL,
    customer_email VARCHAR(255) NOT NULL,
    quantity INTEGER NOT NULL,
    total_price DECIMAL(10,2) NOT NULL,
    status VARCHAR(50) NOT NULL,
    created_at TIMESTAMP,
    updated_at TIMESTAMP
);
```

## Design Patterns & Principles

### Microservices Patterns
- **Database Per Service**: Each service owns its database
- **Service-to-Service Communication**: Synchronous REST API calls
- **API Gateway Pattern**: (Future enhancement - currently services exposed directly)

### Software Design Patterns
- **Repository Pattern**: Data access abstraction layer
- **Service Layer Pattern**: Business logic separation from controllers
- **DTO Pattern**: Data transfer objects for service communication
- **Builder Pattern**: Lombok's `@Data` generates builders

### SOLID Principles
- **Single Responsibility**: Each service has one responsibility
- **Dependency Inversion**: Services depend on abstractions (interfaces)
- **Interface Segregation**: Repositories define only needed methods

## Docker Deployment

### Building Images
```bash
# Build individual services
docker build -t product-service ./product-service
docker build -t order-service ./order-service

# Or build all at once
docker compose build
```

### Running Services
```bash
# Start all services in detached mode
docker compose up -d

# View logs
docker compose logs -f

# View specific service logs
docker compose logs -f product-service

# Stop services
docker compose down

# Stop and remove volumes (fresh start)
docker compose down -v
```

### Scaling Services
```bash
# Scale Product Service to 3 instances
docker compose up -d --scale product-service=3
```

## Testing

### Unit Tests
```bash
# Run tests for Product Service
cd product-service
./mvnw test

# Run tests for Order Service
cd order-service
./mvnw test
```

### Manual API Testing

Use the provided curl examples or import into Postman/Insomnia.

### Health Checks
```bash
# Check if services are running
curl http://localhost:8081/api/products/health
curl http://localhost:8082/api/orders/health
```

## Key Highlights

✅ **Microservices Architecture**: Independent, loosely-coupled services
✅ **Service Communication**: REST-based synchronous communication
✅ **Database Per Service**: Separate PostgreSQL databases
✅ **Transaction Handling**: Rollback mechanism for failed operations
✅ **Container-Ready**: Full Docker and Docker Compose support
✅ **Production Patterns**: Health checks, proper error handling, logging
✅ **RESTful Design**: Standard HTTP methods and status codes
✅ **Scalable**: Services can scale independently

## Troubleshooting

### Port Already in Use
```bash
# Find process using port
lsof -i :8081

# Kill process
kill -9 <PID>
```

### Database Connection Issues
```bash
# Check PostgreSQL is running
brew services list | grep postgresql

# Restart PostgreSQL
brew services restart postgresql@17

# Check database exists
psql postgres -c "\l"
```

### Docker Issues
```bash
# Clean Docker system
docker system prune -a

# Rebuild without cache
docker compose build --no-cache

# Check container logs
docker compose logs product-service
```

### Service Communication Fails
```bash
# Check Docker network
docker network ls
docker network inspect ecommerce-microservices_default

# Verify services can reach each other
docker compose exec order-service ping product-service
```

## Future Enhancements

- [ ] Add API Gateway (Spring Cloud Gateway)
- [ ] Implement service discovery (Eureka/Consul)
- [ ] Add message queue for async communication (RabbitMQ/Kafka)
- [ ] Implement distributed tracing (Zipkin/Jaeger)
- [ ] Add authentication & authorization (JWT/OAuth2)
- [ ] Implement circuit breaker pattern (Resilience4j)
- [ ] Add caching layer (Redis)
- [ ] Kubernetes deployment configurations (K8s manifests)
- [ ] CI/CD pipeline (GitHub Actions)
- [ ] Comprehensive integration tests
- [ ] API documentation (Swagger/OpenAPI)
- [ ] Monitoring & observability (Prometheus/Grafana)

## Performance Considerations

- **Connection Pooling**: HikariCP configured by default in Spring Boot
- **Database Indexing**: Add indexes on frequently queried columns
- **Caching**: Consider Redis for frequently accessed data
- **Load Balancing**: Use Nginx or Spring Cloud LoadBalancer
- **Async Communication**: Consider event-driven architecture for non-critical flows

## Security Considerations

- **Environment Variables**: Sensitive data in environment variables
- **SQL Injection**: Prevented by JPA/Hibernate parameterized queries
- **Input Validation**: Add `@Valid` annotations and validation rules
- **Authentication**: Implement JWT or OAuth2 for production
- **HTTPS**: Use SSL/TLS certificates in production
- **CORS**: Configure allowed origins properly

## License

MIT

## Author

Evan Bourgoine

## Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

1. Fork the repository
2. Create your feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request