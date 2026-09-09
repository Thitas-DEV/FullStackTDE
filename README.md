<div align="center">
  <h1>🎓 FullStack TDE - Sistema de Gestão Acadêmica & Banco de Questões</h1>
  <p>Uma API RESTful robusta e completa para gerenciamento de exames, questões, disciplinas e cursos.</p>

  <!-- Badges -->
  <p>
    <img alt="Java" src="https://img.shields.io/badge/Java-21-ED8B00?style=for-the-badge&logo=java&logoColor=white" />
    <img alt="Spring Boot" src="https://img.shields.io/badge/Spring_Boot-3.2.x-6DB33F?style=for-the-badge&logo=spring-boot&logoColor=white" />
    <img alt="PostgreSQL" src="https://img.shields.io/badge/PostgreSQL-316192?style=for-the-badge&logo=postgresql&logoColor=white" />
    <img alt="JWT" src="https://img.shields.io/badge/JWT-black?style=for-the-badge&logo=JSON%20web%20tokens" />
    <img alt="Swagger" src="https://img.shields.io/badge/-Swagger-%23Clojure?style=for-the-badge&logo=swagger&logoColor=white" />
  </p>
</div>

<br />

## 🚀 Sobre o Projeto

O **FullStack TDE** é um sistema back-end construído com **Spring Boot 3** e **Java 21**. A aplicação serve como um banco de questões dinâmico e plataforma de avaliação acadêmica, permitindo a criação de cursos, disciplinas, questões (múltipla escolha, discursivas, etc.) e a formulação de exames e avaliações.

O sistema conta com um robusto sistema de autenticação e autorização via **JWT (JSON Web Tokens)** e integração completa com **Spring Security**.

---

## ✨ Principais Funcionalidades

- 🔐 **Autenticação e Autorização:** Login e Registro seguro com senhas criptografadas e emissão de JWT.
- 👥 **Controle de Acesso (RBAC):** Níveis de acesso diferentes (ex: `ADMIN`, `AUTOR`) garantindo a segurança de recursos.
- 📚 **Gestão Acadêmica:** CRUD completo para `Cursos` e `Disciplinas`.
- 📝 **Banco de Questões:** Criação de questões de diferentes tipos (Múltipla Escolha, Múltipla Resposta, Discursivas, etc).
- 🎓 **Exames e Provas:** Montagem de provas personalizadas, combinando diferentes questões e associando-as a disciplinas e cursos.
- 📖 **Documentação Interativa:** API totalmente documentada utilizando OpenAPI (Swagger UI).

---

## 🛠️ Tecnologias Utilizadas

Este projeto foi construído utilizando as seguintes tecnologias:

* **[Java 21](https://jdk.java.net/21/)** - Linguagem base
* **[Spring Boot](https://spring.io/projects/spring-boot)** - Framework principal
* **[Spring Security](https://spring.io/projects/spring-security)** - Controle de acesso e segurança
* **[Spring Data JPA](https://spring.io/projects/spring-data-jpa)** - Mapeamento Objeto-Relacional (Hibernate)
* **[PostgreSQL](https://www.postgresql.org/)** - Banco de dados relacional
* **[Auth0 Java JWT](https://github.com/auth0/java-jwt)** - Geração e validação de Tokens JWT
* **[Lombok](https://projectlombok.org/)** - Redução de código boilerplate (Getters, Setters, Builders, etc.)
* **[Springdoc OpenAPI (Swagger)](https://springdoc.org/)** - Documentação automática de endpoints

---

## ⚙️ Como Executar o Projeto Localmente

### Pré-requisitos
Antes de começar, certifique-se de ter instalado em sua máquina:
- [Java 21 JDK](https://www.oracle.com/java/technologies/downloads/#java21)
- [Maven](https://maven.apache.org/) (Opcional, pois o projeto possui o Wrapper `mvnw`)
- [PostgreSQL](https://www.postgresql.org/download/)

### Passo a Passo

1. **Clone o repositório:**
   ```bash
   git clone https://github.com/seu-usuario/FullStackTDE.git
   ```

2. **Acesse a pasta do projeto:**
   ```bash
   cd FullStackTDE
   ```

3. **Configure o Banco de Dados:**
   Crie um banco de dados PostgreSQL e atualize o arquivo `src/main/resources/application.properties` (se necessário) com suas credenciais:
   ```properties
   spring.datasource.url=jdbc:postgresql://localhost:5432/nome_do_seu_banco
   spring.datasource.username=seu_usuario
   spring.datasource.password=sua_senha
   ```

4. **Baixe as dependências e compile o projeto:**
   ```bash
   ./mvnw clean install
   ```

5. **Inicie o servidor Spring Boot:**
   ```bash
   ./mvnw spring-boot:run
   ```

O servidor será iniciado por padrão na porta `8080`. Você pode acessar a raiz do projeto em `http://localhost:8080`.

---

## 📚 Documentação da API (Swagger)

A API possui documentação automática gerada pelo **Springdoc OpenAPI**.
Com o servidor rodando, você pode acessar a interface interativa do Swagger UI e testar todos os endpoints diretamente pelo navegador:

📍 **Acesse:** `http://localhost:8080/swagger-ui/index.html` (ou a porta configurada)

> **Dica:** Para endpoints que exigem autenticação, faça o login no endpoint `/auth/login`, copie o token gerado e utilize o botão "Authorize" no Swagger para habilitar as requisições autenticadas.

---

## 🏗️ Estrutura do Projeto

A arquitetura do projeto segue o padrão clássico em camadas do Spring Boot:

```
src/main/java/com/unifan/FullStackTDE/
 ├── controller/       # Endpoints REST (Recebem requisições)
 ├── service/          # Regras de Negócio e Lógica principal
 ├── repository/       # Interfaces JPA (Acesso ao Banco de Dados)
 ├── model/            # Entidades JPA mapeadas para tabelas
 │   └── enums/        # Enumerações (Tipos de Questões, Roles, etc)
 ├── dto/              # Objetos de Transferência de Dados (Inputs e Responses)
 └── security/         # Configurações de Segurança, Filtros JWT e Auth
```

---

<div align="center">
  Feito com ☕ e muito código.
</div>
