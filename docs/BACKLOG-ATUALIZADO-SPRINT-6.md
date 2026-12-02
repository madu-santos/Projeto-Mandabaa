# Backlog Consolidado — Projeto Mandabaa (Sprints 5 e 6)

Evolução do **Backlog v3** (35 Story Points no total) após a conclusão das entregas das **Sprints 5, 5.1 e 6**.

## Situação Atual de Todas as User Stories (35 SP)

| ID | User Story | Prioridade | Story Points | Sprint | Situação Atual |
| :---: | :--- | :---: | :---: | :---: | :--- |
| **US01** | Registro e Histórico de Coletas | Importante | 2 | Sprint 5 / 6 | ✅ Implementada, testada (unitário + integração) e corrigida na Sprint 6 |
| **US02** | Busca de Pontos de Coleta Próximos | Essencial | 5 | Sprint 6 | ✅ Implementada e testada (40 testes unitários + rotas + integração) |
| **US03** | Resgate de Benefícios e Cashback | Essencial | 8 | Sprint 5 / 6 | ✅ Implementada com situações de cupom (`DISPONIVEL`/`UTILIZADO`/`EXPIRADO`) e cashback (`PAGAMENTO_PENDENTE`/`PAGAMENTO_CONFIRMADO`) |
| **US04** | Cadastro e Gestão de Ofertas por Empresas Parceiras | Importante | 8 | Sprint 6 | ✅ Implementada (gestão de ofertas + Portal B2B com validador, cashback e ESG) |
| **US05** | Consulta de Saldo e Carteira | Essencial | 3 | Sprint 5 | ✅ Implementada e testada (unitário + integração) |
| **US06** | Ranking de Entregas | Desejável | 3 | Futuro | ⬜ Fora do escopo atual (backlog futuro) |
| **US07** | Notificações e Campanhas Temporárias | Desejável | 5 | Futuro | ⬜ Fora do escopo atual (backlog futuro) |
| **US08** | Consulta da Verificação dos Pontos de Coleta | Importante | 1 | Sprint 6 | ✅ Implementada junto à camada de Segurança (BCrypt, JWT e RBAC) |

### Resumo de Progresso
* **Entregue e verificado com testes automatizados (157/157):** **6 de 8 User Stories = 27 de 35 Story Points (77%)**, cobrindo **100% das histórias Essenciais** (US02, US03, US05) e **100% das histórias Importantes** (US01, US04, US08).
* **Extras arquiteturais entregues na Sprint 6:** Autenticação stateless com **Spring Security 6 + BCrypt + JWT**, controle de acesso por perfis (`ROLE_USUARIO` vs `ROLE_EMPRESA`), Portal B2B (`empresa.html`) com Certificado ESG e Lotes de PET, além da suíte de testes de integração reais (`@SpringBootTest`).
* **Backlog futuro (Desejáveis):** US06 (3 SP) e US07 (5 SP) = 8 SP.
