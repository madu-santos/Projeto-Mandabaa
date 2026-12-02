# Checklist de Aceite (Definition of Done) — US02: Busca de Pontos de Coleta Próximos

| Campo | Informação |
| :--- | :--- |
| **História** | US02 • 5 SP • Essencial • Sprint 6 |
| **Responsável** | Pessoa 1 (Cybelle) |
| **Verificação técnica executada em** | 28/11/2026 (assistida por IA; ✅ **revisado por Cybelle em 02/12/2026**) |
| **Demonstração ao PO/professora** | ____/____/2026 — responsável: __________________ |

## Resumo no formato do Roteiro TDD

| Critério de Qualidade | Status | Evidência |
| :--- | :---: | :--- |
| **Verificação (Código)** | ☑ Testes passando | 98/98 em 28/11/2026 (43 da US02: 40 do serviço e 3 das rotas) |
| **Validação (Negócio)** | ☐ Pendente | Pré-verificada no navegador; falta a demonstração ao cliente/PO |
| **Status da US02** | ☐ DONE (pendente do aceite do PO) | — |

## Ciclo TDD (serviço de busca)

| Fase | Commit | Resultado | Log em `docs/registros-ia/evidencias/` |
| :--- | :--- | :--- | :--- |
| 🔴 RED | `test(us02): RED ...` | 36 testes falhando com o serviço vazio | `us02-1-red.txt` |
| 🟢 GREEN | `feat(us02): GREEN ...` | 91/91 | `us02-2-green.txt` |
| 🔵 REFACTOR | `refactor(us02): ...` | 91/91 | `us02-3-refactor.txt` |
| 🔴 RED (correções) | `test(us02): RED - reproduz ...` | 4 testes falhando | `us02-4-red-correcoes.txt` |
| 🟢 GREEN (correções) | `fix(us02): ...` | 98/98 | `us02-5-green-correcoes.txt` |

> Os 3 testes das rotas (`ControladorPontoColetaTest`) foram escritos **depois** do controlador, então **não passaram por RED**.
> A tela (HTML/JavaScript) não tem testes automatizados.

## Critérios de aceitação

| # | Critério | Testes | Pré-verificação na tela | Aceite |
| :-: | :--- | :---: | :--- | :---: |
| 1 | Permissão de localização e pontos próximos | ✅ | ☑ com localização **simulada** e de exemplo; o pedido real de permissão do navegador não foi testado | ☐ |
| 2 | Busca manual por bairro, cidade ou CEP | ✅ | ☑ | ☐ |
| 3 | Endereço, horário, condições e limite | ✅ | ☑ | ☐ |
| 4 | Ausente ou desatualizado = indisponível | ✅ | ☑ | ☐ |
| 5 | Rota em aplicativo de navegação | ✅ (link) | ☐ link exibido; abertura do Google Maps não testada | ☐ |
| 6 | Pontos verificados e informação da verificação | ✅ | ☑ selo com a data. **Detalhes da verificação são da US08** | ☐ |
| 7 | Status de funcionamento | ✅ | ☑ | ☐ |
| 8 | Origem e atualização dos dados | ✅ | ☑ | ☐ |

## Pendências
- ☐ Grupo confirmar o acordo em `docs/acordo-sprint6.md`.
- ☐ Conferir a tela no celular e a execução pelo `docker compose`.

- ☐ Confirmar com o grupo o **raio de 10 km** e a validade de **90 dias** (o backlog não define).
- ☐ Alinhar com a **Pessoa 3** a estrutura `ponto_coleta` e o que fica para a US08.
- ☐ Alinhar com a **Pessoa 5** os testes de integração.
- ⚠️ Os feriados não são considerados no status "Aberto agora".
- ⚠️ A busca carrega todos os pontos e filtra em memória: suficiente para o MVP, não para muitos registros.

---

## Atualização Sprint 6 (02/12/2026 — Integração Final)

* **Pendências resolvidas:**
  * Acordo estrutural (`docs/acordo-sprint6.md`) consolidado com raio de **10 km**, validade de **90 dias** e colunas de verificação da US08 (`itens_verificados`, `responsavel_verificacao`, `canal_contato`).
  * Execução via **`docker compose up --build`** validada em `http://localhost:8088` com PostgreSQL 15 respondendo HTTP 200 em `/api/pontos/busca?termo=Rio`.
  * **Testes de integração reais com banco (Pessoa 5):** busca por proximidade (raio 10 km), busca por cidade/CEP sem exigir login e validação de entradas inválidas cobertos em `PontosColetaIntegracaoTest`.
* **Suíte consolidada atual:** **157/157 testes passando** (evidência em `docs/registros-ia/evidencias/sprint6-pessoa5-mvn-test.txt`).

