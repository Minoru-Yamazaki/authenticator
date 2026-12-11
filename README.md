# Authenticator API

Serviço centralizado de autenticação responsável por emitir e validar tokens JWT (RS256) para aplicações clientes. Expõe endpoints para registro, login, renovação de token e logout, além de verificação de identidade do usuário autenticado.

---

## Tecnologias

| Camada | Tecnologia |
|---|---|
| Runtime | Java 21 |
| Framework | Spring Boot 4.1.2 |
| Segurança | Spring Security + JJWT 0.12.6 (RS256) |
| Persistência | Spring Data JPA + MySQL 8 |
| Migrações | Flyway |
| Mapeamento | MapStruct 1.6.3 |
| Testes | JUnit 5 · Cucumber 7.20.1 · REST Assured 6.2.0 · Testcontainers |

---

## Arquitetura

O projeto segue **Clean Architecture** com separação explícita em três camadas:

```
br.com.authenticator
├── core
│   ├── domain          # Entidades, value objects, enums e exceções de domínio
│   └── application     # Casos de uso e portas (inbound/outbound)
├── inbound             # Controllers REST, DTOs, facades e mapeadores
└── infra               # Implementações: JPA, JWT, Spring Security, Flyway
```

A regra de dependência flui para dentro: `inbound` → `application` → `domain`. Nenhuma camada interna importa classes das camadas externas.

---

## Pré-requisitos

- Java 21+
- Docker (necessário para rodar os testes de integração via Testcontainers)
- MySQL 8 acessível (para ambiente local sem Docker)

---

## Configuração

Todas as propriedades sensíveis são controladas por variáveis de ambiente. Os valores padrão funcionam para desenvolvimento local.

| Variável | Padrão | Descrição |
|---|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/authenticator?...` | URL de conexão com o banco |
| `DB_USERNAME` | `root` | Usuário do banco |
| `DB_PASSWORD` | `admin` | Senha do banco |
| `JWT_PRIVATE_KEY_PATH` | `classpath:keys/private.pem` | Chave privada RSA (PEM) para assinar tokens |
| `JWT_PUBLIC_KEY_PATH` | `classpath:keys/public.pem` | Chave pública RSA (PEM) para verificar tokens |
| `JWT_ACCESS_TOKEN_EXPIRATION_MS` | `900000` | Expiração do access token (padrão: 15 min) |
| `JWT_REFRESH_TOKEN_EXPIRATION_MS` | `604800000` | Expiração do refresh token (padrão: 7 dias) |
| `JWT_ISSUER` | `authentication-service` | Claim `iss` do JWT |
| `JWT_AUDIENCE` | `authenticator-api` | Claim `aud` do JWT |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000` | Origins permitidas (separadas por vírgula) |

---

## Executando localmente

```bash
# 1. Suba um MySQL local (ou ajuste DB_URL para apontar ao seu)
# 2. As migrações Flyway são executadas automaticamente na inicialização

./mvnw spring-boot:run
```

A aplicação inicia na porta `8080`.

---

## API

### Autenticação

#### `POST /auth/register`

Registra um novo usuário. O papel `USER` é atribuído por padrão.

**Request**
```json
{
  "name": "Alice Silva",
  "email": "alice@example.com",
  "password": "Secret123"
}
```

**Regras de senha:** mínimo 8 caracteres, pelo menos uma letra maiúscula e um dígito.

**Response `201 Created`**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "name": "Alice Silva",
  "email": "alice@example.com",
  "roles": ["USER"]
}
```

---

#### `POST /auth/login`

Autentica com e-mail e senha. Retorna um par de tokens.

**Request**
```json
{
  "email": "alice@example.com",
  "password": "Secret123"
}
```

**Response `200 OK`**
```json
{
  "accessToken": "<JWT RS256>",
  "refreshToken": "<token opaco base64url>"
}
```

O `accessToken` expira em 15 minutos. O `refreshToken` expira em 7 dias.

---

#### `POST /auth/refresh`

Emite um novo par de tokens a partir de um refresh token válido. O token usado é **revogado imediatamente** após a troca (rotação). Reutilizar um token já consumido revoga toda a família de sessão (detecção de roubo de token).

**Request**
```json
{
  "refreshToken": "<token opaco base64url>"
}
```

**Response `200 OK`** — mesmo formato de `/auth/login`.

---

#### `POST /auth/logout`

Revoga o refresh token e toda a sua família de sessão. A operação é idempotente — chamar duas vezes com o mesmo token não retorna erro.

**Request**
```json
{
  "refreshToken": "<token opaco base64url>"
}
```

**Response `204 No Content`**

---

### Usuário

#### `GET /users/user`

Retorna o perfil do usuário autenticado. Requer `Authorization: Bearer <accessToken>`.

**Response `200 OK`**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "name": "Alice Silva",
  "email": "alice@example.com",
  "roles": ["USER"]
}
```

---

### Erros

Todas as respostas de erro seguem **RFC 9457 — Problem Details**.

**Exemplo de erro de domínio:**
```json
{
  "type": "urn:authentication-service:email-conflict",
  "title": "Email already in use",
  "status": 409,
  "detail": "An account with this email already exists.",
  "code": "COD-005"
}
```

**Exemplo de erro de validação:**
```json
{
  "type": "urn:authentication-service:validation-error",
  "title": "Validation failed",
  "status": 422,
  "detail": "password: Password must be at least 8 characters"
}
```

#### Tabela de erros de domínio

| Código | HTTP | Situação |
|---|---|---|
| `COD-001` | 404 | Usuário não encontrado pelo ID |
| `COD-002` | 401 | Credenciais inválidas (e-mail ou senha incorretos) |
| `COD-003` | 401 | Reuso de refresh token detectado — toda a sessão foi revogada |
| `COD-004` | 422 | Senha não atende à política de segurança |
| `COD-005` | 409 | E-mail já cadastrado |
| `COD-006` | 422 | Formato de e-mail inválido |

---

## Testes

### Unitários

```bash
./mvnw test -Dtest="EmailTest"
```

### Integração (Cucumber + REST Assured)

Requer **Docker em execução**. O Testcontainers sobe um container MySQL 8 automaticamente antes dos cenários e o derruba ao final.

```bash
./mvnw test -Dtest=CucumberSuite
```

Os relatórios são gerados em `target/cucumber-reports/`:
- `report.html` — relatório visual navegável
- `report.json` — saída para integração com CI

#### Cenários cobertos

| Feature | Cenários |
|---|---|
| Registro | Sucesso · E-mail duplicado · Senha sem maiúscula · Senha curta · E-mail inválido |
| Login | Sucesso · Senha errada · E-mail inexistente |
| Refresh | Sucesso · Rotação (token antigo revogado) · Token inválido |
| Logout | Sucesso · Idempotência · Token inutilizável após logout |
| Perfil (`/users/user`) | Com token válido · Sem token · Token inválido |

---

## Segurança

- Tokens assinados com **RSA 256** — a chave privada nunca sai do serviço.
- Refresh tokens são armazenados como hash **SHA-256**; o valor bruto não persiste.
- Rotação obrigatória a cada renovação com detecção de reuso por família de sessão.
- Sessões **stateless** — sem estado em memória ou cookie.
- Erros de autenticação retornam mensagens genéricas para evitar enumeração de usuários.
