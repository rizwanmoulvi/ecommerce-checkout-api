# Contributing to E-Commerce Checkout API

Thank you for your interest in contributing! This document provides guidelines for contributing to the project.

## Development Setup

### Prerequisites

- Java 17+
- Node.js 18+
- Scala 2.13+
- Docker & Docker Compose
- Maven 3.8+
- SBT 1.9+

### Local Development

1. Clone the repository:
```bash
git clone https://github.com/rizwanmoulvi/ecommerce-checkout-api.git
cd ecommerce-checkout-api
```

2. Start infrastructure services:
```bash
docker-compose up -d postgres redis kafka zookeeper
```

3. Run services:
```bash
# Checkout Service
cd checkout-service && mvn spring-boot:run

# Payment Gateway
cd payment-gateway && npm install && npm run dev

# Data Pipeline
cd data-pipeline && sbt run
```

## Code Style

### Java
- Follow Google Java Style Guide
- Use Lombok for boilerplate reduction
- Write comprehensive JavaDoc for public APIs

### Node.js
- Use ESLint with Airbnb config
- Follow async/await pattern
- Use JSDoc for function documentation

### Scala
- Follow Scala Style Guide
- Use functional programming patterns
- Document case classes and public APIs

## Testing

### Running Tests

```bash
# All tests
./scripts/run-tests.sh

# Individual services
cd checkout-service && mvn test
cd payment-gateway && npm test
cd data-pipeline && sbt test
```

### Writing Tests

- Write unit tests for all business logic
- Integration tests for API endpoints
- Use test doubles (mocks, stubs) appropriately
- Aim for 80%+ code coverage

## Pull Request Process

1. Create a feature branch from `main`
2. Make your changes with clear commit messages
3. Add/update tests as needed
4. Run the full test suite
5. Update documentation if needed
6. Submit a PR with a clear description

### Commit Messages

Follow Conventional Commits:
- `feat: add subscription renewal API`
- `fix: resolve payment timeout issue`
- `docs: update API documentation`
- `test: add checkout service tests`
- `refactor: optimize database queries`

## Performance Guidelines

- All API endpoints should respond in < 200ms (P95)
- Database queries should use proper indexes
- Use caching for frequently accessed data
- Implement rate limiting for public APIs

## Security

- Never commit secrets or credentials
- Use environment variables for configuration
- Validate all user inputs
- Follow OWASP security guidelines
- Report security issues privately

## Questions?

Feel free to open an issue for any questions or concerns.
