# ♻️ Mandabaa — Plataforma de Gestão e Incentivo à Reciclagem de PET

**Disciplina:** Engenharia de Software | DCX — UFPB  
**Arquitetura:** Monólito Modular em Camadas (Java 21 + Spring Boot 3.3.5 + Spring Security 6 / JWT + PostgreSQL 15 + HTML/CSS/JS)  
**Qualidade e Testes:** **157/157 testes automatizados passando** (Unitários JUnit 5 + Mockito, `@WebMvcTest` de rotas/segurança e Testes de Integração reais `@SpringBootTest` com banco relacional)

> 📓 **Notion do Projeto (Sprints e Atas para Avaliação):**  
> 👉 [**Acessar Projeto Mandabaa no Notion**](https://app.notion.com/p/Projeto-de-ES-Mandabaa-906b0fedbbb782d9b4a101433f45f950?source=copy_link) — *todas as Sprints, acompanhamentos e atas de Sprint Review e Sprint Retrospective estão organizados no Notion da equipe.*

---

## 📌 Entregáveis da Disciplina (Acesso Rápido para Avaliação)

> Todos os artefatos solicitados nos roteiros da disciplina (Sprints 5, 5.1 e 6) estão organizados nos links abaixo.  
> 👉 Para a **Matriz de Rastreabilidade completa** (User Story → Código → Testes → Roteiro → Checklist DoD), abra [**`docs/README.md`**](docs/README.md).

| Entregável Solicitado | Onde Encontrar no Repositório |
| :--- | :--- |
| **1. Backlog Atualizado (Seleção das USs da Sprint 6)** | [**`docs/BACKLOG-ATUALIZADO-SPRINT-6.md`**](docs/BACKLOG-ATUALIZADO-SPRINT-6.md) *(Sprint 5: [`backlog-sprint5.md`](docs/backlog-sprint5.md))* |
| **2. Código da Aplicação** | Backend: [`src/main/java/com/mandabaa/`](src/main/java/com/mandabaa/) • Frontend: [`src/main/resources/static/`](src/main/resources/static/) |
| **3. Código dos Testes de Unidade e Integração (`157/157`)** | Unitários e Web (145): [`src/test/java/com/mandabaa/`](src/test/java/com/mandabaa/) • Integração com banco (12): [`src/test/java/com/mandabaa/integracao/`](src/test/java/com/mandabaa/integracao/) • Evidência: [`sprint6-pessoa5-mvn-test.txt`](docs/registros-ia/evidencias/sprint6-pessoa5-mvn-test.txt) |
| **4. Roteiros do Teste de Aceitação (US01–US08)** | [**`docs/roteiros-aceitacao/`**](docs/roteiros-aceitacao/README.md) — [US01](docs/roteiros-aceitacao/us01-roteiro-aceitacao.md) • [US02](docs/roteiros-aceitacao/us02-roteiro-aceitacao.md) • [US03](docs/roteiros-aceitacao/us03-roteiro-aceitacao.md) • [US04](docs/roteiros-aceitacao/us04-roteiro-aceitacao-ofertas-empresas.md) • [US05](docs/roteiros-aceitacao/us05-roteiro-aceitacao.md) • [US08 + Segurança](docs/roteiros-aceitacao/us08-roteiro-aceitacao-verificacao-e-seguranca.md) |
| **5. Checklists de Aceite — Definition of Done (DoD)** | [**`docs/checklists-aceite/`**](docs/checklists-aceite/README.md) — [US01](docs/checklists-aceite/us01-checklist-aceite.md) • [US02](docs/checklists-aceite/us02-checklist-aceite.md) • [US03](docs/checklists-aceite/us03-checklist-aceite.md) • [US04](docs/checklists-aceite/us04-checklist-aceite-ofertas-empresas.md) • [US05](docs/checklists-aceite/us05-checklist-aceite.md) • [US08 + Segurança](docs/checklists-aceite/us08-checklist-aceite-verificacao-e-seguranca.md) |
| **6. Relatório de Testes de Integração e Validação (Sprint 6)** | [**`docs/RELATORIO-TESTES-INTEGRACAO-E-VALIDACAO-SPRINT-6.md`**](docs/RELATORIO-TESTES-INTEGRACAO-E-VALIDACAO-SPRINT-6.md) |
| **7. Registros de Uso de IA, Revisão Humana e Evidências TDD** | [**`docs/registros-ia/`**](docs/registros-ia/README.md) *(RED / GREEN / REFACTOR + simulação de mutações)* |
| **8. Sprints e Atas (Sprint Review e Retrospective)** | [**Notion do Projeto Mandabaa**](https://app.notion.com/p/Projeto-de-ES-Mandabaa-906b0fedbbb782d9b4a101433f45f950?source=copy_link) *(todas as Sprints e atas organizadas no Notion)* |

---

## 🎯 Sobre o Projeto

O **Mandabaa** conecta cidadãos que descartam garrafas PET a cooperativas de reciclagem e empresas parceiras (alinhado às **ODS 11 e 12** da ONU). O cidadão localiza pontos verificados, registra entregas de PET, acumula pontos rastreáveis (**1 kg = 50 pontos** • **100 pontos = R$ 2,00**) e troca por cupons de desconto ou solicitações de cashback via PIX, enquanto empresas gerenciam ofertas, validam cupons no caixa e acompanham seu impacto ambiental em um Certificado ESG.

---

## 🚀 Como Rodar da Forma Mais Simples

### 1. Subir o Sistema + PostgreSQL no Navegador (1 comando)
Com o **Docker Desktop** aberto, execute na raiz do projeto:

```powershell
docker compose up --build
```

* **Portal do Cidadão:** `http://localhost:8088/index.html`
* **Portal B2B de Empresas:** `http://localhost:8088/empresa.html`

> **Alternativa pelo IntelliJ IDEA:** suba só o banco (`docker compose up -d postgres-mandabaa`) e clique em **Run** na classe `AplicacaoMandabaa` (`application.properties` já usa a porta `5433` do container). Nesse modo o site abre em `http://localhost:8080/index.html` e `http://localhost:8080/empresa.html`.

### 2. Contas de Demonstração (carregadas automaticamente via `data.sql`)

| Perfil | E-mail | Senha | Descrição |
| :--- | :--- | :---: | :--- |
| **Cidadão (`ROLE_USUARIO`)** | `alex@mandabaa.com` | `123456` | Conta com 1.250 pontos e 2 coletas iniciais |
| **Cidadão (`ROLE_USUARIO`)** | `maria@mandabaa.com` | `123456` | Conta zerada (0 pontos) para testar aviso sem saldo |
| **Empresa (`ROLE_EMPRESA`)** | `verde@empresa.com` | `123456` | Supermercado Verde (Portal B2B: ofertas, PDV, cashback e ESG) |

### 3. Rodar Todos os 157 Testes Automatizados (**sem precisar de Docker**)
Os testes de integração utilizam banco **H2 em memória em modo PostgreSQL** (`src/test/resources/application-test.properties`):

* **No IntelliJ:** botão direito em `src/test/java` → **Run 'All Tests'**
* **No terminal:** `mvn test`

---

## 🧩 Funcionalidades Entregues (27 de 35 Story Points — 100% Essenciais e Importantes)

| Perfil | User Stories | O que faz na aplicação |
| :--- | :---: | :--- |
| **Visitante** | **US02, US08** | Busca pontos de coleta próximos (raio 10 km) ou por bairro/cidade/CEP; consulta detalhes de auditoria e selo de verificação sem precisar de login; cadastro (CPF opcional) e login com BCrypt + JWT. |
| **Cidadão (`ROLE_USUARIO`)** | **US01, US03, US05** | Consulta saldo e equivalente em reais, registra novas entregas de PET e vê histórico/total reciclado; resgata cupons (`DISPONIVEL` → `UTILIZADO`/`EXPIRADO`) e cashback (`PAGAMENTO_PENDENTE` → `PAGAMENTO_CONFIRMADO`); acompanha histórico de resgates. |
| **Empresa (`ROLE_EMPRESA`)** | **US04 + B2B/ESG** | Portal dedicado (`empresa.html`) protegido por JWT `ROLE_EMPRESA`: cria e gerencia ofertas, valida cupons no caixa (PDV), confirma pagamentos de cashback PIX, solicita lotes de PET e emite Certificado ESG. |

*(US06 — Ranking e US07 — Notificações/Campanhas são Desejáveis e permanecem no backlog futuro.)*

---

## 📁 Estrutura Detalhada de Documentação e Código

* **Central de Rastreabilidade e Entregas:** [`docs/README.md`](docs/README.md)
* **Planejamento e Acordos:**
  * [`docs/BACKLOG-ATUALIZADO-SPRINT-6.md`](docs/BACKLOG-ATUALIZADO-SPRINT-6.md) — Backlog consolidado após Sprints 5 e 6 (27/35 SP)
  * [`docs/acordo-sprint6.md`](docs/acordo-sprint6.md) — Estruturas compartilhadas, tabelas e rotas de segurança implementadas na Sprint 6
  * [`docs/backlog-sprint5.md`](docs/backlog-sprint5.md) e [`docs/PLANO-ACAO-SPRINT-5-HISTORICO.md`](docs/PLANO-ACAO-SPRINT-5-HISTORICO.md) — Histórico de planejamento da Sprint 5 / 5.1
* **Arquitetura Modular do Backend (`src/main/java/com/mandabaa/`):**
  * `usuarios/` (Cadastro e login com BCrypt + JWT) • `seguranca/` (Spring Security 6 + RBAC `ROLE_USUARIO` / `ROLE_EMPRESA`)
  * `coletas/` (US01) • `pontos/` (US02 e US08) • `carteira/` (US03 e US05) • `parceiros/` e `empresa/` (US04 e Portal B2B/ESG)
  * `configuracao/` e `comum/excecao/` (`ManipuladorGlobalDeExcecoes`)
* **Testes de Integração Ponta a Ponta (`src/test/java/com/mandabaa/integracao/`):**
  * `FluxoCidadaoIntegracaoTest` • `PontosColetaIntegracaoTest` • `EmpresasEOfertasIntegracaoTest` • `SegurancaEValidacoesIntegracaoTest`
* **Script para restaurar banco de demonstração:** [`docs/roteiros-aceitacao/restaurar-demo.sql`](docs/roteiros-aceitacao/restaurar-demo.sql)
