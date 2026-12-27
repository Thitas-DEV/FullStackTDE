<div align="center">
  <h1>🎓 FullStack TDE — API Back-end (AcademiaBank)</h1>
  <p>API RESTful em Spring Boot 4 e Java 21 para gestão de cursos, disciplinas, banco de questões, provas, convites, metas docentes e governança de usuários.</p>

  <p>
    <img alt="Java 21" src="https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white" />
    <img alt="Spring Boot 4.1" src="https://img.shields.io/badge/Spring_Boot-4.1-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white" />
    <img alt="PostgreSQL 16" src="https://img.shields.io/badge/PostgreSQL-16-316192?style=for-the-badge&logo=postgresql&logoColor=white" />
    <img alt="JWT" src="https://img.shields.io/badge/JWT-HMAC256-black?style=for-the-badge&logo=jsonwebtokens" />
    <img alt="S3 / RustFS" src="https://img.shields.io/badge/Storage-S3_%2F_RustFS-FF9900?style=for-the-badge&logo=amazons3&logoColor=white" />
    <img alt="Swagger" src="https://img.shields.io/badge/-Swagger-%23Clojure?style=for-the-badge&logo=swagger&logoColor=white" />
  </p>
</div>

---

## Principais Funcionalidades

- **Autenticação e Sessão (`AuthController`):** Login com emissão de JWT (claims `sub`, `role` e `roleId`), rotação de **Refresh Token** via cookie `HttpOnly` (`/auth/refresh`), revogação em `/auth/logout`, validação server-side da sessão em `GET /auth/me` e registro em `/auth/register`.
- **Controle de Acesso (RBAC):** Perfis padrão populados automaticamente pelo `RoleDataSeeder` (`1: ADMIN`, `2: COORDENADOR`, `3: PROFESSOR`) protegidos com `@PreAuthorize`.
- **Gestão Acadêmica:** CRUD de Cursos (`/courses`), Disciplinas (`/subjects`), Tópicos Principais (`/topics`) e Subtópicos (`/subtopics`).
- **Banco de Questões e Templates:** Criação, listagem, revisão e templates reutilizáveis (`/questions`, `/question-templates`) com suporte a anexos de mídia no bucket S3 (`/media`).
- **Provas e Coordenação:** Montagem e gestão de avaliações (`/exams`) e fluxos de coordenação (`/coordinator`).
- **Usuários, Convites e Engajamento:** Gestão de perfis e vínculo de cursos (`/users`), convites docentes (`/invites`), metas/ofensivas (`/goals`) e notificações (`/notifications`).
- **Documentação OpenAPI:** Swagger UI disponível em `http://localhost:8080/swagger-ui/index.html`.

---

## Tecnologias Utilizadas

- **Java 21** e **Spring Boot 4.1.1**
- **Spring Security** + **Auth0 Java JWT (`4.4.0`)**
- **Spring Data JPA / Hibernate** + **PostgreSQL 16**
- **AWS SDK S3 (`2.29.52`)** integrado ao **RustFS** local
- **Springdoc OpenAPI (Swagger)** e **Lombok**

---

## Estrutura do Projeto

```text
back-end/src/main/java/com/unifan/FullStackTDE/
├── config/          # Seeders iniciais (RoleDataSeeder, etc.) e configurações (S3/CORS)
├── controller/      # 14 controllers REST (Auth, Coordinator, Course, Exam, Goal, Invite, Media, Notification, Question, QuestionTemplate, Subject, Subtopic, Topic, User)
├── dto/             # DTOs de entrada e resposta com Jakarta Validation
├── model/           # Entidades JPA e enums (UserRole, ClassFormat, Shift, ExamType, QuestionType, etc.)
├── repository/      # Repositórios Spring Data JPA
├── security/        # SecurityConfigurations, SecurityFilter e TokenService (JWT)
└── service/         # Regras de negócio, refresh tokens e integração S3
```

---

## Como Executar

### Via Docker Compose (Recomendado)

A partir da pasta `infra/` na raiz do repositório:

```bash
cd infra
docker compose up -d
```

O container `dev-backend` sobe automaticamente conectado ao PostgreSQL (`dev-postgres`) e ao bucket RustFS (`dev-bucket`).

### Execução Local (Maven)

1. Certifique-se de ter **Java 21** e um **PostgreSQL 16** com o banco `FullStackTDE` criado (credenciais configuradas em `src/main/resources/application.properties` ou via variáveis de ambiente).
2. Execute:

```bash
./mvnw spring-boot:run
```

A API ficará disponível em `http://localhost:8080` e o Swagger UI em `http://localhost:8080/swagger-ui/index.html`.

---

## Coleção Postman e Testes

- Coleção de referência disponível em [FullStackTDE_Collection.json](FullStackTDE_Collection.json).
- Para rodar os testes:

```bash
./mvnw test
```
