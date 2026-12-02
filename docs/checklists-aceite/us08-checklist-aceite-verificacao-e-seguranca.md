# Checklist de Aceite (Definition of Done) — US08 e Segurança / Controle de Acesso

| Campo | Informação |
| :--- | :--- |
| **Escopo** | US08 (1 SP — Importante) + Segurança (BCrypt, JWT e RBAC) • Sprint 6 |
| **Validação integrada por** | Pessoa 5 (Testes de Integração e Validação da Entrega) |
| **Data da verificação técnica** | 01/12/2026 |
| **Demonstração ao PO/professora** | ____/____/2026 — responsável: __________________ |

## Resumo no formato do Roteiro TDD

| Critério de Qualidade | Status | Evidência |
| :--- | :---: | :--- |
| **Verificação (Testes Unitários + Integração)** | ☑ Aprovado | Testes da Pessoa 3 (`ServicoVerificacaoPontoTest`, `SegurancaSenhaTest`, `ControleAcessoTokenTest`, `ProvedorTokenJwtTest`, `SegurancaRotasTest`) + testes de integração reais (`PontosColetaIntegracaoTest`, `SegurancaEValidacoesIntegracaoTest`) em `docs/registros-ia/evidencias/sprint6-pessoa5-mvn-test.txt` |
| **Validação (Negócio / Interface)** | ☐ Aguardando execução na tela pela equipe/PO | Roteiro em `docs/roteiros-aceitacao/us08-roteiro-aceitacao-verificacao-e-seguranca.md` |
| **Status da US08 / Segurança** | ☐ DONE (aguardando aceite do PO) | — |

## Critérios Conferidos

| # | Critério | Integração / API + Banco | Tela (Roteiro) |
| :-: | :--- | :---: | :---: |
| 1 | Exibição da situação de verificação de cada ponto (`GET /api/pontos/{id}`) | ✅ | ☐ |
| 2 | Exibição de data da verificação, itens verificados, responsável e canal de contato | ✅ | ☐ |
| 3 | Ponto sem registro de verificação não aparece como verificado | ✅ | ☐ |
| 4 | Senhas persistidas exclusivamente em hash BCrypt no banco | ✅ | ☐ |
| 5 | Rotas protegidas sem token ou com token inválido retornam HTTP 401 | ✅ | ☐ |
| 6 | Cidadão (`ROLE_USUARIO`) bloqueado em rotas de `EMPRESA` com HTTP 403 | ✅ | ☐ |
