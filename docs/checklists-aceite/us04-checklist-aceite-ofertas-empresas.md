# Checklist de Aceite (Definition of Done) — US04: Gestão de Ofertas e Portal B2B

| Campo | Informação |
| :--- | :--- |
| **História** | US04 • 8 SP • Importante • Sprint 6 |
| **Validação integrada por** | Pessoa 5 (Testes de Integração e Validação da Entrega) |
| **Data da verificação técnica** | 01/12/2026 |
| **Demonstração ao PO/professora** | ____/____/2026 — responsável: __________________ |

## Resumo no formato do Roteiro TDD

| Critério de Qualidade | Status | Evidência |
| :--- | :---: | :--- |
| **Verificação (Testes Unitários + Integração)** | ☑ Aprovado | Testes unitários (`ServicoGestaoOfertasTest`, `ServicoEmpresaTest`, `ControladorEmpresaSegurancaTest`) + teste de integração real com banco (`EmpresasEOfertasIntegracaoTest`) passando em `docs/registros-ia/evidencias/sprint6-pessoa5-mvn-test.txt` |
| **Validação (Negócio / Interface)** | ☐ Aguardando execução na tela pela equipe/PO | Roteiro em `docs/roteiros-aceitacao/us04-roteiro-aceitacao-ofertas-empresas.md` |
| **Status da US04** | ☐ DONE (aguardando aceite do PO) | — |

## Critérios de Aceitação Conferidos

| # | Critério | Integração / API + Banco | Tela (Roteiro) |
| :-: | :--- | :---: | :---: |
| 1 | Cadastro de empresa parceira e login B2B com JWT (`ROLE_EMPRESA`) | ✅ | ☐ |
| 2 | Cadastro de oferta (nome, descrição, tipo, custo, validade, estoque e condições) | ✅ | ☐ |
| 3 | Oferta de cashback com valor e condições configurados | ✅ | ☐ |
| 4 | Validação de campos obrigatórios retornando HTTP 400 | ✅ | ☐ |
| 5 | Validação de cupom (`DISPONIVEL` → `UTILIZADO`) e confirmação de cashback (`PAGAMENTO_PENDENTE` → `PAGAMENTO_CONFIRMADO`) | ✅ | ☐ |
| 6 | Listagem de ofertas e ativação/desativação persistidas no banco | ✅ | ☐ |
| 7 | Relatório ESG e lotes de coleta acessíveis apenas com `ROLE_EMPRESA` | ✅ | ☐ |
