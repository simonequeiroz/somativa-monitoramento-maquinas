# Monitoramento de Máquinas Industriais — CloudTech Solutions

API REST em **Java 21 + Spring Boot 4** para monitoramento de máquinas industriais: cadastro de máquinas, registro de dados de produção (consumo em kW, horário de acionamento, peças produzidas), status de funcionamento e histórico básico de produção e consumo.

Práticas DevOps aplicadas: versionamento com Git/GitHub (branches `main`, `develop`, `feature/*` e pull requests), testes automatizados com **JUnit 5 + MockMvc**, integração contínua com **GitHub Actions** e deploy em nuvem na **Railway** (via Dockerfile).

- **URL pública (Railway):** `https://<seu-projeto>.up.railway.app`  ← preencher após o deploy

## Estrutura

```
monitoramento-maquinas/
├── src/
│   ├── main/java/br/com/cloudtech/monitoramento/
│   │   ├── models/        Maquina.java, Producao.java
│   │   └── controller/    HomeController.java, MaquinaController.java, ProducaoController.java
│   └── test/java/...      MaquinaControllerTest.java, ProducaoControllerTest.java (MockMvc)
├── tests/                 thunder-client-collection.json (testes manuais)
├── Dockerfile             imagem usada no deploy da Railway
├── pom.xml
├── README.md
├── .gitignore
└── .github/workflows/pipeline.yml
```

## Endpoints

| Método | Endpoint | Descrição | Respostas |
|---|---|---|---|
| GET | `/` | Página inicial (boas-vindas + lista de endpoints) | 200 |
| GET | `/status` | Verifica se a aplicação está online (RF05) | 200 |
| GET | `/versao` | Versão da aplicação | 200 |
| GET | `/maquinas` | Lista as máquinas cadastradas (RF03) | 200 |
| GET | `/maquinas/{id}` | Consulta uma máquina | 200 / 404 |
| POST | `/maquinas/cadastro` | Cadastra uma máquina (RF01) | 201 / 400 |
| PUT | `/maquinas/{id}` | Atualiza uma máquina | 200 / 400 / 404 |
| DELETE | `/maquinas/{id}` | Exclui uma máquina | 204 / 404 |
| GET | `/producao` | Consulta os dados de produção (RF04) | 200 |
| GET | `/producao/{id}` | Consulta um registro de produção | 200 / 404 |
| GET | `/producao/maquina/{maquinaId}` | Produção de uma máquina | 200 / 404 |
| GET | `/producao/historico` | Histórico: consumo total (kW) e peças por máquina | 200 |
| POST | `/producao` | Registra dados de produção (RF02) | 201 / 400 |
| PUT | `/producao/{id}` | Atualiza um registro de produção | 200 / 400 / 404 |
| DELETE | `/producao/{id}` | Exclui um registro de produção | 204 / 404 |

**Cadastro de máquina** — `POST /maquinas/cadastro`
```json
{ "nome": "Máquina CNC 01", "tipo": "CNC", "setor": "Usinagem", "status": "em operação" }
```

**Registro de produção** — `POST /producao`
```json
{ "maquinaId": 1, "consumoKw": 12.5, "horarioAcionamento": "08:30", "pecasProduzidas": 150 }
```

**Status** — `GET /status`
```json
{ "status": "online", "mensagem": "Aplicação de monitoramento em execução" }
```

Os dados ficam em memória (a aplicação já inicia com 3 máquinas e 3 registros de produção de exemplo) e são reiniciados a cada novo deploy.

## Como executar

Pré-requisito: JDK 21 (`JAVA_HOME` configurado). O Maven Wrapper já está no projeto.

```bash
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
# acessar http://localhost:8080/status
```

Executar os testes automatizados e gerar o `.jar`:

```bash
./mvnw test
./mvnw package
java -jar target/monitoramento-maquinas-0.0.1-SNAPSHOT.jar
```

Testes manuais: no VS Code, abra o **Thunder Client → Collections → Import** e selecione `tests/thunder-client-collection.json`. Altere a variável `baseUrl` para a URL da Railway para testar em produção.

## Fluxo DevOps

```
feature/* ──PR──▶ develop ──PR──▶ main ──▶ GitHub Actions (build + testes + .jar) ──▶ Railway (deploy automático)
```

1. **Versionamento:** cada funcionalidade em uma branch `feature/*`, integrada em `develop` por pull request; `develop` vai para `main` quando estável.
2. **CI (GitHub Actions — `.github/workflows/pipeline.yml`):** a cada push/PR: checkout → Java 21 → dependências Maven → compilação → testes JUnit 5/MockMvc → geração do `.jar` (publicado como artefato, junto com o relatório dos testes).
3. **CD (Railway):** o serviço está ligado ao repositório GitHub; cada push na `main` gera um novo build pelo `Dockerfile` e publica a aplicação. A porta é lida da variável `PORT` (`server.port=${PORT:8080}`).
4. **Monitoramento:** o endpoint `/status` (e `/actuator/health`) é usado para verificar a disponibilidade; a Railway mostra logs e métricas do serviço.

## Respostas às perguntas

**a) Como o controle de versão contribui para a rastreabilidade do projeto?**
Cada alteração fica registrada em um commit com autor, data e mensagem descritiva. Com branches por funcionalidade e pull requests, é possível saber *o que* mudou, *quem* mudou, *quando* e *por quê*, comparar versões, revisar o código antes de integrar e voltar a uma versão anterior se um erro for introduzido.

**b) Qual é a importância dos testes automatizados em um processo de CI/CD?**
Eles validam automaticamente, a cada alteração, se os endpoints continuam respondendo com os dados e códigos HTTP corretos. Se um teste falha, o pipeline é interrompido e o erro é detectado antes de chegar à produção, sem depender de testes manuais repetitivos e sem padronização.

**c) Como o Docker ajuda a padronizar o ambiente da aplicação?**
O `Dockerfile` descreve exatamente a versão do Java, do Maven e os passos de build e execução. A mesma imagem roda igual na máquina do desenvolvedor e na Railway, eliminando o problema de "na minha máquina funciona" e diferenças de configuração entre servidores.

**d) Quais etapas foram automatizadas no pipeline?**
Download do código, configuração do Java 21, instalação das dependências Maven, compilação, execução dos testes JUnit 5/MockMvc, geração do `.jar` e publicação do `.jar` e do relatório de testes como artefatos. O deploy também é automático: a Railway gera uma nova versão a cada push na `main`.

**e) Como o monitoramento contribui para melhorar a disponibilidade da aplicação?**
O endpoint `/status` e os logs/métricas da Railway permitem perceber rapidamente quando a aplicação está fora do ar ou com erros, identificar a causa e agir (reiniciar, reverter o deploy, corrigir) antes que os usuários sejam muito afetados.

**f) Quais problemas poderiam ocorrer se o deploy continuasse sendo manual?**
Erros humanos (arquivo errado, passo esquecido, configuração diferente entre servidores), publicação de código sem testes, demora nas entregas, falta de registro de qual versão está em produção e dificuldade para voltar a uma versão estável.

**g) Como a equipe poderia melhorar o processo DevOps em uma próxima versão?**
Usar banco de dados persistente (PostgreSQL na Railway) com perfis de ambiente; proteger a branch `main` exigindo CI aprovado e revisão no PR; adicionar análise de qualidade e cobertura de testes (JaCoCo/SonarCloud); criar ambiente de homologação a partir da `develop`; configurar alertas de indisponibilidade; e versionar releases com tags.
