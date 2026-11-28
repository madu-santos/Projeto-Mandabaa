# Registro de Uso de IA e Revisão Humana — Sprint 6, Pessoa 1 (US02)

| Campo | Registro |
| :--- | :--- |
| **Responsável** | Pessoa 1 — Cybelle |
| **Data** | 28/11/2026 |
| **IA utilizada** | Claude Code (Anthropic), modelo informado pelo ambiente: Claude Sonnet 5.5 |
| **Entradas** | PDF "Sprint 6 - Explicações", divisão de tarefas do grupo, história US02 e US08 no Notion, repositório |
| **Revisão humana** | ⬜ **Pendente** — Cybelle precisa ler, entender e confirmar |

## Prompts (resumo)

1. Envio da divisão da Sprint 6 e pergunta sobre o que fazer como Pessoa 1.
2. Pedido para ler os critérios no Notion.
3. "Você consegue implementar toda a minha parte?" — a IA propôs decisões e a forma de trabalho.
4. "Pode começar a implementar."

## Decisões propostas pela IA e aceitas ao autorizar o início

| Decisão | Valor |
| :--- | :--- |
| Raio de busca | 10 km |
| Dado desatualizado | mais de 90 dias sem atualização |
| Login para buscar | não exige |
| Rota | link para o Google Maps |
| Dados | fictícios (Rio Tinto, Mamanguape, João Pessoa) |

⚠️ Falta o **grupo** confirmar essas decisões e a estrutura compartilhada com a US08.

## O que foi gerado

- `src/main/java/com/mandabaa/pontos/` (entidade, repositório, DTO, serviço, controlador)
- `src/main/java/com/mandabaa/configuracao/ConfiguracaoRelogio.java`
- `src/test/java/com/mandabaa/pontos/` (40 testes do serviço e 3 das rotas)
- `docs/acordo-sprint6.md` (proposta de estrutura compartilhada)
- `src/main/resources/static/pontos.js` e `pontos.css`; pequenas mudanças em `index.html` e `script.js`
- 4 pontos fictícios em `data.sql`
- Roteiro e checklist da US02

## Comandos e resultados reais (28/11/2026)

| Ação | Resultado |
| :--- | :--- |
| `mvn test` com o serviço vazio (RED) | 91 testes: 36 falhando (10 falhas e 26 erros), todos da US02 |
| `mvn test` após implementação mínima (GREEN) | 91/91 |
| `mvn test` após refatoração | 91/91 |
| `mvn test` com os testes das rotas | 94/94 |
| Reavaliação: 4 testes reproduzindo 2 defeitos (RED) | 4 falhando de 98 |
| Correção dos 2 defeitos (GREEN) | 98/98 |
| Aplicação + PostgreSQL 16 em Docker (porta 5499) | Rotas e tela conferidas; erros devolvem HTTP 400 |

Ambiente: JDK 21.0.9. O `docker-compose.yml` define PostgreSQL 15; a verificação usou a versão 16.

## O que foi refatorado e por quê

- `CalculadoraDistancia`: isola a fórmula de Haversine.
- `ConversorPontoColeta`: concentra a regra "nunca apresentar como confirmado o que está ausente ou desatualizado".
- `ServicoBuscaPontos`: ficou só com validação, filtro e ordenação.
- Constantes nomeadas para raio, validade e tamanhos mínimos.

## Não verificado

- Pedido real de permissão de localização do navegador (foi simulado).
- Abertura do Google Maps pelo link.
- Execução pelo `docker compose` completo (app em container).

## Observado fora do escopo (avisar a Pessoa 4)

- `script.js` envia `bonusRecebido`, mas `SolicitacaoColetaDTO` espera `bonus` (já listado na divisão da Sprint 6).

## Defeitos encontrados na reavaliação (corrigidos)

1. `latitude=NaN` era aceita e devolvia lista vazia. Agora devolve HTTP 400.
2. Um dia da semana inválido em um ponto derrubava a busca inteira e expunha mensagem técnica. Agora o horário daquele ponto aparece como "Indisponível".
