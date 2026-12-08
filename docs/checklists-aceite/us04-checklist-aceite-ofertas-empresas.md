# Checklist de Aceite (Definition of Done) — US04: Gestão de Ofertas e Portal B2B

| Campo | Informação |
| :--- | :--- |
| **História** | US04 • 8 SP • Importante • Sprint 6 |
| **Validação integrada por** | Pessoa 5 (Testes de Integração e Validação da Entrega) |
| **Data da verificação e pré-validação** | 01–02/12/2026 (testes automatizados + execução manual no navegador) |
| **Demonstração ao PO/professora** | ____/____/2026 — responsável: __________________ |

## Resumo no formato do Roteiro TDD

| Critério de Qualidade | Status | Evidência |
| :--- | :---: | :--- |
| **Verificação (Testes Unitários + Integração)** | ☑ Aprovado | Testes unitários (`ServicoGestaoOfertasTest`, `ServicoEmpresaTest`, `ControladorEmpresaSegurancaTest`) + teste de integração real com banco (`EmpresasEOfertasIntegracaoTest`) passando (`157/157`) em `docs/registros-ia/evidencias/sprint6-pessoa5-mvn-test.txt` |
| **Validação (Negócio / Interface)** | ☑ Pré-validado na tela (02/12/2026) • ☐ Demonstração ao PO pendente | Roteiro preenchido em `docs/roteiros-aceitacao/us04-roteiro-aceitacao-ofertas-empresas.md` (`http://localhost:8088/empresa.html`) |
| **Status da US04** | ☐ DONE (aguardando aceite final do PO/professora) | — |

## Critérios de Aceitação Conferidos

| # | Critério | Integração / API + Banco | Pré-validação na Tela (Roteiro) |
| :-: | :--- | :---: | :---: |
| 1 | Cadastro de empresa parceira e login B2B com JWT (`ROLE_EMPRESA`) | ✅ | ✅ |
| 2 | Cadastro de oferta na aba **Ofertas e Cupons** (título, descrição, tipo, custo, validade, estoque e condições) | ✅ | ✅ |
| 3 | Oferta de cashback com valor e condições configurados | ✅ | ✅ |
| 4 | Validação de campos obrigatórios retornando HTTP 400 e aviso claro na tela | ✅ | ✅ |
| 5 | Validação de cupom (`DISPONIVEL` → `UTILIZADO`) com bloqueio de reuso e confirmação de cashback (`PAGAMENTO_PENDENTE` → `PAGAMENTO_CONFIRMADO`) | ✅ | ✅ |
| 6 | Listagem de ofertas e ativação/desativação persistidas no banco | ✅ | ✅ |
| 7 | Certificado ESG (`Relatório ESG`) e lotes de coleta acessíveis apenas com `ROLE_EMPRESA` | ✅ | ✅ |
