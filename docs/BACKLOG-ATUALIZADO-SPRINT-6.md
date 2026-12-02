# Backlog Atualizado — Projeto Mandabaa (Sprints 5 e 6)

Evolução do **Backlog v3** (35 Story Points no total) com a seleção e entrega das User Stories das **Sprints 5, 5.1 e 6**, estruturado conforme a **Etapa 1 do Roteiro TDD** (Prioridade, Story Points e Critérios de Aceitação no formato *Given-When-Then*).

---

## 1. Visão Consolidada de Todas as User Stories (35 SP)

| ID | User Story | Prioridade | Story Points | Sprint | Situação Atual |
| :---: | :--- | :---: | :---: | :---: | :--- |
| **US01** | Registro e Histórico de Coletas | Importante | 2 | Sprint 5 / 6 | ✅ Implementada, testada (unitário + integração) e corrigida na Sprint 6 |
| **US02** | Busca de Pontos de Coleta Próximos | Essencial | 5 | Sprint 6 | ✅ Implementada e testada (40 testes unitários + rotas + integração) |
| **US03** | Resgate de Benefícios e Cashback | Essencial | 8 | Sprint 5 / 6 | ✅ Implementada com situações de cupom (`DISPONIVEL`/`UTILIZADO`/`EXPIRADO`) e cashback (`PAGAMENTO_PENDENTE`/`PAGAMENTO_CONFIRMADO`) |
| **US04** | Cadastro e Gestão de Ofertas por Empresas Parceiras | Importante | 8 | Sprint 6 | ✅ Implementada (gestão de ofertas + Portal B2B com validador, cashback e ESG) |
| **US05** | Consulta de Saldo e Carteira | Essencial | 3 | Sprint 5 / 6 | ✅ Implementada e integrada com autenticação JWT (unitário + integração) |
| **US06** | Ranking de Entregas | Desejável | 3 | Futuro | ⬜ Fora do escopo atual (backlog futuro) |
| **US07** | Notificações e Campanhas Temporárias | Desejável | 5 | Futuro | ⬜ Fora do escopo atual (backlog futuro) |
| **US08** | Consulta da Verificação dos Pontos de Coleta | Importante | 1 | Sprint 6 | ✅ Implementada junto à camada de Segurança (BCrypt, JWT e RBAC) |

### Resumo de Progresso
* **Entregue e verificado com testes automatizados (157/157):** **6 de 8 User Stories = 27 de 35 Story Points (77%)**, cobrindo **100% das histórias Essenciais** (US02, US03, US05) e **100% das histórias Importantes** (US01, US04, US08).
* **Extras arquiteturais entregues na Sprint 6:** Autenticação stateless com **Spring Security 6 + BCrypt + JWT**, controle de acesso por perfis (`ROLE_USUARIO` vs `ROLE_EMPRESA`), Portal B2B (`empresa.html`) com Certificado ESG e Lotes de PET, além da suíte de testes de integração reais (`@SpringBootTest`).
* **Backlog futuro (Desejáveis):** US06 (3 SP) e US07 (5 SP) = 8 SP.

---

## 2. Seleção da Sprint 6 e Critérios de Aceitação (*Given-When-Then*)

Com base em **prioridade** (fechar a última *Essencial* + todas as *Importantes* restantes) e **Story Points** (**14 SP** novos + correções e integração), foram selecionadas para a Sprint 6: **US02 (5 SP)**, **US04 (8 SP)** e **US08 (1 SP)**, além da camada transversal de **Segurança (BCrypt, JWT e RBAC)**.

### US02 — Busca de Pontos de Coleta Próximos (`Essencial` • `5 SP`)
> *Como cidadão, quero localizar pontos de coleta próximos ou por bairro/cidade/CEP para saber onde, quando e em quais condições entregar minhas garrafas PET.*

* **CA01 (Busca por proximidade no raio de 10 km):** **Dado** pontos cadastrados com coordenadas válidas, **quando** o cidadão informar sua latitude e longitude (`GET /api/pontos/proximos`), **então** o sistema deve retornar apenas os pontos num raio de até 10 km, ordenados do mais próximo ao mais distante, com distância calculada e link de rota.
* **CA02 (Busca manual sem login):** **Dado** um visitante não autenticado, **quando** buscar por bairro, cidade ou CEP (`GET /api/pontos/busca?termo=`), **então** o sistema deve listar os pontos correspondentes sem exigir login, exibindo endereço, horário, status de funcionamento (`ABERTO`, `FECHADO` ou `INDISPONIVEL`), condições de recebimento e limite por entrega.
* **CA03 (Dados ausentes ou desatualizados):** **Dado** um ponto sem horário/condições preenchidos ou cuja `dataAtualizacao` seja nula ou anterior a 90 dias, **quando** exibido nos resultados, **então** o sistema deve indicar campos ausentes como `"Indisponível"` e marcar `dadosDesatualizados = true`.
* **CA04 (Entrada inválida):** **Dado** coordenadas fora do intervalo válido ou termo de busca em branco, **quando** a consulta for enviada, **então** a API deve retornar **HTTP 400** com mensagem clara em JSON.

### US04 — Cadastro e Gestão de Ofertas por Empresas Parceiras (`Importante` • `8 SP`)
> *Como empresa parceira, quero cadastrar e gerenciar minhas ofertas de cupons e cashback, validar resgates no caixa e acompanhar meu impacto ambiental para engajar cidadãos na reciclagem de PET.*

* **CA01 (Acesso exclusivo B2B):** **Dado** uma empresa cadastrada com perfil `ROLE_EMPRESA`, **quando** fizer login no Portal B2B (`POST /api/empresa/auth/login`), **então** receberá um token JWT válido para acessar rotas empresariais (`/api/empresa/**` e `/api/empresas/**`).
* **CA02 (Cadastro de oferta válida):** **Dado** uma empresa autenticada, **quando** cadastrar uma oferta informando título, descrição, tipo (`CUPOM` ou `CASHBACK`), custo em pontos, estoque, validade futura e condições, **então** a oferta deve ser persistida, vinculada à empresa e ficar disponível no catálogo público (`GET /api/ofertas`).
* **CA03 (Validação de campos obrigatórios):** **Dado** um cadastro de oferta sem título, com custo/estoque inválidos ou cashback sem valor/percentual configurado, **quando** enviado à API, **então** o sistema deve recusar com **HTTP 400** sem persistir dados inválidos.
* **CA04 (Ciclo de vida de cupons, cashback e ativação):** **Dado** um cupom `DISPONIVEL` ou cashback `PAGAMENTO_PENDENTE` resgatado por um cidadão, **quando** a empresa validar o código no caixa ou confirmar o pagamento PIX, **então** a situação deve mudar para `UTILIZADO` ou `PAGAMENTO_CONFIRMADO` no banco; além disso, a empresa pode ativar/desativar ofertas e emitir seu Certificado ESG.

### US08 — Consulta da Verificação dos Pontos de Coleta + Segurança (`Importante` • `1 SP`)
> *Como cidadão, quero consultar os detalhes de auditoria e verificação de um ponto de coleta para confiar na procedência do descarte; e quero que minhas credenciais e operações fiquem protegidas por autenticação e controle de perfil.*

* **CA01 (Ponto verificado):** **Dado** um ponto com auditoria confirmada (`verificado = true` e `dataVerificacao` preenchida), **quando** o usuário consultar `GET /api/pontos/{id}`, **então** o sistema deve retornar o selo de verificação, a data, os itens verificados, o responsável pela auditoria, o canal de contato e o significado da verificação.
* **CA02 (Ponto não verificado / inexistente):** **Dado** um ponto sem registro de verificação, **quando** consultado, **então** não deve ser exibido como verificado e deve informar o motivo; **quando** o `id` não existir, deve retornar **HTTP 404**.
* **CA03 (Segurança de senhas e rotas):** **Dado** o sistema em execução com Spring Security + JWT, **quando** um usuário se cadastrar, **então** sua senha deve ser salva apenas como hash **BCrypt**; **quando** uma rota protegida for chamada sem token ou com token inválido, deve retornar **HTTP 401**; e **quando** um cidadão (`ROLE_USUARIO`) tentar acessar rotas de `ROLE_EMPRESA`, deve retornar **HTTP 403**.

---

> **Critérios de Aceitação das histórias da Sprint 5 (US01, US03 e US05):** mantidos integralmente em [backlog-sprint5.md](backlog-sprint5.md) e nos respectivos roteiros em [roteiros-aceitacao/README.md](roteiros-aceitacao/README.md).
