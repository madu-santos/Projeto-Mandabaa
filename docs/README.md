# 📁 Entregáveis da Disciplina — Projeto Mandabaa (Sprints 5 e 6)

Este diretório centraliza **todos os artefatos exigidos na disciplina de Engenharia de Software (DCX — UFPB)**, permitindo rastrear diretamente cada **User Story** até seu código da aplicação, testes de unidade e integração, roteiro de teste de aceitação, checklist de aceite (*Definition of Done*) e registro de uso de IA.

---

## 1. 🧭 Matriz de Rastreabilidade Completa (US → Código → Testes → Roteiro → DoD)

| US | Funcionalidade | Sprint | Código da Aplicação (`src/main/java/com/mandabaa/`) | Testes de Unidade e Rotas | Testes de Integração (com Banco) | Roteiro do Teste de Aceitação | Checklist de Aceite (DoD) |
| :---: | :--- | :---: | :--- | :--- | :--- | :--- | :--- |
| **US01** | Registro e Histórico de Coletas | 5 / 6 | `coletas/` (`ServicoColeta`, `ControladorColeta`) | `ServicoColetaTest`, `ServicoColetaComplementarTest`, `ServicoColetaValidacaoPesoTest`, `ControladorColetaValidacaoTest` | `FluxoCidadaoIntegracaoTest` | [Roteiro US01](roteiros-aceitacao/us01-roteiro-aceitacao.md) | [Checklist US01](checklists-aceite/us01-checklist-aceite.md) |
| **US02** | Busca de Pontos de Coleta Próximos | 6 | `pontos/` (`ServicoBuscaPontos`, `CalculadoraDistancia`, `ControladorPontoColeta`) | `ServicoBuscaPontosTest`, `ControladorPontoColetaTest` | `PontosColetaIntegracaoTest` | [Roteiro US02](roteiros-aceitacao/us02-roteiro-aceitacao.md) | [Checklist US02](checklists-aceite/us02-checklist-aceite.md) |
| **US03** | Resgate de Benefícios e Cashback | 5 / 6 | `carteira/` (`ServicoResgate`, `ControladorResgate`) | `ServicoResgateTest`, `ServicoResgateComplementarTest`, `ServicoResgateSituacoesTest` | `FluxoCidadaoIntegracaoTest`, `EmpresasEOfertasIntegracaoTest` | [Roteiro US03](roteiros-aceitacao/us03-roteiro-aceitacao.md) | [Checklist US03](checklists-aceite/us03-checklist-aceite.md) |
| **US04** | Gestão de Ofertas e Portal B2B | 6 | `parceiros/` (`ServicoGestaoOfertas`, `ControladorGestaoOfertas`) e `empresa/` (`ServicoEmpresa`, `ControladorEmpresa`) | `ServicoGestaoOfertasTest`, `ServicoEmpresaTest`, `ControladorEmpresaSegurancaTest` | `EmpresasEOfertasIntegracaoTest` | [Roteiro US04 (Ofertas e Empresas)](roteiros-aceitacao/us04-roteiro-aceitacao-ofertas-empresas.md) | [Checklist US04 (Ofertas e Empresas)](checklists-aceite/us04-checklist-aceite-ofertas-empresas.md) |
| **US05** | Consulta de Saldo e Carteira | 5 / 6 | `carteira/` (`ServicoCarteira`, `ControladorCarteira`) | `ServicoCarteiraTest`, `ServicoCarteiraComplementarTest` | `FluxoCidadaoIntegracaoTest` | [Roteiro US05](roteiros-aceitacao/us05-roteiro-aceitacao.md) | [Checklist US05](checklists-aceite/us05-checklist-aceite.md) |
| **US08 + Seg.** | Verificação de Pontos + Segurança (BCrypt, JWT, RBAC) | 6 | `pontos/` (`GET /api/pontos/{id}`), `seguranca/` (`ConfiguracaoSeguranca`, `ProvedorTokenJwt`, `FiltroAutenticacaoJwt`) e `usuarios/` (`ServicoAutenticacao`) | `ServicoVerificacaoPontoTest`, `SegurancaSenhaTest`, `ControleAcessoTokenTest`, `ProvedorTokenJwtTest`, `SegurancaRotasTest`, `ServicoAutenticacaoTest`, `ServicoAutenticacaoCpfTest` | `PontosColetaIntegracaoTest`, `SegurancaEValidacoesIntegracaoTest` | [Roteiro US08 + Segurança](roteiros-aceitacao/us08-roteiro-aceitacao-verificacao-e-seguranca.md) | [Checklist US08 + Segurança](checklists-aceite/us08-checklist-aceite-verificacao-e-seguranca.md) |

---

## 2. 📂 Artefatos Organizados por Entregável

### 📋 Backlog Atualizado, Planejamento e Acordos
* [**`BACKLOG-ATUALIZADO-SPRINT-6.md`**](BACKLOG-ATUALIZADO-SPRINT-6.md) — Backlog consolidado após as Sprints 5 e 6 (27 de 35 SP entregues — 100% Essenciais e Importantes).
* [**`RELATORIO-TESTES-INTEGRACAO-E-VALIDACAO-SPRINT-6.md`**](RELATORIO-TESTES-INTEGRACAO-E-VALIDACAO-SPRINT-6.md) — Relatório de testes de integração (`@SpringBootTest` + banco), validação da entrega e instruções rápidas de execução.
* [**`acordo-sprint6.md`**](acordo-sprint6.md) — Estruturas compartilhadas da Sprint 6 (pontos de coleta, empresas, usuários e regras de autenticação JWT).
* [`backlog-sprint5.md`](backlog-sprint5.md) — Backlog formal inicial da Sprint 5 (13 SP do MVP).
* [`PLANO-ACAO-SPRINT-5-HISTORICO.md`](PLANO-ACAO-SPRINT-5-HISTORICO.md) — Histórico do plano de ação detalhado das Sprints 5 e 5.1.
* [`guia-demonstracao-pessoa4.md`](guia-demonstracao-pessoa4.md) — Guia de demonstração elaborado na Sprint 5 (histórico da QA).

### 🧪 Roteiros do Teste de Aceitação ([`roteiros-aceitacao/`](roteiros-aceitacao/README.md))
* Índice clicável com todos os roteiros (US01, US02, US03, US04, US05 e US08 + Segurança): [**`roteiros-aceitacao/README.md`**](roteiros-aceitacao/README.md)
* Script SQL para resetar o banco de demonstração: [`roteiros-aceitacao/restaurar-demo.sql`](roteiros-aceitacao/restaurar-demo.sql)

### ✅ Checklists de Aceite — Definition of Done ([`checklists-aceite/`](checklists-aceite/README.md))
* Índice clicável com todos os checklists de aceite (US01, US02, US03, US04, US05 e US08 + Segurança): [**`checklists-aceite/README.md`**](checklists-aceite/README.md)

### 🤖 Registros de Uso de IA, Revisão Humana e Evidências TDD ([`registros-ia/`](registros-ia/README.md))
* Índice completo por Sprint e integrante (RED / GREEN / REFACTOR / Mutações): [**`registros-ia/README.md`**](registros-ia/README.md)
* Log consolidado mais recente da suíte completa (**157/157 testes verdes**): [`registros-ia/evidencias/sprint6-pessoa5-mvn-test.txt`](registros-ia/evidencias/sprint6-pessoa5-mvn-test.txt)
