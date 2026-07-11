# =============================================
# SV Logics — Root Makefile
# Shortcuts for local development
# =============================================

BACKEND_DIR := svlogics-backend
SERVICES := config-server eureka-server api-gateway auth-service user-service \
            course-service enrollment-service payment-service media-service admin-service

.PHONY: up down restart logs build-all test-all clean help \
        build-config build-eureka build-gateway build-auth build-user \
        build-course build-enrollment build-payment build-admin

## ── Docker Compose ────────────────────────────────────────────────────────

up:          ## Start the full stack
	docker compose up -d

down:        ## Stop all containers
	docker compose down

restart:     ## Restart all containers
	docker compose restart

logs:        ## Tail logs from all services
	docker compose logs -f

logs-svc:    ## Tail logs from a specific service (make logs-svc SVC=auth-service)
	docker compose logs -f $(SVC)

## ── Backend Build ─────────────────────────────────────────────────────────

build-all:   ## Build all backend services with Maven
	@for svc in $(SERVICES); do \
		echo "Building $$svc..."; \
		cd $(BACKEND_DIR)/$$svc && ./mvnw package -DskipTests -q && cd ../..; \
	done
	@echo "All services built."

test-all:    ## Run tests for all backend services
	@for svc in $(SERVICES); do \
		echo "Testing $$svc..."; \
		cd $(BACKEND_DIR)/$$svc && ./mvnw test && cd ../..; \
	done

## ── Individual Service Shortcuts ──────────────────────────────────────────

build-auth:
	cd $(BACKEND_DIR)/auth-service && ./mvnw package -DskipTests

test-auth:
	cd $(BACKEND_DIR)/auth-service && ./mvnw test

run-auth:
	cd $(BACKEND_DIR)/auth-service && ./mvnw spring-boot:run

build-course:
	cd $(BACKEND_DIR)/course-service && ./mvnw package -DskipTests

build-payment:
	cd $(BACKEND_DIR)/payment-service && ./mvnw package -DskipTests

## ── Frontend ──────────────────────────────────────────────────────────────

install-frontend:   ## Install npm deps for both frontends
	cd svlogics-web-main && npm install
	cd svlogics-web-admin && npm install

run-main:    ## Start main website dev server (port 5173)
	cd svlogics-web-main && npm run dev

run-admin:   ## Start admin website dev server (port 5174)
	cd svlogics-web-admin && npm run dev

## ── Database ──────────────────────────────────────────────────────────────

db-shell:    ## Open psql shell (make db-shell DB=authdb)
	docker compose exec postgres psql -U svlogics -d $(DB)

db-reset:    ## Drop and recreate all DBs (DANGER: deletes all data)
	docker compose down -v
	docker compose up -d postgres

## ── Cleanup ───────────────────────────────────────────────────────────────

clean:       ## Remove all build artifacts
	@for svc in $(SERVICES); do \
		rm -rf $(BACKEND_DIR)/$$svc/target; \
	done
	@echo "Cleaned."

help:        ## Show this help
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) | sort | \
		awk 'BEGIN {FS = ":.*?## "}; {printf "  \033[36m%-20s\033[0m %s\n", $$1, $$2}'
