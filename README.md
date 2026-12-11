# applytrack-mcp

[![CI](https://github.com/silasyudi/applytrack-mcp/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/silasyudi/applytrack-mcp/actions/workflows/ci.yml)
[![Coverage](https://codecov.io/gh/silasyudi/applytrack-mcp/graph/badge.svg)](https://codecov.io/gh/silasyudi/applytrack-mcp)
[![Release](https://img.shields.io/github/v/release/silasyudi/applytrack-mcp)](https://github.com/silasyudi/applytrack-mcp/releases/latest)
[![License](https://img.shields.io/github/license/silasyudi/applytrack-mcp)](LICENSE)

MCP server to track job applications by chatting with an AI assistant such as Claude. Tool descriptions and messages are in Brazilian Portuguese.

Servidor MCP para registrar e acompanhar candidaturas a vagas de emprego conversando com uma IA, como o
Claude. Ele guarda a vaga, os requisitos e as etapas de cada processo, e calcula o status a partir das etapas.

## Casos de uso

A IA consulta as candidaturas registradas e responde perguntas que exigem cruzar várias delas, sem planilha. Por exemplo:

**Registrar e atualizar**

- "Me candidatei nessa vaga pelo LinkedIn hoje" (com o anúncio colado). A IA extrai empresa, cargo, contrato, faixa
  salarial, modelo de trabalho, local e requisitos
- "Marcaram a entrevista técnica da Acme para quinta às 14h"
- "Recebi um teste técnico da Beta para entregar até sexta"
- "Fiz o fit cultural hoje, ficaram de responder até segunda"
- "Passei na técnica da Acme", "Fui reprovado no teste da Beta", "Desisti da vaga da Gama"
- "Recebi uma proposta da Acme"

**Acompanhar**

- "Quantas entrevistas tenho marcadas esta semana?"
- "Há quanto tempo estou esperando feedback das entrevistas?"
- "Quais etapas estão esperando por mim?"
- "Quais empresas prometeram retorno e já passaram do prazo?"
- "Quais candidaturas estão sem resposta há mais de duas semanas?"
- "Quantos dos processos em andamento são remotos?"
- "Quais processos ativos são híbridos e em que cidade?"
- "Me dá um resumo dos processos em andamento"

**Consultar e analisar**

- "Já me candidatei na Acme?" ou "Já me candidatei nessa vaga?" (com o link ou o anúncio)
- "Em quais vagas me candidatei este mês?"
- "Quais vagas pedem RabbitMQ? E quais têm Kafka só como desejável?"
- "Quais tecnologias mais aparecem nas vagas em que me candidatei?"
- "Quantas candidaturas fiz por plataforma, e em quais cheguei mais longe?"
- "Quais vagas são PJ e qual a faixa salarial de cada uma?"

**Preparar**

- "Tenho entrevista técnica na Acme amanhã. Revise comigo os requisitos e a descrição da vaga"
- "O que anotei sobre o processo da Beta?"
- "Quais requisitos obrigatórios aparecem nas vagas e eu ainda não domino?" (contando para a IA o que você já sabe)

## Modelo

Cada candidatura tem uma vaga e um processo.

- Vaga: empresa, cliente final, cargo, senioridade, contrato, faixa salarial, modelo de trabalho (remoto, híbrido ou
  presencial), local, link, descrição e requisitos
- Processo: plataforma, data da candidatura, situação, observações e etapas

As etapas têm nome livre, datas opcionais e um destes estados.

| Estado | Significado |
|---|---|
| `SCHEDULED` | Marcada, ou teste recebido para fazer |
| `AWAITING_FEEDBACK` | Feita ou entregue, esperando retorno |
| `PASSED` | Aprovado |
| `FAILED` | Reprovado |
| `CANCELLED` | Cancelada |

O status, quem precisa agir e a data da última atividade são calculados pelas etapas. Por exemplo, uma entrevista
marcada gera `Próxima etapa: Entrevista técnica em 2026-12-03`.

A situação (`ACTIVE`, `OFFER`, `HIRED`, `REJECTED`, `WITHDRAWN` ou `CLOSED`) é sempre informada pelo usuário. Uma etapa
reprovada não muda a situação.

## Formatos

O servidor roda na sua máquina e guarda os dados num DynamoDB, em um destes formatos:

- **Local (padrão)**: DynamoDB Local num contêiner Docker. Não precisa de conta na AWS.
- **AWS**: tabela no DynamoDB da AWS, criada com Terraform (`infra/`). Os dados ficam fora do seu computador e
  disponíveis para automações na nuvem. Com a capacidade provisionada em 25 leituras e 25 escritas por segundo, fica
  dentro da cota gratuita. Ativado pelo perfil `aws` do Spring.

## Requisitos

- Java 25
- Um cliente compatível com MCP, como Claude Desktop ou Claude Code
- Formato local: Docker
- Formato AWS: uma conta na AWS, a [AWS CLI](https://aws.amazon.com/cli/) e o [Terraform](https://developer.hashicorp.com/terraform/install) 1.10 ou mais novo

## Instalação

### Pelo release (recomendado)

Baixe o zip da versão mais recente em [Releases](https://github.com/silasyudi/applytrack-mcp/releases/latest) e
extraia numa pasta fixa. Ele traz o `applytrack-mcp.jar` e o `compose.yaml`. Para o formato AWS, você também vai
precisar da pasta `infra/` do repositório.

### Pelo código-fonte

Indicado para quem quer modificar o projeto.

```shell
git clone https://github.com/silasyudi/applytrack-mcp.git
cd applytrack-mcp
./mvnw package -DskipTests
```

No Windows, use `.\mvnw.cmd package -DskipTests`. O JAR é gerado em `dist/applytrack-mcp.jar` e o `compose.yaml` fica
na raiz do projeto.

## Configuração

Configure o banco de dados de um dos formatos e depois o cliente de IA.

### Banco de dados local

Na pasta do `compose.yaml`, suba o DynamoDB Local.

```shell
docker compose up -d
```

Ele roda na porta 8000, acessível só pela própria máquina, e volta a subir sempre que o Docker inicia. A tabela é
criada no primeiro uso.

### Banco de dados na AWS

As credenciais vêm dos perfis da AWS CLI (`~/.aws/config`; no Windows, `%USERPROFILE%\.aws\config`). Os comandos
abaixo usam um perfil com permissão de administrador, aqui chamado `admin`; troque pelo nome do seu. A região padrão é
`us-east-2`.

1. Crie o bucket do estado do Terraform. É feito uma vez só.

   ```shell
   cd infra/bootstrap
   export AWS_PROFILE=admin            # PowerShell: $env:AWS_PROFILE = 'admin'
   terraform init
   terraform apply
   ```

2. Copie `infra/backend.hcl.example` para `infra/backend.hcl` e coloque nele o nome do bucket que o passo anterior
   mostrou no output `bucket`.

3. Crie a tabela e o papel IAM do servidor, que só tem acesso a essa tabela.

   ```shell
   cd ..
   terraform init "-backend-config=backend.hcl"
   terraform apply
   ```

4. Crie o perfil `applytrack-server` em `~/.aws/config`. Ele assume o papel do servidor a partir do seu perfil, com
   o ARN do output `local_server_role_arn`.

   ```ini
   [profile applytrack-server]
   role_arn = arn:aws:iam::<id-da-conta>:role/applytrack-local-server
   source_profile = admin
   region = us-east-2
   ```

   Confira com `aws dynamodb describe-table --table-name job-applications --profile applytrack-server`.

5. No cliente de IA, acrescente `--spring.profiles.active=aws` depois do caminho do JAR, como nos exemplos abaixo.

O servidor usa as credenciais do perfil de origem (`source_profile`). Se elas forem temporárias, como as do
`aws login` ou do IAM Identity Center, renove-as quando expirarem.

Para usar outra região, mude-a em `infra/versions.tf` e `infra/bootstrap/main.tf` (ou na variável `region`) e informe
ao servidor com `--applytrack.dynamodb.region=<região>`. Para outro perfil, use `--applytrack.dynamodb.profile=<perfil>`.

### Cliente de IA

Abaixo está a configuração para o Claude. Em outros clientes compatíveis com MCP, consulte a documentação do cliente
para adicionar um servidor stdio que execute `java -jar` com o caminho do `applytrack-mcp.jar`.

#### Claude

O Claude inicia o servidor executando `java -jar` com o caminho do JAR. Por isso, informe o caminho absoluto do
`applytrack-mcp.jar`, já que o Claude não roda na pasta do projeto. Se `java -version` não mostrar a versão 25, troque
`java` pelo caminho completo do executável do Java 25.

##### Claude Desktop

Abra `Configurações > Aplicativo para Desktop > Extensões > Servidores MCP locais > Editar Configuração`. Se essa opção
não aparecer, ative antes o modo de desenvolvedor em `Ajuda > Solução de problemas > Ativar modo de desenvolvedor`.

O botão abre o `claude_desktop_config.json`. Prefira abrir por ele, porque no Windows a pasta muda conforme a forma de
instalação do Claude Desktop. Os locais mais comuns são estes:

- Windows, instalador do site: `%APPDATA%\Claude\claude_desktop_config.json`
- Windows, versão empacotada (Microsoft Store ou MSIX): `%LOCALAPPDATA%\Claude-Data\claude_<id>\claude_desktop_config.json`
- macOS: `~/Library/Application Support/Claude/claude_desktop_config.json`

Adicione o `applytrack` dentro de `mcpServers`, mantendo o que já existir no arquivo, e reinicie o Claude Desktop por
completo, inclusive o ícone da bandeja.

```json
{
  "mcpServers": {
    "applytrack": {
      "command": "java",
      "args": ["-jar", "C:\caminho\applytrack-mcp.jar"]
    }
  }
}
```

No formato AWS, os `args` ficam `["-jar", "C:\caminho\applytrack-mcp.jar", "--spring.profiles.active=aws"]`.

##### Claude Code

```shell
# Formato local
claude mcp add applytrack --scope user -- java -jar /caminho/applytrack-mcp.jar

# Formato AWS
claude mcp add applytrack --scope user -- java -jar /caminho/applytrack-mcp.jar --spring.profiles.active=aws
```

## Tools

| Tool | Descrição |
|---|---|
| `register_job_application` | Registra uma candidatura |
| `search_job_applications` | Busca por empresa, cliente final, cargo, local, descrição ou requisito, ou lista todas |
| `get_job_application` | Retorna uma candidatura completa |
| `update_job_application` | Altera os campos informados |
| `add_job_application_step` | Adiciona uma etapa |
| `update_job_application_step` | Altera uma etapa pelo nome |
| `delete_job_application` | Remove uma candidatura |

Datas no formato `AAAA-MM-DD`. A data da candidatura e a conclusão de uma etapa não podem ser futuras.

## Dados

O log fica em `~/.applytrack-mcp/applytrack-mcp.log`, nos dois formatos.

### Local

Os dados ficam no volume Docker `applytrack-mcp_dynamodb-data`.

Backup

```shell
docker compose stop
docker compose cp dynamodb:/data ./backup
docker compose start
```

Restauração

```shell
docker compose stop
docker compose cp ./backup/shared-local-instance.db dynamodb:/data/
docker compose start
```

Remoção de todos os dados

```shell
docker compose down -v
```

### Na AWS

A tabela tem recuperação para um ponto no tempo (últimos 35 dias) e proteção contra exclusão. Para restaurar, use
`Restaurar para um ponto no tempo` no console do DynamoDB, que cria uma tabela nova com os dados daquele momento.

Para apagar tudo, mude `deletion_protection_enabled` para `false` em `infra/dynamodb.tf` e rode `terraform apply` e
depois `terraform destroy` na pasta `infra`. O bucket do estado fica, de propósito: apague-o pelo console se quiser.

## Problemas comuns

- "Banco de dados da AWS indisponível": o login da AWS expirou ou as credenciais não foram configuradas. Renove o login
  do perfil que a mensagem indica (por exemplo, `aws login --profile admin`), sem reiniciar o servidor. Se continuar,
  confira a conexão com a internet e o `describe-table` do passo 4.
- "Banco de dados indisponível em http://localhost:8000": o Docker está fechado ou o contêiner parou. Rode
  `docker compose up -d` na pasta do `compose.yaml`, sem reiniciar o servidor.
- Tools não aparecem no Claude: confira o caminho do JAR e a versão do Java (`java -version`) e reinicie o cliente.
- `dist/applytrack-mcp.jar` não atualiza depois do build: o Windows trava o arquivo enquanto o servidor roda. Feche o cliente e gere o
  JAR de novo.

## Desenvolvimento

```shell
./mvnw test     # testes unitários
./mvnw verify   # testes unitários e de integração, com Docker
```

Os testes de integração usam um DynamoDB Local próprio (Testcontainers) e chamam o JAR por stdio. O `verify`
também gera o relatório de cobertura em `target/site/jacoco/index.html`. O GitHub Actions roda o mesmo comando a cada
PR e a cada push na `main`.

Estrutura (arquitetura hexagonal)

- `domain`: modelo e regras, sem framework
- `application`: casos de uso e porta do repositório
- `adapter`: tools MCP (Spring AI) e DynamoDB (AWS SDK). As tools chamam o serviço direto, sem porta de entrada
- `config`: beans do Spring

Fora do código Java, `infra/` tem a infraestrutura da AWS em Terraform.

## Licença

[MIT](LICENSE)
