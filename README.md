# spring-boot-webflux-kotlin-coroutine
![GitHub Workflow Status (with branch)](https://img.shields.io/github/actions/workflow/status/yasuflatland-lf/spring-boot-webflux-kotlin-coroutine/spring-boot-webflux-kotlin-coroutine.yml?branch=develop)
[![codecov](https://codecov.io/github/yasuflatland-lf/spring-boot-webflux-kotlin-coroutine/branch/develop/graph/badge.svg?token=Kj9b0BQZcV)](https://codecov.io/github/yasuflatland-lf/spring-boot-webflux-kotlin-coroutine)

A sample of Spring boot WebFlux and Kotlin Coroutine with Handler and Router. In this sample, implementing Todo model, handler and router with database (PostgreSQL) testing.

# Requirements
- Java 25 (managed by [mise](https://mise.jdx.dev/))
- Docker 4.37.2 >=
- Gradle 9.9.4 (provided by the Gradle wrapper)
- PostgreSQL 19 (spun up by `docker-compose`, and by Testcontainers for tests)

Spring Boot 4.2.1 / Kotlin 2.5.0 / Spring Framework 7.

# Getting Started
Please make sure Docker is up and running.

## Toolchain setup
The JDK is pinned in `mise.toml`. Install it with:
```bash
$ mise trust
$ mise install
```
`mise` then puts Java 25 on the `PATH` and sets `JAVA_HOME` for this directory.

## Production
```bash
$ make run
```
`application.yml` will be referred for the configuration. This command does
- Build Docker image with the implementation
- Spin up Database and Springboot application (this application) by `docker-compose`

## Development
```bash
$ make devDB
$ make devBoot
```
`application-local.yml` will be referred for the configuration.

`make devDB` only spins up Database, and `make devBoot` run this application by development mode via `gradle`.

### Run tests

Start Docker before running the tests. Testcontainers uses Docker to start PostgreSQL.

```bash
$ ./gradlew test
```

## Clean up environment
```bash
$ make clean
```

`make clean` stops and removes the Compose containers, removes volumes and orphan containers, and deletes the local PostgreSQL data directory at `./db/postgres_data`.

## What this sample does not cover

- Authentication
- Detecting conflicts between concurrent edits
- Returning the total number of items in list responses

# OpenAPI
## How to access Swagger UI
```bash
http://localhost:8080/webjars/swagger-ui/index.html
```

# Tips

## Makefile commands
You can run all commands by using Makefile. All available commands is displayed by typing,
```bash
$ make help
```
