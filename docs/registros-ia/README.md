# 🤖 Registros de Uso de IA, Revisão Humana e Evidências

Esta pasta centraliza todos os registros de prompts, decisões de revisão humana (*Human-in-the-Loop*) e evidências de execução (RED / GREEN / REFACTOR / Integração) organizados por Sprint.

---

## 📦 Sprint 5 e 5.1 (MVP: US01, US03 e US05 + TDD)

| Integrante / Papel | Escopo | Documento |
| :--- | :--- | :--- |
| **Pessoa 1** | Arquitetura Monólito Modular, Controladores REST e Setup | [pessoa1-arquitetura.md](pessoa1-arquitetura.md) |
| **Pessoa 2** | Regras de negócio da US03 (`ServicoResgate`) | [pessoa2-us03-servico-resgate.md](pessoa2-us03-servico-resgate.md) |
| **Pessoa 3** | Banco de dados PostgreSQL (`data.sql`), US01 e US05 | [pessoa3-banco-servicos.md](pessoa3-banco-servicos.md) |
| **Pessoa 4** | QA, Testes complementares, simulação de mutações, roteiros e DoD | [pessoa4-qa-tdd.md](pessoa4-qa-tdd.md) |
| **Pessoa 5** | UI/UX, Frontend Web (`index.html`, `estilo.css`, `script.js`) e Docker | [pessoa5-ui-frontend.md](pessoa5-ui-frontend.md) |

---

## 🚀 Sprint 6 (US02, US04, US08, Segurança JWT, Portal B2B, Correções e Integração)

| Integrante / Papel | Escopo | Documento |
| :--- | :--- | :--- |
| **Pessoa 1** | US02 — Busca de Pontos de Coleta Próximos e por Localidade | [sprint6-pessoa1-us02.md](sprint6-pessoa1-us02.md) |
| **Pessoa 2** | US04 — Cadastro e Gestão de Ofertas por Empresas Parceiras (`parceiros/`) | [sprint6-pessoa2-us04-ofertas.md](sprint6-pessoa2-us04-ofertas.md) |
| **Pessoa 3** | US08 — Verificação dos Pontos + Segurança (BCrypt, JWT, RBAC) | [sprint6-pessoa3-us08-seguranca.md](sprint6-pessoa3-us08-seguranca.md) |
| **Pessoa 4** | Correções dos fluxos anteriores, situações US03, Portal B2B e testes TDD | [sprint6-pessoa4-correcoes.md](sprint6-pessoa4-correcoes.md) |
| **Pessoa 5** | Testes de integração reais (`@SpringBootTest` + banco), roteiros e validação | [RELATORIO-TESTES-INTEGRACAO-E-VALIDACAO-SPRINT-6.md](../RELATORIO-TESTES-INTEGRACAO-E-VALIDACAO-SPRINT-6.md) |

---

## 📸 Evidências de Execução (`evidencias/`)

### Sprint 5 / 5.1
* [fase-green-sucesso.png](evidencias/fase-green-sucesso.png) — Print da fase GREEN (US01/US05)
* [fase-refactor-sucesso.png](evidencias/fase-refactor-sucesso.png) — Print da fase REFACTOR (US01/US05)
* [pessoa4-red-reproduzido-commit-3ea39d1.txt](evidencias/pessoa4-red-reproduzido-commit-3ea39d1.txt) — Log reproduzido da fase RED
* [pessoa4-simulacao-mutacoes.txt](evidencias/pessoa4-simulacao-mutacoes.txt) — Validação por mutação (12 defeitos detectados)
* [pessoa4-mvn-test-final.txt](evidencias/pessoa4-mvn-test-final.txt) — Suíte final da Sprint 5 (51/51 testes)

### Sprint 6
* **US02 (Busca de Pontos):** [us02-1-red.txt](evidencias/us02-1-red.txt) → [us02-2-green.txt](evidencias/us02-2-green.txt) → [us02-3-refactor.txt](evidencias/us02-3-refactor.txt) → [us02-4-red-correcoes.txt](evidencias/us02-4-red-correcoes.txt) → [us02-5-green-correcoes.txt](evidencias/us02-5-green-correcoes.txt)
* **US04 (Gestão de Ofertas — Pessoa 2):** [sprint6-pessoa2-us04-testes.txt](evidencias/sprint6-pessoa2-us04-testes.txt) (`ServicoGestaoOfertasTest` — **5/5 testes passando**)
* **Correções & US03 (Pessoa 4):** [sprint6-pessoa4-1-red.txt](evidencias/sprint6-pessoa4-1-red.txt) → [sprint6-pessoa4-2-red-defeitos.txt](evidencias/sprint6-pessoa4-2-red-defeitos.txt) → [sprint6-pessoa4-3-green.txt](evidencias/sprint6-pessoa4-3-green.txt) (145/145)
* **Integração Final (Pessoa 5):** [sprint6-pessoa5-mvn-test.txt](evidencias/sprint6-pessoa5-mvn-test.txt) — Suíte completa consolidada (**157/157 testes passando**)
