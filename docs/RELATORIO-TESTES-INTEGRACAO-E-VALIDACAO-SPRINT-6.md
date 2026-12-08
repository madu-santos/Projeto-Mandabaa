# Relatório de Testes de Integração e Validação da Entrega — Sprint 6, Pessoa 5

| Campo | Registro |
| :--- | :--- |
| **Responsável** | Pessoa 5 — Testes de Integração e Validação da Entrega |
| **Branch** | `feature/validacao-madu` |
| **Data** | 01–02/12/2026 |
| **Ambiente** | Java 21, Spring Boot 3.3.5, Spring Security 6, JJWT 0.12.6, JPA/Hibernate, H2 (modo PostgreSQL nos testes), PostgreSQL 15 (Docker) |
| **Revisão humana** | ✅ **Revisado pela Pessoa 5 (02/12/2026)** — fluxos de visitante, cidadão (US01, US02, US03, US05, US08) e portal B2B (US04) validados no navegador em `http://localhost:8088` e suíte `157/157` confirmada |

---

## 1. Forma Mais Fácil de Rodar no Próprio Computador

### A) Rodar TODOS os testes (unitários + integração) — **sem precisar de Docker**
Os testes de integração usam banco relacional **H2 em memória em modo PostgreSQL** (`src/test/resources/application-test.properties`), executando toda a pilha real (`HTTP → Spring Security/JWT → Controlador → Serviço → Repositório JPA → Banco → JSON`):

* **No IntelliJ IDEA:** abrir a pasta `Projeto-Mandabaa`, clicar com o botão direito em `src/test/java` e clicar em **Run 'All Tests'**.
* **No terminal:** `mvn test`

### B) Rodar o sistema completo + PostgreSQL no navegador (para usar e demonstrar)

**Opção 1 — Mais fácil (1 comando com Docker Desktop aberto):**
```powershell
docker compose up --build
```
* Site do Cidadão: **`http://localhost:8088/index.html`**
* Portal B2B de Empresas: **`http://localhost:8088/empresa.html`**
* Contas já carregadas pelo `data.sql`:
  * Cidadão (com saldo 1.250 pts): `alex@mandabaa.com` / `123456`
  * Cidadão (sem saldo): `maria@mandabaa.com` / `123456`
  * Empresa (Portal B2B): `verde@empresa.com` / `123456`

**Opção 2 — Rodar o Java pelo botão Play do IntelliJ usando só o banco do Docker:**
```powershell
docker compose up -d postgres-mandabaa
```
Depois basta clicar em **Run** na classe `AplicacaoMandabaa` no IntelliJ (`application.properties` já foi alinhado para a porta **`5433`** do container!):
* Site do Cidadão: **`http://localhost:8080/index.html`**
* Portal B2B de Empresas: **`http://localhost:8080/empresa.html`**

---

## 2. Testes de Integração Criados (`src/test/java/com/mandabaa/integracao/`)

Antes desta entrega, o projeto tinha 145 testes (16 arquivos unitários com Mockito + 5 `@WebMvcTest` com `@MockBean`), mas **0 testes `@SpringBootTest` integrados com banco de dados**. Foram criadas 4 classes de integração ponta a ponta (12 cenários completos sem mocks):

| Arquivo | Escopo Coberto | Cenários Testados |
| :--- | :--- | :---: |
| `FluxoCidadaoIntegracaoTest.java` | Cadastro, login JWT, BCrypt no banco, carteira (US05), coleta com bônus (US01), catálogo e resgate de cupom/cashback (US03), múltiplos cadastros sem CPF, integridade/rollback em saldo insuficiente e oferta esgotada | **3** |
| `PontosColetaIntegracaoTest.java` | Busca por proximidade no raio de 10 km ordenada por distância (US02), busca por cidade/CEP sem login (US02), detalhes de verificação e auditoria (US08), erros 404 e 400 | **4** |
| `EmpresasEOfertasIntegracaoTest.java` | Cadastro/login B2B (`ROLE_EMPRESA`), listagem pública, cadastro de oferta cupom/cashback, resgate pelo cidadão, validação de cupom (`DISPONIVEL` → `UTILIZADO`), confirmação de cashback (`PAGAMENTO_PENDENTE` → `PAGAMENTO_CONFIRMADO`), lotes de coleta, relatório ESG e gestão em `/api/empresas/{id}/ofertas` (US04) | **2** |
| `SegurancaEValidacoesIntegracaoTest.java` | Bloqueio 401 sem token ou com token adulterado, bloqueio 403 de `ROLE_USUARIO` em rotas de `EMPRESA`, e-mail duplicado, senha errada, peso negativo, JSON malformado e ID não numérico retornando 400 (nunca 500) | **3** |

* **Evidência real da execução completa:** `docs/registros-ia/evidencias/sprint6-pessoa5-mvn-test.txt`
* **Resultado consolidado:** **`Tests run: 157, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`)** (145 anteriores + 12 de integração real).

---

## 3. Roteiros de Aceitação e Validação do Sistema Completo

| História / Escopo | Roteiro | Checklist (DoD) | API + Banco (Automatizado) | Tela (Manual no Navegador) |
| :--- | :--- | :--- | :---: | :---: |
| **US01** — Coletas | [us01-roteiro-aceitacao.md](roteiros-aceitacao/us01-roteiro-aceitacao.md) | [us01-checklist-aceite.md](checklists-aceite/us01-checklist-aceite.md) | ✅ Aprovado | ✅ Pré-validado (02/12/2026) |
| **US02** — Busca de Pontos | [us02-roteiro-aceitacao.md](roteiros-aceitacao/us02-roteiro-aceitacao.md) | [us02-checklist-aceite.md](checklists-aceite/us02-checklist-aceite.md) | ✅ Aprovado | ✅ Pré-validado (02/12/2026) |
| **US03** — Resgate e Cashback | [us03-roteiro-aceitacao.md](roteiros-aceitacao/us03-roteiro-aceitacao.md) | [us03-checklist-aceite.md](checklists-aceite/us03-checklist-aceite.md) | ✅ Aprovado | ✅ Pré-validado (02/12/2026) |
| **US04** — Ofertas e Portal B2B | [us04-roteiro-aceitacao-ofertas-empresas.md](roteiros-aceitacao/us04-roteiro-aceitacao-ofertas-empresas.md) | [us04-checklist-aceite-ofertas-empresas.md](checklists-aceite/us04-checklist-aceite-ofertas-empresas.md) | ✅ Aprovado | ✅ Pré-validado (02/12/2026) |
| **US05** — Saldo e Carteira | [us05-roteiro-aceitacao.md](roteiros-aceitacao/us05-roteiro-aceitacao.md) | [us05-checklist-aceite.md](checklists-aceite/us05-checklist-aceite.md) | ✅ Aprovado | ✅ Pré-validado (02/12/2026) |
| **US08 + Segurança** — Verificação e RBAC | [us08-roteiro-aceitacao-verificacao-e-seguranca.md](roteiros-aceitacao/us08-roteiro-aceitacao-verificacao-e-seguranca.md) | [us08-checklist-aceite-verificacao-e-seguranca.md](checklists-aceite/us08-checklist-aceite-verificacao-e-seguranca.md) | ✅ Aprovado | ✅ Pré-validado (02/12/2026) |

---

## 4. Problemas Encontrados e Pontos de Atenção Registrados

1. **Divergência de porta entre `application.properties` e `docker-compose.yml` (Corrigido):**
   * *Problema:* `docker-compose.yml` expunha o PostgreSQL na porta `5433` no host, mas `application.properties` tentava conectar em `localhost:5432`, impedindo rodar o projeto pelo botão Play do IntelliJ contra o banco do Docker.
   * *Solução:* atualizado `application.properties` para `${SPRING_DATASOURCE_URL:jdbc:postgresql://localhost:5433/mandabaa_db}`, funcionando tanto dentro do Docker (`8088`) quanto no IntelliJ (`8080`).
2. **Ausência de testes reais com banco (Corrigido):**
   * *Problema:* todos os 145 testes anteriores usavam Mockito ou `@MockBean`, sem validar a persistência real JPA/Hibernate nem o encadeamento completo com Spring Security.
   * *Solução:* adicionada dependência H2 (`scope=test`), perfil `application-test.properties` (`MODE=PostgreSQL`) e 4 suítes `@SpringBootTest` (12 cenários completos).
3. **Observação arquitetural para conhecimento do grupo (Sem impacto na execução):**
   * Existem hoje dois conjuntos de rotas empresariais coexistindo: `/api/empresas/**` (`EmpresaParceira` / `ControladorGestaoOfertas`) e `/api/empresa/**` (`Empresa` / `ControladorEmpresa`, usado pelo `empresa.html`). Ambos funcionam, estão protegidos por `ROLE_EMPRESA` e foram cobertos nos testes de integração; em sprints futuras vale unificar em uma única entidade de empresa.
4. **Atualização documental da Sprint 6 (Concluída):**
   * `docs/acordo-sprint6.md`, `docs/BACKLOG-ATUALIZADO-SPRINT-6.md` e os checklists das US01, US02, US03, US04, US05 e US08 foram atualizados com o estado final integrado e pré-validado da Sprint 6; faltando apenas a demonstração oficial ao PO/professora.
5. **Melhorias de usabilidade (UX) e clareza logística aplicadas após o teste manual no navegador (`feat/melhorias-ux-logistica`):**
   * **Landing page (`index.html`):** adicionada faixa visual *Como funciona o ciclo do Mandabaa* em 4 passos conectando cidadão, ponto de coleta, comércios parceiros e recicladoras.
   * **Modal de coleta (`US01`):** renomeado para **`Simular Pesagem do Ponto`** com aviso de modo demonstração do MVP (esclarecendo que em produção a pesagem é do operador do ponto), seletor de pontos credenciados e cálculo automático de pontos em tempo real.
   * **Benefícios e Resgates (`US03`):** adicionado guia visual explicando Cupom vs. Cashback PIX e dicas contextuais por situação em *Meus Resgates*.
   * **US08 (`pontos.js` / `pontos.css`):** nome do ponto e botão **Ver detalhes da verificação (US08)** agora são clicáveis com efeito de hover e expansão suave do bloco de auditoria.
   * **Portal B2B (`empresa.html`):** aba renomeada para **`Ofertas e Cupons`**, crachá da empresa logada convertido em indicador passivo (`Logado como:`), separação clara entre Caixa da Loja e Cashback PIX no Validador e explicação da logística reversa em *Lotes de PET*.
6. **Redesign visual e padronização de ícones (`feat/redesign-visual`):**
   * **Zero emojis na interface:** todos os emojis de teclado em `static/` foram substituídos por ícones SVG locais (Bootstrap Icons em `icones.js`, sem dependência de CDN) na cor verde padrão (`--verde-primario`), mantendo vermelho apenas em mensagens/estados de erro e selos limpos só com texto e cor.
   * **Páginas iniciais e autenticação (`index.html` e `empresa.html`):** navegação limpa com âncoras, hero em 2 colunas com prévia em HTML/CSS (carteira do cidadão e painel ESG B2B), faixa de 4 diferenciais, passos do ciclo, chamada para ação em verde-escuro sólido e rodapé institucional. As contas de demonstração saíram da tela inicial e passaram para um painel recolhível no rodapé das telas de login (*Contas de demonstração*, com preenchimento em 1 clique).
   * **Suavização de degradês e navegação robusta:** removidos degradês de botões, cabeçalho, abas, logo, títulos e toasts (degradê sutil mantido apenas no card da carteira); seleção de abas refatorada para atributos `data-aba`.
   * **Integração com `fix/correcoes-apresentacao` (`165/165` testes):** incorporadas todas as correções de segurança, backend e regras funcionais da `main` no novo design (tabela de 8 colunas e ativar/desativar na US04, novos campos de oferta com descrição/validade/percentual/promoção, limites de `100 kg` e `500 pts` na US01, descrição da oferta e proteção XSS na US03, botão *Buscar pontos de coleta* sem saldo na US05, link `mailto:` e aviso explicativo na US08).
   * **Simulador de Ganhos e sincronização da conta demo (Alex):** o modal da carteira do cidadão passou a funcionar exclusivamente como **`Simulador de Ganhos`** local (sem chamar `POST /api/coletas`, sem alterar saldo e com botão para *Ver pontos de coleta*), mantendo o endpoint `POST /api/coletas` no backend para o futuro perfil de operador do ponto e os testes automatizados. O `data.sql` foi sincronizado para que as 4 entregas validadas do Alex (`24,5 kg` + `25` bônus) fechem exatamente em `1.250 pontos` (`R$ 25,00`), com aviso explícito de conta de demonstração e selo **`Validado no ponto de coleta`** em cada registro do histórico.

