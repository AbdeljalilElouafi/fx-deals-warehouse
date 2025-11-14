# Build the application using Maven
build:
	@echo "Building the application JAR..."
	./mvnw clean package

# Run all tests (unit and integration)
test:
	@echo "Running tests..."
	./mvnw test

# Run the entire stack using Docker Compose
run: build
	@echo "Starting services with docker-compose..."
	docker-compose up --build

# Stop and remove containers
stop:
	@echo "Stopping services..."
	docker-compose down

# Clean up containers, networks, and the built JAR
clean: stop
	@echo "Cleaning up..."
	docker-compose down -v --remove-orphans
	docker-compose rm -f -v
	./mvnw clean
	@echo "Cleanup complete."

.PHONY: build test run stop clean