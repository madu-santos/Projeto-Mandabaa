# Registro de Uso de IA e Revisão Humana — Sprint 6, Pessoa 4 (Correções e Conclusão dos Fluxos Anteriores)

| Campo | Registro |
| :--- | :--- |
| **Responsável** | Pessoa 4 — Maiza Gomes de Moura |
| **Data** | 01/12/2026 (revisado em 02/12/2026) |
| **IA utilizada** | Gemini (Antigravity) |
| **Ambiente** | Java 21 (Docker) / JDK 25 (Maven local), Spring Boot 3.3.5, Spring Security 6, PostgreSQL 15, JUnit 5 + Mockito |
| **Entradas** | Escopo oficial da Pessoa 4 na Sprint 6, observações da Pessoa 1 (`sprint6-pessoa1-us02.md`), checklist da US03 (`us03-checklist-aceite.md`) e código da branch `main` |
| **Revisão humana** | ✅ **Revisado por Maiza em 02/12/2026.** Alterações lidas, fluxos validados no navegador e suíte de testes confirmada. |

---

## 1. Escopo Executado (Pessoa 4 — Sprint 6)

1. **Corrigir o envio e o recebimento do bônus no registro de coleta (US01):**
   - Frontend ([script.js](../../src/main/resources/static/script.js)) enviava `bonusRecebido`, mas [SolicitacaoColetaDTO.java](../../src/main/java/com/mandabaa/coletas/dto/SolicitacaoColetaDTO.java) esperava `bonus`.
   - Corrigido o frontend para enviar `bonus` (validando bônus negativo/inválido antes do envio) e adicionado `@JsonAlias("bonusRecebido")` no DTO para compatibilidade com clientes antigos.
2. **Corrigir o cadastro quando o CPF não for informado:**
   - [ServicoAutenticacao.java](../../src/main/java/com/mandabaa/usuarios/servico/ServicoAutenticacao.java) convertia `""` / `"   "` para `""` em `formatarCpf`, provocando colisão na constraint `UNIQUE` do PostgreSQL a partir do 2º usuário cadastrado sem CPF.
   - `formatarCpf` agora retorna `null` quando o CPF está vazio ou em branco, e rejeita CPFs informados fora do padrão de 11 dígitos numéricos (`IllegalArgumentException`).
3. **Ajustar validações de peso e tratamento de entradas inválidas:**
   - [ServicoColeta.java](../../src/main/java/com/mandabaa/coletas/servico/ServicoColeta.java): `validarParametrosEntrega` agora usa `!Double.isFinite(pesoKg)` para recusar `Double.NaN` e `Infinity` (antes passavam por `pesoKg <= 0.0`).
   - [ManipuladorGlobalDeExcecoes.java](../../src/main/java/com/mandabaa/comum/excecao/ManipuladorGlobalDeExcecoes.java): adicionados handlers HTTP 400 para `MethodArgumentNotValidException`, `HttpMessageNotReadableException`, `MethodArgumentTypeMismatchException` e `MissingServletRequestParameterException` (evitando HTTP 500 em entradas inválidas).
4. **Alinhar os textos e a regra de conversão do cashback:**
   - Regra oficial unificada em `100 pontos = R$ 2,00` (`R$ 0,02` por ponto via `ServicoCarteira.VALOR_POR_PONTO` e `ServicoResgate.calcularValorCashbackEmReais`).
   - Ajustados [data.sql](../../src/main/resources/data.sql) e [restaurar-demo.sql](../roteiros-aceitacao/restaurar-demo.sql): oferta `Cashback de R$ 5,00` alinhada de `800` para `250` pontos (`250 × R$ 0,02 = R$ 5,00`).
   - Alinhados os textos em [index.html](../../src/main/resources/static/index.html) (removido *"cashback na hora via PIX"* para *"solicitações de cashback via PIX após confirmação"*), [ServicoResgate.java](../../src/main/java/com/mandabaa/carteira/servico/ServicoResgate.java) e [empresa.html](../../src/main/resources/static/empresa.html).
5. **Implementar comportamentos pendentes da US03 (situações de cupons e cashback):**
   - [ServicoResgate.java](../../src/main/java/com/mandabaa/carteira/servico/ServicoResgate.java) e [ControladorResgate.java](../../src/main/java/com/mandabaa/carteira/controlador/ControladorResgate.java):
     - Expiração automática para `EXPIRADO` quando o cupom `DISPONIVEL` tiver oferta vencida (`listarResgatesDoUsuario` e `ServicoEmpresa.validarCupom`).
     - Atualização de situação de cupons (`DISPONIVEL` → `UTILIZADO` / `EXPIRADO`) e confirmação de pagamento de cashback (`PAGAMENTO_PENDENTE` → `PAGAMENTO_CONFIRMADO`) via `PATCH /api/resgates/{id}/situacao`, `/utilizar`, `/confirmar-pagamento` e `GET /api/resgates/cashback/pendentes`.
   - Segurança ([ConfiguracaoSeguranca.java](../../src/main/java/com/mandabaa/seguranca/ConfiguracaoSeguranca.java)): rotas `PATCH /api/resgates/**` e `GET /api/resgates/cashback/**` restritas a `ROLE_EMPRESA`.
   - Painel de confirmação de cashbacks PIX pendentes integrado à aba *Validador de Caixa* em [empresa.html](../../src/main/resources/static/empresa.html) e [empresa.js](../../src/main/resources/static/empresa.js).
6. **Testes TDD (RED → GREEN) e evidências:**
   - Criados 14 novos testes em 4 classes:
     - `ControladorColetaValidacaoTest` (3 testes)
     - `ServicoAutenticacaoCpfTest` (4 testes)
     - `ServicoColetaValidacaoPesoTest` (1 teste)
     - `ServicoResgateSituacoesTest` (6 testes)

---

## 2. Evidências Reais de Execução (01/12/2026)

| Etapa | Resultado | Arquivo de Evidência |
| :--- | :--- | :--- |
| 🔴 **RED (Compilação US03)** | Falha esperada por ausência dos novos métodos de situação/conversão em `ServicoResgate` | `evidencias/sprint6-pessoa4-1-red.txt` |
| 🔴 **RED (Defeitos reproduzidos)** | **7 falhas em 8 testes** reproduzindo envio de `bonusRecebido`, HTTP 500 em JSON/rota inválida, `Double.NaN` aceito, CPF vazio gravado como `""` e CPF curto não rejeitado | `evidencias/sprint6-pessoa4-2-red-defeitos.txt` |
| 🟢 **GREEN (Suíte completa)** | **`Tests run: 145, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`)** | `evidencias/sprint6-pessoa4-3-green.txt` |
