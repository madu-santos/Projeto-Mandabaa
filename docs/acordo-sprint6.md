# Acordo da Sprint 6 — estruturas compartilhadas

**Situação:** ✅ IMPLEMENTADO E INTEGRADO NA SPRINT 6 (validado com 157/157 testes automatizados em 02/12/2026).

| Parte | Quem preenche | Confirmação |
| :--- | :--- | :---: |
| 1. Pontos de coleta (US02 + US08) | Pessoa 1 e Pessoa 3 | ✅ Implementado e integrado |
| 2. Empresas e usuários (US04 + B2B) | Pessoas 2, 3 e 4 | ✅ Implementado e integrado |
| 3. Rotas e autenticação (BCrypt + JWT + RBAC) | Pessoa 3 | ✅ Implementado e integrado |

## 1. Pontos de coleta

### Tabela `ponto_coleta` (classe `com.mandabaa.pontos.entidade.PontoColeta`)

| Coluna | Tipo | Obrigatória | Observação |
| :--- | :--- | :---: | :--- |
| `id` | número | sim | gerado pelo banco |
| `nome` | texto | sim | |
| `endereco` | texto | sim | |
| `bairro` | texto | não | |
| `cidade` | texto | sim | |
| `cep` | texto | não | ex.: `58297-000` |
| `latitude`, `longitude` | decimal | não | sem elas o ponto não entra na busca por proximidade |
| `dias_funcionamento` | texto | não | `MONDAY,TUESDAY,...` (nomes em inglês do Java) |
| `horario_abertura`, `horario_fechamento` | hora | não | não atende horário que atravessa a meia-noite |
| `condicoes_recebimento` | texto | não | |
| `limite_entrega_kg` | decimal | não | |
| `verificado` | verdadeiro/falso | sim | padrão: falso |
| `data_verificacao` | data | não | sem data, o ponto **não** é mostrado como verificado |
| `origem_dados` | texto | não | |
| `data_atualizacao` | data | não | sem data ou com mais de 90 dias = desatualizado |

### Rotas (não exigem login)

| Rota | Resposta |
| :--- | :--- |
| `GET /api/pontos/proximos?latitude=&longitude=` | pontos num raio de 10 km, do mais perto ao mais longe |
| `GET /api/pontos/busca?termo=` | pontos por bairro, cidade ou CEP |

Erro de entrada: HTTP 400 com `{"status":"ERRO","mensagem":"..."}`.

Campos de cada ponto na resposta: `id, nome, endereco, bairro, cidade, cep, distanciaKm, horarioFuncionamento, condicoesRecebimento, limiteEntrega, statusFuncionamento (ABERTO, FECHADO, INDISPONIVEL), verificado, dataVerificacao, origemDados, dataAtualizacao, dadosDesatualizados, linkRota`.

### Divisão proposta com a US08

| Item | Responsável |
| :--- | :--- |
| Tabela do ponto, busca, selo "verificado" e data | Pessoa 1 (feito) |
| O que a verificação abrange e o significado dela | Pessoa 3 |
| Organização responsável e canal de contato | Pessoa 3 |
| Sinalizar informação incorreta ou desatualizada | Pessoa 3 |
| Tela de detalhes do ponto | Pessoa 3 |

**Colunas adicionadas na US08 em `ponto_coleta` (implementadas pela Pessoa 3):**
* `itens_verificados` (texto) — lista do que foi auditado na verificação.
* `responsavel_verificacao` (texto) — organização/equipe responsável pela verificação.
* `canal_contato` (texto) — canal oficial para dúvidas ou reporte de inconsistências.
* **Rota pública adicionada:** `GET /api/pontos/{id}` — retorna os detalhes completos de verificação/auditoria do ponto.

### Pontos decididos e implementados pelo grupo

- [x] Raio de busca de **10 km** (`ServicoBuscaPontos` + `CalculadoraDistancia`).
- [x] Dados válidos por **90 dias** (sem data ou acima de 90 dias sinaliza `dadosDesatualizados = true`).
- [x] Ponto verificado com dados desatualizados mantém o selo "Verificado" acompanhado do alerta "Dados desatualizados".

## 2. Empresas e usuários (Implementado)

* **Usuários / Cidadãos (`usuarios/` — tabela `usuario`):**
  * Cadastro (`POST /api/auth/cadastro`) e login (`POST /api/auth/login`) com senha protegida via **BCrypt** e retorno de token **JWT** (`perfil = USUARIO` → `ROLE_USUARIO`).
  * Campo `cpf` é **opcional** (permite múltiplos cadastros sem CPF sem violar unicidade).
* **Empresas Parceiras e Ofertas (US04 + Portal B2B):**
  * **Módulo `parceiros/` (`EmpresaParceira`, `/api/empresas/**`):** cadastro de empresas parceiras (`POST /api/empresas`), listagem pública (`GET /api/empresas`) e gestão de ofertas por empresa (`POST/GET/PUT/PATCH /api/empresas/{id}/ofertas`, protegido por `ROLE_EMPRESA`).
  * **Módulo `empresa/` (`Empresa`, `/api/empresa/**`):** autenticação B2B (`POST /api/empresa/auth/cadastro` e `POST /api/empresa/auth/login` gerando JWT com `ROLE_EMPRESA`), Portal B2B (`empresa.html`) com criação de ofertas, validação de cupons (`DISPONIVEL` → `UTILIZADO`/`EXPIRADO`), confirmação de cashback PIX (`PAGAMENTO_PENDENTE` → `PAGAMENTO_CONFIRMADO`), solicitação de lotes de PET e emissão de Certificado ESG.
  * *Nota arquitetural:* os dois módulos empresariais coexistem em funcionamento e cobertos por testes de integração (`EmpresasEOfertasIntegracaoTest`); a unificação em uma única entidade fica registrada como melhoria futura.

## 3. Autenticação e Controle de Acesso (Implementado)

Configuração stateless com **Spring Security 6 + BCrypt + JJWT 0.12.6** (`ConfiguracaoSeguranca`, `ProvedorTokenJwt`, `FiltroAutenticacaoJwt`):

* **Rotas públicas (`permitAll`):**
  * Autenticação: `/api/auth/**`, `/api/empresa/auth/**`
  * Busca e verificação de pontos (US02 e US08): `GET /api/pontos/**`
  * Catálogo público de ofertas e empresas: `GET /api/ofertas/**`, `GET /api/empresas`, `POST /api/empresas`
  * Frontend estático: `/`, `/index.html`, `/empresa.html`, `/*.css`, `/*.js`
* **Rotas exclusivas de Empresa (`hasRole("EMPRESA")`):**
  * `/api/empresas/**`, `/api/empresa/**`, `GET /api/resgates/cashback/**`, `PATCH /api/resgates/**`
* **Rotas autenticadas (`authenticated` — `ROLE_USUARIO` ou `ROLE_EMPRESA`):**
  * `/api/carteira/**`, `/api/coletas/**`, `/api/resgates/**` e demais rotas `/api/**`
* **Respostas de erro padronizadas em JSON:**
  * Token ausente ou inválido → **HTTP 401** (`{"status":"ERRO","mensagem":"..."}`)
  * Perfil sem permissão (ex.: cidadão tentando rota de empresa) → **HTTP 403** (`{"status":"ERRO","mensagem":"..."}`)
