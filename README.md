# ERP Gestão

ERP web multiempresa em desenvolvimento, criado para organizar revendas, empresas clientes, lojas e produtos em uma única plataforma. O projeto combina uma API REST em Spring Boot com um frontend React e autenticação centralizada pelo Keycloak.

> Projeto de portfólio desenvolvido para demonstrar práticas de desenvolvimento backend e frontend, modelagem de domínio, controle de acesso por organização e persistência versionada.

## Visão geral

O sistema segue esta hierarquia:

```text
Revenda
  └── Cliente
        └── Loja
              └── Produto
```

Cada loja funciona como um limite de dados para os produtos. O acesso é controlado pela combinação entre a role presente no token JWT e o vínculo do usuário com a revenda ou o cliente.

## Funcionalidades atuais

- Cadastro e consulta de revendas.
- Cadastro, consulta e alteração de status de clientes.
- Cadastro e consulta de lojas vinculadas a clientes.
- Vínculo de usuários a revendas e clientes.
- Controle de acesso organizacional com Keycloak e Spring Security.
- Cadastro e edição de produtos por loja, inclusive remoção de campos opcionais.
- Gestão de preço de venda e estoque mínimo, com proteção contra edições concorrentes.
- Dashboard com indicadores reais da loja.
- Administração de revendas, clientes, lojas e vínculos pela interface.
- Estoque por produto e loja, com entradas, saídas e histórico.
- Recebimento de vendas e cancelamentos com proteção contra reenvios.
- Listagem paginada de produtos.
- Busca de produtos.
- Consulta de produto por identificador.
- Validação de dados e tratamento padronizado de erros.
- Migrations de banco de dados com Flyway.
- Testes unitários, de camada web, persistência, autorização e migrations.

## Tecnologias

### Backend

- Java 21
- Spring Boot
- Spring Web
- Spring Data JPA / Hibernate
- Spring Security OAuth2 Resource Server
- PostgreSQL
- Flyway
- Bean Validation
- JUnit, Mockito e AssertJ

### Frontend

- React
- TypeScript
- Vite
- Material UI
- React Router
- Keycloak JavaScript Adapter

### Infraestrutura

- Docker Compose
- PostgreSQL para a aplicação
- PostgreSQL dedicado para o Keycloak
- Keycloak

## Arquitetura

O backend é organizado por domínio, mantendo as responsabilidades separadas:

```text
Controller → Service → Repository → PostgreSQL
     DTOs ↔ Mapper ↔ Entity
```

Essa estrutura facilita a evolução por módulo e mantém as regras de negócio no serviço, em vez de concentrá-las nos controllers.

Os principais domínios são:

- `revenda`: organizações que comercializam o ERP;
- `cliente`: empresas atendidas por uma revenda;
- `loja`: estabelecimentos operacionais de um cliente;
- `produto`: catálogo de produtos separado por loja;
- `estoque`: saldos, movimentações e recebimento de vendas;
- `gestao`: consultas agregadas, preços e estoque mínimo;
- `administracao`: edição de organizações e gestão dos vínculos;
- `user`: usuários e seus vínculos organizacionais;
- `shared`: segurança, configuração e tratamento de exceções.

## Como executar localmente

### Pré-requisitos

- JDK 21;
- Docker e Docker Compose;
- Node.js 22 ou superior;
- npm.

### 1. Configurar variáveis de ambiente

O arquivo `.env` não deve ser versionado. Crie uma cópia do exemplo:

```bash
cp .env.example .env
```

Revise os valores locais antes de iniciar os containers.

### 2. Iniciar PostgreSQL e Keycloak

```bash
docker compose up -d
```

O Compose inicia dois bancos PostgreSQL separados e uma instância do Keycloak. A API usa o banco principal; o Keycloak usa seu próprio banco.

### 3. Configurar o Keycloak

No Keycloak local, configure:

1. o realm `erp`;
2. o client utilizado pelo frontend;
3. o client `erp-api`;
4. as roles `OWNER`, `ADMIN_REVENDA` e `ADMIN_CLIENTE`;
5. usuários de teste e seus vínculos organizacionais.

O frontend espera o Keycloak em `http://localhost:8081`. Os detalhes do ambiente podem ser ajustados na configuração local do projeto.

### 4. Executar a API

Na raiz do projeto:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

A API fica disponível, por padrão, em `http://localhost:8082`. As migrations do Flyway são executadas automaticamente na inicialização.

### 5. Executar o frontend

Em outro terminal:

```bash
cd erp_frontend
npm install
npm run dev
```

Para personalizar o Keycloak, copie `erp_frontend/.env.example` para
`erp_frontend/.env` e ajuste os valores. Essas variáveis são públicas e não devem
conter senhas. Em produção, são incorporadas durante o build do frontend.

O proxy `/api` do Vite funciona no desenvolvimento. Ao publicar o frontend,
configure o servidor web para encaminhar `/api/*` à API, removendo o prefixo
`/api`, e servir `index.html` nas rotas da aplicação. Configure também as URLs
de redirecionamento do client `erp-frontend` no Keycloak para o domínio publicado.

O Vite informa no terminal o endereço local do frontend, normalmente `http://localhost:5173`.

## Testes e qualidade

Para executar os testes do backend:

```bash
docker compose --profile test up -d --wait postgres-test
./mvnw test
```

O banco de testes é separado do banco da aplicação, usa a porta `55439` e
armazenamento temporário, descartado quando o container é parado. As variáveis
`ERP_TEST_DB_URL`, `ERP_TEST_DB_USERNAME` e `ERP_TEST_DB_PASSWORD` permitem
usar outro banco exclusivo para testes.

Produtos são listados como ativos por padrão; `?ativo=false` lista os inativos.
`PATCH /lojas/{lojaId}/produtos/{produtoId}/status` exige um corpo JSON como
`{"ativo": false}` ou `{"ativo": true}`. Repetir a requisição mantém o estado
solicitado. A tela de produtos permite filtrar a situação e inativar ou reativar.

Para validar o frontend:

```bash
cd erp_frontend
npm run lint
npm test
npm run build
```

A CI executa os testes de backend e os testes de interface, lint e build do frontend. Os testes de interface cobrem recuperação de movimentação pendente, filtros, conflito de preço, troca de contexto e administração.

Os testes do backend cobrem regras de negócio, endpoints HTTP, constraints de persistência, migrations, autorização organizacional e tratamento de exceções.

## Segurança e isolamento

O token JWT identifica o usuário pelo `sub` do Keycloak. As roles indicam o tipo de operação permitida, enquanto as tabelas de vínculo determinam quais revendas, clientes e lojas podem ser acessados.

Por exemplo, possuir `ADMIN_REVENDA` não permite acessar automaticamente dados de qualquer revenda. O usuário também precisa estar vinculado à revenda correspondente.

Essa separação evita que trocar um identificador na URL seja suficiente para acessar dados de outra organização.

## Exemplos de endpoints

```text
GET  /revendas
POST /revendas

GET  /revendas/{revendaId}/clientes
POST /revendas/{revendaId}/clientes

GET  /revendas/{revendaId}/clientes/{clienteId}/lojas
POST /revendas/{revendaId}/clientes/{clienteId}/lojas

GET  /lojas/{lojaId}/produtos
POST /lojas/{lojaId}/produtos
GET  /lojas/{lojaId}/produtos/buscar?busca=...
GET  /lojas/{lojaId}/produtos/{produtoId}
```

As rotas protegidas exigem um token válido emitido pelo Keycloak.

## Gestão disponível na interface

- **ADMIN_CLIENTE:** produtos, estoque e preços, histórico de movimentações, consulta das vendas recebidas e dashboard da loja.
- **ADMIN_REVENDA:** clientes, lojas e vínculos de usuários, com edição, consulta de inativos e reativação.
- **OWNER:** cadastro, edição e situação de revendas, vínculo e revogação de administradores de revenda.

As roles são as do client `erp-api` no Keycloak. Um OWNER não recebe automaticamente acesso operacional às lojas. A conta deve existir no Keycloak e possuir a role apropriada; a tela de vínculos usa o identificador `sub` e não cria senhas nem contas de login. Para uma loja inativa sob um cliente inativo, reative primeiro o cliente.

O cadastro de produtos admite substituição completa via `PUT /lojas/{lojaId}/produtos/{produtoId}`. Campos opcionais `gtin` e `cest` podem ser removidos com `null`; o PATCH antigo mantém sua semântica de atualização parcial.

Em **Estoque e preços**, consulte produtos inclusive sem movimentação, filtre ativos/inativos, saldo negativo, zerado e abaixo do mínimo. Cada produto permite entrada/saída com motivo, histórico, preço de venda e estoque mínimo. Preço ausente é diferente de preço zero. O saldo mínimo não bloqueia vendas ou saídas: serve para acompanhamento de reposição.

As movimentações manuais guardam a identificação e o conteúdo no armazenamento local do navegador, separados por usuário, loja e produto, antes do envio. Em falhas, reabrir a mesma tela permite confirmar o envio com a mesma identificação. Não limpe os dados do navegador sem conferir o histórico de operações pendentes. Isso protege o formulário do ERP; não substitui a futura fila offline do PDV.

Preços e mínimos usam versão otimista: uma edição desatualizada retorna 409. Recarregue a página, confira o valor atual e reaplique a alteração. A migration V7 acrescenta a tabela de parâmetros, com data e usuário da última alteração, sem alterar migrations anteriores.

As vendas recebidas continuam representando o efeito no estoque. A interface é de consulta, com filtro de situação, busca por identificador e detalhes dos produtos. Não calcula faturamento usando o preço atual dos produtos. Cancelamentos vêm da integração; não há botão de cancelamento comercial ou operação de caixa no ERP.

O [contrato OpenAPI dos novos endpoints](docs/openapi-gestao.json) pode ser importado em ferramentas de documentação/API. Ele cobre esta expansão, não substitui a documentação das rotas anteriores.

## Publicação em nuvem

O ERP é uma aplicação web na nuvem. O futuro PDV será um projeto local separado, consumindo a API; não faz parte deste repositório.

Foram incluídos Dockerfiles da API e do frontend, proxy Nginx e `compose.cloud.yaml`. O Compose de nuvem pressupõe PostgreSQL e Keycloak externos e um proxy de entrada com HTTPS. A porta HTTP do frontend fica vinculada apenas a `127.0.0.1`; a API não publica porta no host.

1. Copie `deploy/cloud.env.example` para `deploy/cloud.env` e configure os endereços e segredos reais. O arquivo `.env` de publicação é ignorado pelo Git.
2. Configure o Keycloak para emitir tokens com audiência `erp-api`, além das roles desse client. Em produção a API valida emissor e audiência.
3. Cadastre no client público `erp-frontend` as URLs de redirecionamento e origens do domínio HTTPS publicado; use Authorization Code com PKCE, sem segredo no frontend.
4. Confira a configuração e construa os containers:

```bash
docker compose --env-file deploy/cloud.env -f compose.cloud.yaml config --quiet
docker compose --env-file deploy/cloud.env -f compose.cloud.yaml build
```

5. Após configurar HTTPS, banco, backups e autenticação, inicie a versão revisada:

```bash
docker compose --env-file deploy/cloud.env -f compose.cloud.yaml up -d
```

A inicialização da API aplica migrations. Faça backup e valide a atualização em homologação antes de apontar para um banco de produção. As variáveis `VITE_*` são incorporadas na construção da imagem: alterar o endereço do Keycloak exige reconstruir o frontend. O exemplo de conexão PostgreSQL usa verificação TLS completa; ajuste a cadeia de confiança ao certificado do provedor.

A configuração não provisiona uma conta de nuvem, domínio, certificado, banco gerenciado ou servidor de identidade. O Keycloak do `docker-compose.yaml` original continua destinado ao desenvolvimento (`start-dev`).

## Validação da expansão de gestão

- Backend: 126 testes aprovados, sem falhas ou erros, com PostgreSQL exclusivo de testes e migrations aplicadas nesse banco.
- Frontend: 8 testes aprovados (Vitest e Testing Library), lint e build concluídos.
- Dependências frontend: correções compatíveis aplicadas; a auditoria npm desta execução retornou zero vulnerabilidades conhecidas.
- Configuração do Compose de nuvem validada; referências e parâmetros do contrato OpenAPI conferidos.

Os testes de interface usam ambiente DOM simulado e API simulada; não substituem homologação com Keycloak e navegador reais. As imagens Docker de publicação não foram construídas nesta validação e nenhuma publicação em nuvem foi realizada.

## Evoluções ainda fora desta entrega

- Fornecedores, compras e contas a pagar/receber.
- Modelo comercial completo de vendas, pagamentos e conciliação.
- Emissão e integração fiscal.
- PDV local, catálogo offline, terminais e fila de sincronização.
- Autenticação específica para terminais do PDV e contrato comercial da integração.
- Monitoramento operacional, restauração de backups testada e homologação da infraestrutura escolhida.

## Sobre o projeto

Este projeto está em evolução. As funcionalidades descritas como atuais representam o que já foi estruturado no código; os itens de próximos passos fazem parte do planejamento técnico. A proposta é evoluir o ERP de forma incremental, mantendo separação de responsabilidades, validação, testes e isolamento entre organizações.

## Estoque e integração com o futuro PDV

Consulte o [relatório de implementação do estoque](docs/RELATORIO_ESTOQUE.md) para as regras, endpoints, exemplos e limites da integração.
