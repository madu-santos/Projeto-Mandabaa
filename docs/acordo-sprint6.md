# Acordo da Sprint 6 — estruturas compartilhadas

**Situação:** ⬜ PROPOSTA — ainda não confirmada pelo grupo.

| Parte | Quem preenche | Confirmação |
| :--- | :--- | :---: |
| 1. Pontos de coleta | Pessoa 1 (preenchido) e Pessoa 3 | ⬜ Pessoa 1 ⬜ Pessoa 3 |
| 2. Empresas e usuários | Pessoas 2 e 3 | ⬜ |
| 3. Rotas e autenticação | Pessoa 3 | ⬜ |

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

A Pessoa 3 vai precisar de colunas novas (responsável, contato, abrangência da verificação). Combinar os nomes aqui antes de criar.

### Pontos a decidir pelo grupo

- [ ] Raio de busca de **10 km**.
- [ ] Dados válidos por **90 dias**.
- [ ] Um ponto verificado, mas com dados desatualizados, continua com o selo "verificado"? Hoje **sim**, acompanhado do selo "Dados desatualizados".

## 2. Empresas e usuários

_A preencher pelas Pessoas 2 e 3._

## 3. Autenticação

_A preencher pela Pessoa 3. Se o login passar a proteger todas as rotas `/api/**`, as rotas de pontos acima precisam continuar públicas (ou a tela de busca precisa enviar a autenticação)._
