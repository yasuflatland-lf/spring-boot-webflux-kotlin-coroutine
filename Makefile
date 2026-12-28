.PHONY: help
help: ## Display this help screen
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) | awk 'BEGIN {FS = ":.*?## "}; {printf "\033[36m%-20s\033[0m %s\n", $$1, $$2}'

.PHONY: down
down: ## Docker compose down
	docker-compose down;

.PHONY: devDB
devDB: ## Run development environment
	docker-compose -f docker-compose-local.yml up;

.PHONY: devBoot
devBoot: ## Run development environment
	export SPRING_PROFILES_ACTIVE=local && ./gradlew clean bootRun ;

.PHONY: run
run: ## Run production environment
	docker-compose up;

.PHONY: run_init
run_init: ## Run production environment with initialization
	docker-compose up --build;

.PHONY: genapi
genapi: ## Generate OpenAPI docs
	export SPRING_PROFILES_ACTIVE=local && ./gradlew clean generateOpenApiDocs ;

.PHONY: clean
clean: ## Remove Compose containers, volumes, and local PostgreSQL data
	docker-compose down --volumes --remove-orphans
	rm -rf ./db/postgres_data
