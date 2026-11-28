# Roteiro de Teste de Aceitação — US02: Busca de Pontos de Coleta Próximos

| Campo | Informação |
| :--- | :--- |
| **História** | US02 — 5 SP — Essencial (Sprint 6) |
| **Responsável** | Pessoa 1 (Cybelle) |
| **Tela** | Botão **📍 Pontos de Coleta** no cabeçalho (com ou sem login) |
| **API** | `GET /api/pontos/proximos?latitude=&longitude=` • `GET /api/pontos/busca?termo=` |
| **Regras adotadas** | Raio de **10 km** • dados com mais de **90 dias** = desatualizados |

## Antes de começar

1. Subir o banco e a aplicação (`docs/guia-demonstracao-pessoa4.md`; conferir a porta, pois o `docker-compose.yml` atual usa app 8088 e banco 5433).
2. Abrir a tela e clicar em **📍 Pontos de Coleta**.
3. Os pontos são **fictícios** (vêm do `data.sql`). As datas são relativas a hoje.

| Ponto | Cidade | Situação preparada |
| :--- | :--- | :--- |
| Cooperativa Verde | Rio Tinto / Centro | Completo, verificado, atualizado |
| Ecoponto Central | Rio Tinto / Vila Regina | **Desatualizado** (120 dias), não verificado |
| Ponto Praça da Matriz | Mamanguape / Centro | **Dados ausentes** |
| Recicla Capital | João Pessoa | Fora do raio de Rio Tinto |

A busca não altera o banco, então os cenários podem ser feitos em qualquer ordem.

## Cenários

| # | Critério | Passos | Dados | Resultado esperado |
| :-: | :--- | :--- | :--- | :--- |
| 1 | Pontos próximos | Clicar em **Usar minha localização** e **permitir** | — | Pontos num raio de 10 km, do mais perto ao mais longe. Longe de Rio Tinto, aparece "Nenhum ponto de coleta num raio de 10 km..." |
| 2 | Pontos próximos (demonstração) | Clicar em **Usar localização de exemplo (Rio Tinto)** | — | **3 pontos**: Cooperativa Verde, Ecoponto Central, Praça da Matriz, com distância. Recicla Capital **não** aparece |
| 3 | Permissão negada | Bloquear a localização no navegador e clicar em **Usar minha localização** | — | "Permissão de localização negada. Pesquise por bairro, cidade ou CEP." e o cursor vai para o campo |
| 4 | Busca manual | Digitar e clicar em **Pesquisar** | `Mamanguape` | 1 ponto: Praça da Matriz |
| 5 | Busca por CEP | idem | `58000-000` | 1 ponto: Recicla Capital |
| 6 | Sem resultado | idem | `Campina Grande` | "Nenhum ponto de coleta encontrado para "Campina Grande"." |
| 7 | Termo inválido | idem | `a` | "Informe um bairro, cidade ou CEP com pelo menos 2 caracteres." |
| 8 | Dados do ponto | Ver o cartão da Cooperativa Verde | `Rio Tinto` | Endereço, horário, condições, "Até 20 kg por entrega", selo de verificado com data, origem e atualização, "Aberto agora" ou "Fechado agora" conforme o horário |
| 9 | Dados desatualizados | Ver o cartão do Ecoponto Central | `Rio Tinto` | Selo "Dados desatualizados"; horário, condições e limite "Indisponível"; "Funcionamento indisponível" |
| 10 | Dados ausentes | Ver o cartão da Praça da Matriz | `Mamanguape` | Horário, condições, limite e origem "Indisponível"; "Não verificado" |
| 11 | Rota | Clicar em **Como chegar** | — | Abre o Google Maps em nova aba com o destino do ponto |
| 12 | Servidor fora do ar | Parar a aplicação e pesquisar | `Centro` | "Não foi possível conectar ao servidor. Tente novamente." (sem dados de exemplo) |

## Resultado da demonstração (preencher)

| # | Resultado observado | Situação (Aprovado / Reprovado / Pendente) | Evidência |
| :-: | :--- | :--- | :--- |
| 1 | | | |
| 2 | | | |
| 3 | | | |
| 4 | | | |
| 5 | | | |
| 6 | | | |
| 7 | | | |
| 8 | | | |
| 9 | | | |
| 10 | | | |
| 11 | | | |
| 12 | | | |
