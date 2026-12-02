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
| 1 | Abrir `index.html` (mesmo **sem fazer login**) e ir à busca de pontos | Termo: `Rio Tinto` | Lista mostra **Cooperativa Verde** e **Ecoponto Central** (rota pública) |
| 2 | Abrir os detalhes de **Cooperativa Verde** | — | Exibe selo de verificação ativa, data da verificação, **itens verificados** (balança certificada, materiais aceitos), **responsável** (`Supervisão Técnica Mandabaa`) e **canal de contato** (`suporte@mandabaa.com`) |

| Resultado observado | |
| :--- | :--- |
| **Situação** | ☐ Aprovado  ☐ Reprovado  ☐ Pendente |
| **Evidência** | |

---

## Cenário 2 — US08: Ponto Não Verificado e com Dados Desatualizados (Ecoponto Central)

| # | Passo | Dados a informar | Resultado esperado |
| :-: | :--- | :--- | :--- |
| 1 | Na mesma busca por `Rio Tinto`, abrir os detalhes de **Ecoponto Central** | — | **Não** aparece como verificado; exibe selo de pendente/não verificado, aviso de **dados desatualizados** (> 90 dias) e explicação clara do significado da verificação |

| Resultado observado | |
| :--- | :--- |
| **Situação** | ☐ Aprovado  ☐ Reprovado  ☐ Pendente |
| **Evidência** | |

---

## Cenário 3 — Segurança: Acesso Negado sem Token (401) e Acesso Indevido por Perfil (403)

| # | Passo | Dados a informar | Resultado esperado |
| :-: | :--- | :--- | :--- |
| 1 | Tentar consultar a carteira sem token JWT (PowerShell ou navegador) | `Invoke-RestMethod http://localhost:8088/api/carteira/1` | HTTP **401 Unauthorized** com JSON `{"status":"ERRO","mensagem":"Acesso não autorizado. Token JWT ausente ou inválido."}` |
| 2 | Fazer login como cidadão (`alex@mandabaa.com` / `123456`) | — | Login aceito; recebe token JWT (`ROLE_USUARIO`) e acessa carteira, coletas e benefícios normalmente |
| 3 | Com o token do **cidadão**, tentar acessar rota exclusiva de empresa (`/api/empresa/relatorio-esg` ou `/api/resgates/cashback/pendentes`) | Cabeçalho `Authorization: Bearer <token-cidadao>` | HTTP **403 Forbidden** com JSON `{"status":"ERRO","mensagem":"Acesso negado. Seu perfil não tem permissão para acessar este recurso."}` |
| 4 | Tentar login com senha errada | `alex@mandabaa.com` / `errada` | Mensagem amigável de credenciais inválidas (HTTP **400**, sem quebrar a página) |

| Resultado observado | |
| :--- | :--- |
| **Situação** | ☐ Aprovado  ☐ Reprovado  ☐ Pendente |
| **Evidência** | |
