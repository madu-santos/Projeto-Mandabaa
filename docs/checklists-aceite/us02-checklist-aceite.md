# Checklist de Aceite (Definition of Done) — US02: Busca de Pontos de Coleta Próximos

| Campo | Informação |
| :--- | :--- |
| **História** | US02 • 5 SP • Essencial • Sprint 6 |
| **Responsável** | Pessoa 1 (Cybelle) |
| **Verificação técnica executada em** | 28/11/2026 (assistida por IA; **revisão humana pendente**) |
| **Demonstração ao PO/professora** | ____/____/2026 — responsável: __________________ |

## Resumo no formato do Roteiro TDD

| Critério de Qualidade | Status | Evidência |
| :--- | :---: | :--- |
| **Verificação (Código)** | ☑ Testes passando | 94/94 em 28/11/2026 (39 da US02: 36 do serviço e 3 das rotas) |
| **Validação (Negócio)** | ☐ Pendente | Pré-verificada no navegador; falta a demonstração ao cliente/PO |
| **Status da US02** | ☐ DONE (pendente do aceite do PO) | — |

## Ciclo TDD (serviço de busca)

| Fase | Commit | Resultado | Log em `docs/registros-ia/evidencias/` |
| :--- | :--- | :--- | :--- |
| 🔴 RED | `test(us02): RED ...` | 36 testes falhando com o serviço vazio | `us02-1-red.txt` |
| 🟢 GREEN | `feat(us02): GREEN ...` | 91/91 | `us02-2-green.txt` |
| 🔵 REFACTOR | `refactor(us02): ...` | 91/91 | `us02-3-refactor.txt` |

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

- ☐ Confirmar com o grupo o **raio de 10 km** e a validade de **90 dias** (o backlog não define).
- ☐ Alinhar com a **Pessoa 3** a estrutura `ponto_coleta` e o que fica para a US08.
- ☐ Alinhar com a **Pessoa 5** os testes de integração.
- ⚠️ Os feriados não são considerados no status "Aberto agora".
- ⚠️ A busca carrega todos os pontos e filtra em memória: suficiente para o MVP, não para muitos registros.
