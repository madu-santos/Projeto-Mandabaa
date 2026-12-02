# Roteiro de Teste de Aceitação — US04: Gestão de Ofertas e Portal B2B de Empresas

| Campo | Informação |
| :--- | :--- |
| **História** | US04 — Cadastro e Gestão de Ofertas por Empresas Parceiras (8 SP — Importante — Sprint 6) |
| **Elaborado por** | Pessoa 5 (Testes de Integração e Validação da Entrega) |
| **Telas** | `http://localhost:8088/empresa.html` (Docker) ou `http://localhost:8080/empresa.html` (IntelliJ) |
| **APIs usadas** | `POST /api/empresa/auth/login` • `POST /api/empresa/auth/cadastro` • `POST /api/empresa/ofertas` • `POST /api/empresa/cupons/validar` • `GET /api/resgates/cashback/pendentes` • `PATCH /api/resgates/{id}/confirmar-pagamento` • `GET /api/empresa/relatorio-esg` |
| **Conta de demonstração** | E-mail: `verde@empresa.com` • Senha: `123456` (já cadastrada no `data.sql`) |

---

## Antes de começar

1. Subir o sistema + banco (`docker compose up --build` → acessar `http://localhost:8088/empresa.html`).
2. Opcionalmente, restaurar os dados de demonstração com `docs/roteiros-aceitacao/restaurar-demo.sql`.

---

## Cenário 1 — Login no Portal da Empresa e Acesso ao Certificado ESG

| # | Passo | Dados a informar | Resultado esperado |
| :-: | :--- | :--- | :--- |
| 1 | Abrir `empresa.html` | — | Tela de acesso do Portal de Empresas Parceiras |
| 2 | Informar credenciais e clicar em **Entrar** | E-mail: `verde@empresa.com` • Senha: `123456` | Acesso liberado com token JWT (`ROLE_EMPRESA`) e nome **Supermercado Verde** no cabeçalho |
| 3 | Abrir a aba **Relatório / Certificado ESG** | — | Exibe métricas da empresa (cupons validados, lotes, impacto ambiental) sem erro |

| Resultado observado | |
| :--- | :--- |
| **Situação** | ☐ Aprovado  ☐ Reprovado  ☐ Pendente |
| **Evidência** | |

---

## Cenário 2 — Cadastrar Nova Oferta e Conferir no Catálogo do Cidadão

| # | Passo | Dados a informar | Resultado esperado |
| :-: | :--- | :--- | :--- |
| 1 | No portal `empresa.html`, abrir a aba **Ofertas** | — | Formulário de cadastro e lista de ofertas da empresa |
| 2 | Preencher e salvar uma nova oferta de cupom | Título: `Desconto de 15% Orgânicos` • Tipo: `CUPOM` • Pontos: `300` • Estoque: `10` • Validade: data futura • Condições: `Compras acima de R$ 40` | Oferta salva com sucesso e exibida na lista |
| 3 | Abrir `index.html` na aba **Benefícios** | — | A nova oferta **Desconto de 15% Orgânicos (300 pontos)** aparece no catálogo do cidadão |

| Resultado observado | |
| :--- | :--- |
| **Situação** | ☐ Aprovado  ☐ Reprovado  ☐ Pendente |
| **Evidência** | |

---

## Cenário 3 — Validação de Cupom no Caixa e Confirmação de Cashback PIX

| # | Passo | Dados a informar | Resultado esperado |
| :-: | :--- | :--- | :--- |
| 1 | No `index.html` (logado como `alex@mandabaa.com` / `123456`), resgatar 1 cupom e 1 cashback | Chave PIX: `alex@pix.com` | Cupom aparece em **Meus Resgates** como `DISPONIVEL` (anotar o código); cashback aparece como `PAGAMENTO_PENDENTE` |
| 2 | Voltar ao `empresa.html`, aba **Validador de Caixa** | Digitar o código do cupom e clicar em **Validar** | Mensagem de cupom válido e baixa confirmada |
| 3 | Na mesma aba, localizar o cashback pendente e clicar em **Confirmar Pagamento** | — | Cashback sai da lista de pendentes com aviso de confirmação |
| 4 | Voltar ao `index.html`, aba **Meus Resgates** (F5) | — | Cupom agora aparece como **`UTILIZADO`** e cashback como **`PAGAMENTO_CONFIRMADO`** |

| Resultado observado | |
| :--- | :--- |
| **Situação** | ☐ Aprovado  ☐ Reprovado  ☐ Pendente |
| **Evidência** | |

---

## Cenário 4 — Erro: Cadastro de Oferta com Campos Obrigatórios Vazios ou Cupom Já Utilizado

| # | Passo | Dados a informar | Resultado esperado |
| :-: | :--- | :--- | :--- |
| 1 | Tentar cadastrar oferta sem título ou com custo `0` | Campos vazios / custo `0` | Sistema recusa com mensagem clara de validação (sem HTTP 500) |
| 2 | No **Validador de Caixa**, tentar validar novamente o mesmo código de cupom do Cenário 3 | Mesmo código já utilizado | Sistema informa que o cupom já foi utilizado ou não está mais disponível |

| Resultado observado | |
| :--- | :--- |
| **Situação** | ☐ Aprovado  ☐ Reprovado  ☐ Pendente |
| **Evidência** | |
