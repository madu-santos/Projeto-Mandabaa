# Roteiro de Teste de Aceitação — US08 (Verificação dos Pontos) e Segurança/Controle de Acesso

| Campo | Informação |
| :--- | :--- |
| **Escopo** | US08 — Consulta da Verificação dos Pontos de Coleta (1 SP — Importante) + Segurança (BCrypt, JWT, RBAC) |
| **Elaborado por** | Pessoa 5 (Testes de Integração e Validação da Entrega) |
| **Telas** | `http://localhost:8088/index.html` (Docker) ou `http://localhost:8080/index.html` (IntelliJ) |
| **APIs usadas** | `GET /api/pontos/{id}` • `POST /api/auth/login` • `GET /api/carteira/1` • `GET /api/empresa/relatorio-esg` |
| **Contas de demonstração** | Cidadão: `alex@mandabaa.com` / `123456` • Empresa: `verde@empresa.com` / `123456` |

---

## Cenário 1 — US08: Ponto Verificado com Auditoria Ativa (Cooperativa Verde)

| # | Passo | Dados a informar | Resultado esperado |
| :-: | :--- | :--- | :--- |
| 1 | Abrir `index.html` (mesmo **sem fazer login**) e ir à seção **Pontos de Coleta** | Termo: `Rio Tinto` | Lista mostra **Cooperativa Verde** e **Ecoponto Central** (rota pública) |
| 2 | Clicar no nome **Cooperativa Verde** ou no botão **🛡️ Ver detalhes da verificação (US08)** | — | Expande o bloco **Auditoria e Verificação Técnica (US08)** exibindo selo `VERIFICADO EM 17/11/2026`, situação de vistoria presencial ativa, **itens auditados** (horário comercial, balança certificada, garrafas PET), **responsável** (`Supervisão Técnica Mandabaa`) e **canal de contato** (`suporte@mandabaa.com`) |

| Resultado observado | |
| :--- | :--- |
| **Situação** | ☑ Aprovado (pré-validado na tela em 02/12/2026)  ☐ Reprovado  ☐ Pendente |
| **Evidência** | Validado no navegador sem login em `http://localhost:8088/index.html`: cartão da **Cooperativa Verde** exibiu selos `ABERTO AGORA` e `✓ VERIFICADO EM 17/11/2026`, além do bloco expansível **Auditoria e Verificação Técnica (US08)** com itens auditados, responsável e `suporte@mandabaa.com`. |

---

## Cenário 2 — US08: Ponto Não Verificado e com Dados Desatualizados (Ecoponto Central)

| # | Passo | Dados a informar | Resultado esperado |
| :-: | :--- | :--- | :--- |
| 1 | Na mesma busca por `Rio Tinto`, clicar no nome **Ecoponto Central** ou no botão **ℹ️ Ver situação cadastral (US08)** | — | **Não** aparece como verificado; exibe selos `NÃO VERIFICADO` e `DADOS DESATUALIZADOS` (> 90 dias) e expande o bloco **Situação Cadastral (US08)** explicando o cadastro sem auditoria presencial, responsável (`Comunidade Local`) e contato (`ouvidoria@mandabaa.com`) |

| Resultado observado | |
| :--- | :--- |
| **Situação** | ☑ Aprovado (pré-validado na tela em 02/12/2026)  ☐ Reprovado  ☐ Pendente |
| **Evidência** | Validado no navegador em `http://localhost:8088/index.html`: **Ecoponto Central** exibiu `FUNCIONAMENTO INDISPONÍVEL`, `NÃO VERIFICADO`, `DADOS DESATUALIZADOS` e bloco **Situação Cadastral (US08)** com `ouvidoria@mandabaa.com`. |

---

## Cenário 3 — Segurança: Acesso Negado sem Token (401), Acesso Indevido por Perfil (403) e Senha Inválida

| # | Passo | Dados a informar | Resultado esperado |
| :-: | :--- | :--- | :--- |
| 1 | Tentar consultar a carteira sem token JWT (PowerShell ou navegador) | `Invoke-RestMethod http://localhost:8088/api/carteira/1` | HTTP **401 Unauthorized** com JSON `{"status":"ERRO","mensagem":"Acesso não autorizado. Token JWT ausente ou inválido."}` |
| 2 | Fazer login como cidadão (`alex@mandabaa.com` / `123456`) | — | Login aceito; recebe token JWT (`ROLE_USUARIO`) e acessa carteira, coletas e benefícios normalmente |
| 3 | Com o token do **cidadão**, tentar acessar rota exclusiva de empresa (`/api/empresa/relatorio-esg` ou `/api/resgates/cashback/pendentes`) | Cabeçalho `Authorization: Bearer <token-cidadao>` | HTTP **403 Forbidden** com JSON `{"status":"ERRO","mensagem":"Acesso negado. Seu perfil não tem permissão para acessar este recurso."}` |
| 4 | Na tela de login (`index.html`), tentar entrar com senha errada | `alex@mandabaa.com` / `errada` | Toast vermelho amigável **`Senha incorreta.`** (HTTP **400**, sem quebrar a página) |

| Resultado observado | |
| :--- | :--- |
| **Situação** | ☑ Aprovado (pré-validado na tela e na API em 02/12/2026)  ☐ Reprovado  ☐ Pendente |
| **Evidência** | Tela de login exibiu o alerta vermelho `Senha incorreta.` sem quebrar a página; bloqueios HTTP 401 (sem token/token adulterado) e HTTP 403 (`ROLE_USUARIO` em rota de `ROLE_EMPRESA`) comprovados em `SegurancaEValidacoesIntegracaoTest` (`157/157`). |
