# Relatório Técnico de Implementação — Sprint 6, Pessoa 3 (US08 e Segurança)

| Campo | Registro |
| :--- | :--- |
| **Responsável** | Pessoa 3 — US08 (Verificação dos Pontos de Coleta) e Controle de Acesso / Segurança |
| **Data** | 30/11/2026 |
| **Ambiente** | Java 21, Spring Boot 3.3.5, Spring Security 6, JJWT 0.12.6, PostgreSQL 15, JUnit 5 + Mockito |
| **Branch** | `sprint6-pessoa3-us08-seguranca` |
| **Entradas** | Divisão de tarefas da Sprint 6, Critérios de Aceitação da US08, Requisitos de Segurança (BCrypt, JWT, RBAC USUARIO/EMPRESA), `docs/acordo-sprint6.md` e código-base do repositório |
| **Status** | ✅ **Concluído e Validado** — Código, testes TDD e segurança aprovados |

---

## 1. Roteiro de Implementação e Etapas Executadas

1. **Alinhamento e Análise de Contrato:**
   - Análise detalhada do repositório (dependências no `pom.xml`, entidades, controllers de login/cadastro, pontos de coleta criados pela Pessoa 1, `data.sql` e frontend em `static/`).
   - Apresentação de diagnóstico da autenticação existente e proposta de contrato de verificação da US08, perfis (`USUARIO`/`EMPRESA`) e rotas seguras.
2. **Fase RED do TDD:**
   - Criação **estrita** das classes de testes unitários com JUnit 5 + Mockito estruturados nos blocos `// GIVEN`, `// WHEN`, `// THEN`:
     - US08: consulta de ponto verificado, ponto pendente/não verificado e erro em ponto inexistente.
     - Segurança e Senhas: armazenamento de senhas com hash BCrypt (nunca texto puro) e validação de login.
     - Controle de Acesso: geração e validação de token JWT, claims de perfil e bloqueio de `USUARIO` em rota exclusiva de `EMPRESA`.
   - Garantia de falha inicial controlada (RED) antes de qualquer implementação de código de produção.
3. **Fase GREEN do TDD:**
   - Implementação mínima necessária no código de produção para que todos os testes passassem:
     - Dependências no `pom.xml` (`spring-boot-starter-security`, `jjwt-api`, `jjwt-impl`, `jjwt-jackson`, `spring-security-test`).
     - Entidade `PontoColeta`, DTO, conversor, serviço de busca por ID e endpoint `GET /api/pontos/{id}`.
     - Criptografia com `BCryptPasswordEncoder`, serviço de autenticação com geração de token JWT.
     - Filtro de autorização Bearer (`OncePerRequestFilter`), cadeia de segurança stateless e RBAC.
     - Integração no frontend (`pontos.js`, `pontos.css` e `script.js`) para exibição visual do selo de auditoria e envio do cabeçalho `Authorization: Bearer <token>`.
4. **Fase REFACTOR do TDD:**
   - Revisão e refatoração do código com foco em boas práticas de engenharia de software:
     - Princípio da Responsabilidade Única (SRP) e extração de métodos auxiliares coesos em `ServicoAutenticacao`.
     - Tratamento centralizado de `AuthenticationException` (401) e `AccessDeniedException` (403) no `ManipuladorGlobalDeExcecoes`.
     - Remoção de código duplicado e centralização da resposta JSON de erro no `ConfiguracaoSeguranca`.
     - Extração de constantes nomeadas em `ConversorPontoColeta`, `ServicoBuscaPontos` e `ProvedorTokenJwt`.
     - Reexecução do `mvn test` confirmando que 100% dos testes continuam verdes.
5. **Documentação e Validação Final:**
   - Elaboração deste relatório técnico consolidando todas as etapas executadas e validação da suíte de testes.

---

## 2. O Que Foi Gerado e Implementado

### 2.1. Segurança e Criptografia de Senhas (BCrypt)
- **Bean Central de Criptografia:** Criação do bean `PasswordEncoder` com implementação `BCryptPasswordEncoder` em `ConfiguracaoSeguranca.java`.
- **Armazenamento Seguro:** Atualização do método `cadastrar` no `ServicoAutenticacao.java` para persistir senhas exclusivamente como hash BCrypt.
- **Migração Transparente de Legado:** Implementação de suporte defensivo no `validarESincronizarSenha`: caso um usuário antigo possua senha legada em texto plano, o sistema valida a credencial e imediatamente realiza o upgrade automático para hash BCrypt no banco.
- **Massa de Dados (`data.sql`):** Atualização das senhas iniciais de demonstração (Alex, Maria e Empresa) para hashes BCrypt válidos (custo 10).

### 2.2. Autenticação e Emissão de Token JWT
- **Dependências no `pom.xml`:** Inclusão das bibliotecas oficiais do JJWT (versão `0.12.6`).
- **`ProvedorTokenJwt`:** Gerador e validador de tokens baseados em HMAC-SHA256, assinados com chave segura de 256 bits (`mandabaa.jwt.segredo`).
- **Claims Padronizadas:** Token embute os dados do usuário (`id`, `nome`, `cpf`, `perfil`), momento de emissão (`iat`) e data de expiração (`exp`, configurável, padrão 24 horas).
- **`UsuarioAutenticado` e `ContextoSeguranca`:** Modelo de representação do principal autenticado e utilitário para recuperação da sessão no contexto da requisição (`SecurityContextHolder`).

### 2.3. Controle de Acesso Baseado em Perfis (RBAC)
- **Enum `Perfil`:** Definição dos papéis `USUARIO` e `EMPRESA`.
- **Entidade `Usuario`:** Adição do campo `perfil` com mapeamento `@Enumerated(EnumType.STRING)`.
- **`FiltroAutenticacaoJwt`:** Filtro `OncePerRequestFilter` que extrai o token do cabeçalho `Authorization: Bearer <token>`, valida a assinatura e registra a autoridade `ROLE_USUARIO` ou `ROLE_EMPRESA`.
- **Regras da Cadeia de Segurança (`ConfiguracaoSeguranca`):**
  - Rotas públicas: `/api/auth/**`, `GET /api/pontos/**`, `GET /api/ofertas/**`, `POST /api/empresas` e recursos estáticos (`/`, `*.html`, `*.css`, `*.js`).
  - Rotas exclusivas de parceiros: `/api/empresas/**` exige autoridade `ROLE_EMPRESA` (usuários comuns recebem HTTP 403 Forbidden).
  - Rotas autenticadas gerais: `/api/carteira/**`, `/api/coletas/**`, `/api/resgates/**` exigem token válido.

### 2.4. US08 — Consulta da Situação de Verificação dos Pontos de Coleta
- **Modelo de Dados (`PontoColeta`):** Inclusão dos campos de auditoria técnica:
  - `itensVerificados` (descrição dos itens checados presencialmente: balança, materiais aceitos, horário);
  - `responsavelVerificacao` (nome do auditor ou entidade responsável);
  - `canalContato` (e-mail ou telefone para denúncias e dúvidas);
  - Além de `verificado` (booleano) e `dataVerificacao`.
- **DTO e Conversão (`PontoColetaDTO` e `ConversorPontoColeta`):**
  - Mapeamento completo dos dados de verificação.
  - Atributo computado `significadoVerificacao` explicando em português claro o nível de confiabilidade:
    - *Ativo:* Ponto com vistoria presencial confirmada e dados atualizados nos últimos 90 dias.
    - *Desatualizado:* Ponto com vistoria presencial anterior, porém sem atualização cadastral recente.
    - *Não Verificado:* Ponto comunitário ou parceiro sem vistoria presencial da equipe.
- **Serviço e Endpoint:**
  - `ServicoBuscaPontos.buscarPorId(Long id)`: busca detalhada com validação defensiva e lançamento de `RecursoNaoEncontradoExcecao`.
  - `ControladorPontoColeta`: endpoint REST `GET /api/pontos/{id}`.
- **Frontend (`pontos.js` e `pontos.css`):**
  - Renderização do selo de auditoria com badge visual ("Verificação Presencial Ativa", "Verificação Desatualizada" ou "Pendente de Auditoria").
  - Painel com detalhes técnicos: data da vistoria, responsável técnico, itens verificados e link direto de denúncia/contato.

### 2.5. Testes Unitários e de Integração
- `ServicoVerificacaoPontoTest.java`: 3 testes unitários cobrindo todos os cenários da US08.
- `SegurancaSenhaTest.java`: 3 testes unitários cobrindo armazenamento BCrypt e validação de login com credenciais válidas e inválidas.
- `ControleAcessoTokenTest.java`: 3 testes unitários cobrindo claims JWT, autorização de USUARIO vs. EMPRESA e bloqueio 403.
- `ProvedorTokenJwtTest.java`: 3 testes cobrindo geração, expiração e rejeição de tokens corrompidos.
- `SegurancaRotasTest.java`: 6 testes de integração MockMvc validando proteção de rotas públicas, privadas e restritas por papel.

---

## 3. Ciclo TDD: RED, GREEN e REFACTOR

| Fase | Ação Executada | Status dos Testes |
| :--- | :--- | :--- |
| **RED** | Criação das classes de teste unitário (`ServicoVerificacaoPontoTest`, `SegurancaSenhaTest`, `ControleAcessoTokenTest`) antes do código de produção. | **5 Erros de compilação esperados** (falha inicial constatada com sucesso). |
| **GREEN** | Implementação das dependências no `pom.xml`, entidades, serviços de segurança, JWT, BCrypt, endpoints da US08 e frontend. | **121/121 testes passando** (`BUILD SUCCESS`). |
| **REFACTOR** | Modularização com SRP em `ServicoAutenticacao`, eliminação de literais mágicos, desacoplamento do filtro JWT e tratamento centralizado de 401/403. | **121/121 testes passando** (`BUILD SUCCESS`). |

---

## 4. O Que Foi Refatorado e Por Quê

1. **`ManipuladorGlobalDeExcecoes`:**
   - Adicionados handlers para `AuthenticationException` (401 Unauthorized) e `AccessDeniedException` (403 Forbidden).
   - Extração das constantes `CHAVE_STATUS`, `CHAVE_MENSAGEM` e `STATUS_ERRO`, garantindo o padrão do projeto `{"status": "ERRO", "mensagem": "..."}`.
2. **`ServicoAutenticacao`:**
   - Aplicação de Responsabilidade Única (SRP): decomposição dos métodos extensos `autenticar` e `cadastrar` em métodos utilitários privados coesos (`validarDadosLogin`, `buscarUsuarioPorIdentificador`, `validarESincronizarSenha`, `validarDadosCadastro`, `montarRespostaAutenticada` e `formatarCpf`).
   - Isolamento da lógica de migração de senhas legadas para BCrypt.
3. **`ConversorPontoColeta`:**
   - Eliminação de strings literais dispersas mediante criação das constantes `SIGNIFICADO_VERIFICADO_ATIVO`, `SIGNIFICADO_VERIFICADO_DESATUALIZADO` e `SIGNIFICADO_NAO_VERIFICADO`.
4. **`ServicoBuscaPontos`:**
   - Criação do método `validarId(Long id)` e definição das constantes `MENSAGEM_ID_OBRIGATORIO` e `MENSAGEM_PONTO_NAO_ENCONTRADO`.
5. **`ProvedorTokenJwt`:**
   - Definição de constantes públicas para as claims JWT (`CLAIM_ID`, `CLAIM_NOME`, `CLAIM_CPF`, `CLAIM_PERFIL`), garantindo consistência e facilitando manutenção.
   - Extração do método utilitário `extrairId(claims)` com tratamento seguro de tipos (`Long` e `Number`).
6. **`FiltroAutenticacaoJwt`:**
   - Separação de responsabilidades: o método `doFilterInternal` coordena a cadeia HTTP, enquanto o método privado `autenticarUsuarioNoContexto` lida exclusivamente com a montagem e injeção do token no `SecurityContextHolder`.
7. **`ConfiguracaoSeguranca`:**
   - Eliminação de código duplicado de resposta HTTP nas exceções de segurança através do método reutilizável `responderErroJson(response, status, mensagem)` e constantes `MENSAGEM_NAO_AUTORIZADO` e `MENSAGEM_ACESSO_NEGADO`.

---

## 5. Revisões Técnicas e Decisões de Arquitetura

1. **Isolamento de Filtros em Testes de Fatia (`@WebMvcTest`):**
   - O `FiltroAutenticacaoJwt` não foi anotado com `@Component` diretamente, sendo registrado via `@Bean` no `ConfiguracaoSeguranca`. Isso evita que testes de controladores que usam `@WebMvcTest` tentem carregar o filtro sem suas dependências de serviço.
2. **Alinhamento do Segredo JWT:**
   - Padronizado o segredo padrão HMAC-SHA256 para possuir mais de 256 bits tanto em produção quanto em instâncias de teste, evitando exceções `WeakKeyException` ou inconsistências de assinatura.
3. **Desbloqueio de Compilação da Branch `main`:**
   - Identificou-se que o merge anterior de ofertas na `main` continha referências pendentes na classe de serviço da Pessoa 2 (`findByIdAndEmpresaId`, `setEmpresa`, etc.). Foram adicionados os métodos necessários em `Oferta`, `RepositorioOferta` e `RepositorioResgate` para garantir a compilação limpa de todo o projeto antes da entrega da Sprint 6.
4. **Respeito Absoluto aos Testes Unitários da Fase RED:**
   - Nenhuma linha ou expectativa dos testes unitários criados inicialmente foi afrouxada ou modificada durante as fases GREEN e REFACTOR.
