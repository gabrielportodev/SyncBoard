# SyncBoard

## Sobre

SyncBoard é uma aplicação Kanban para organizar projetos, membros, colunas e cards em um fluxo visual de trabalho.

O projeto possui autenticação com JWT em cookie, controle de permissões por projeto e uma interface Angular para gerenciar projetos, participantes e boards com drag and drop.

## Tecnologias

- Java 21
- Spring Boot 3.5
- Spring Security
- Spring Data JPA
- PostgreSQL
- JWT
- OpenAPI/Swagger
- Angular 22
- Angular CDK
- Tailwind CSS 4
- npm

## Como rodar

### 1. Banco de dados

Crie um banco PostgreSQL:

```sql
CREATE DATABASE syncboard_db;
```

### 2. Back-end

```bash
cd backend
cp src/main/resources/application.properties.example src/main/resources/application.properties
```

Edite `src/main/resources/application.properties` com usuário, senha do PostgreSQL e `JWT_SECRET`.

Depois execute:

```bash
./mvnw spring-boot:run
```

A API ficará disponível em:

```text
http://localhost:8085/api
```

Swagger:

```text
http://localhost:8085/swagger-ui/index.html
```

### 3. Front-end

```bash
cd frontend
npm install
npm start
```

A aplicação ficará disponível em:

```text
http://localhost:4205
```

## Arquitetura

```text
SyncBoard/
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/me/gabrielporto/syncboard/backend/
│       │   │   ├── auth/
│       │   │   │   ├── config/
│       │   │   │   ├── controller/
│       │   │   │   ├── dto/
│       │   │   │   ├── security/
│       │   │   │   └── service/
│       │   │   ├── board/
│       │   │   │   ├── controller/
│       │   │   │   ├── domain/
│       │   │   │   ├── dto/
│       │   │   │   ├── repository/
│       │   │   │   └── service/
│       │   │   ├── project/
│       │   │   │   ├── controller/
│       │   │   │   ├── domain/
│       │   │   │   ├── dto/
│       │   │   │   ├── repository/
│       │   │   │   └── service/
│       │   │   ├── shared/
│       │   │   │   ├── dto/
│       │   │   │   └── exception/
│       │   │   ├── user/
│       │   │   │   ├── domain/
│       │   │   │   └── repository/
│       │   │   └── BackendApplication.java
│       │   └── resources/
│       │       └── application.properties.example
│       └── test/
│           └── java/me/gabrielporto/syncboard/backend/
│
├── frontend/
│   ├── angular.json
│   ├── package.json
│   ├── public/
│   └── src/
│       ├── app/
│       │   ├── core/
│       │   │   ├── config/
│       │   │   ├── guards/
│       │   │   ├── interceptors/
│       │   │   ├── models/
│       │   │   ├── services/
│       │   │   └── utils/
│       │   ├── features/
│       │   │   ├── auth/
│       │   │   ├── board/
│       │   │   └── projects/
│       │   ├── layout/
│       │   ├── shared/
│       │   ├── app.config.ts
│       │   └── app.routes.ts
│       ├── index.html
│       ├── main.ts
│       └── styles.css
│
└── README.md
```
