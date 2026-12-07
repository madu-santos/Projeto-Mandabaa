# Mandabaa — Erros e pendências, organizados pelo que foi planejado

**Levantamento:** 07/12/2026, sobre a `main` (commit `f881fa3`), com a aplicação rodando e 157/157 testes passando.
**Fontes do planejamento:** histórias no Notion, decisões da Sprint 4, Documento de Visão e divisão da Sprint 6.

**Gravidade:** 🔴 corrigir antes de apresentar • 🟡 diverge do planejado • ⚪ pode ficar para depois
**Tipo:** *Erro* = funciona errado • *Falta* = não foi feito

## 1. Por história

### US01 — Registro e Histórico de Coletas
| # | Planejado | O que acontece | Tipo | Grav. | Responsável sugerido |
| :-: | :--- | :--- | :---: | :---: | :--- |
| 1 | Registrar a entrega **após validação** | O próprio usuário registra, sem validação | Falta | 🟡 | Grupo decide |
| 2 | Pontos conforme a entrega | Aceita qualquer valor: 9.999 kg com 999.999 de bônus | Erro | 🔴 | Maiza |

### US03 — Resgate de Benefícios e Cashback
| # | Planejado | O que acontece | Tipo | Grav. | Responsável sugerido |
| :-: | :--- | :--- | :---: | :---: | :--- |
| 3 | Distinguir cupom utilizado de cashback pendente/pago | O validador de **cupons** aceita código de **cashback**: vira "Utilizado" e some da lista de PIX a pagar | Erro | 🔴 | Maiza / Maria Júlia |
| 4 | Mostrar empresa, **descrição**, custo e condições | O cartão da oferta não mostra a descrição | Falta | 🟡 | Maria Eduarda |

### US05 — Consulta de Saldo e Carteira
| # | Planejado | O que acontece | Tipo | Grav. | Responsável sugerido |
| :-: | :--- | :--- | :---: | :---: | :--- |
| 5 | Sem saldo: avisar e **dar acesso à busca de pontos** | O aviso não tem botão para a busca (só existe o do topo) | Falta | ⚪ | Maria Eduarda |

### US02 — Busca de Pontos de Coleta
Nenhum erro encontrado nos testes feitos. Não testados: permissão real de localização e abertura do Google Maps.

### US04 — Cadastro e Gestão de Ofertas
| # | Planejado | O que acontece | Tipo | Grav. | Responsável sugerido |
| :-: | :--- | :--- | :---: | :---: | :--- |
| 6 | Cadastrar nome, **descrição**, tipo e custo | O formulário não tem descrição | Falta | 🔴 | Maria Júlia |
| 7 | Definir **validade** | Não há campo; o sistema coloca uma data sozinho | Falta | 🔴 | Maria Júlia |
| 8 | Cashback com valor **ou percentual** | Sem percentual; aceita salvar sem valor (calcula pelos pontos) | Falta | 🟡 | Maria Júlia |
| 9 | Mostrar quantos foram **resgatados e utilizados** | O painel não mostra | Falta | 🔴 | Maria Júlia |
| 10 | Ofertas **promocionais** com período | Não há na tela | Falta | 🟡 | Maria Júlia |
| 11 | Empresa gerencia **as próprias** ofertas | Empresa nova com o mesmo nome vê as ofertas da outra | Erro | 🔴 | Maria Júlia |
| 12 | Empresa gerencia **as próprias** ofertas | Pela rota `/api/empresas/{id}/ofertas`, uma empresa cria oferta em nome de outra (confirmado em 02/12) | Erro | 🔴 | Maria Júlia / Jefferson |

Observação: há duas implementações de empresa (`/api/empresa` e `/api/empresas`); a tela usa só a primeira.

### US08 — Verificação dos Pontos
| # | Planejado | O que acontece | Tipo | Grav. | Responsável sugerido |
| :-: | :--- | :--- | :---: | :---: | :--- |
| 13 | Usuário consegue **sinalizar** informação errada | Só aparece um e-mail escrito, sem botão ou link | Falta | 🟡 | Jefferson |
| 14 | Explicar que a verificação **não é garantia** | Não encontrei esse aviso | Falta | ⚪ | Jefferson |

## 2. Segurança (divisão da Sprint 6: "acesso às operações protegido")
| # | O que acontece | Grav. | Responsável sugerido |
| :-: | :--- | :---: | :--- |
| 15 | Um usuário vê a carteira e os resgates de outro | 🔴 | Jefferson |
| 16 | Um usuário faz resgate em nome de outro (confirmado em 02/12) | 🔴 | Jefferson |
| 17 | Qualquer pessoa cria conta de empresa e vê as chaves PIX pendentes (confirmado em 02/12) | 🔴 | Jefferson |

## 3. Decisões do grupo ainda não atendidas
| Planejado | Situação |
| :--- | :--- |
| A plataforma cadastra as empresas e depois dá o acesso | Cadastro aberto a qualquer pessoa (ligado ao item 17) |
| Usuário cadastra conta digital para cashback | Digita a chave PIX a cada resgate |
| Mapa dos pontos (Documento de Visão) | Lista com link para o Google Maps |
| QR Code no resgate (Documento de Visão) | Só código em texto |
| Gamificação, ranking e campanhas (US06 e US07) | Fora do escopo atual |

## 4. Documentação
- Faltam atas de Review e Retrospective das Sprints 5 e 6 no Notion; não encontrei as da Sprint 2.
- Páginas das Sprints 5 e 6 vazias no Notion.
- O exemplo financeiro do Documento de Visão não fecha (R$ 20.000 − R$ 3.000 ≠ R$ 3.000).
- Aceite do PO pendente em todas as histórias.

## 5. Ordem sugerida antes da apresentação
1. Item 3 (validador de cupom).
2. Itens 15 e 16 (usuário acessando dados de outro).
3. Itens 6, 7 e 9 (formulário e painel da US04).
4. Item 2 (limite de peso e bônus).
5. Atas das Sprints 5 e 6.

---

## 6. Correções feitas em 07/12/2026 (branch `fix/correcoes-apresentacao`)

Com apoio de IA (Claude Code). Testes: 8 reproduzindo os problemas falharam antes das correções
(`registros-ia/evidencias/correcoes-1-red.txt`); depois, 165/165. Telas conferidas no navegador.

| Item | Situação |
| :--- | :--- |
| 2, 3, 15, 16 | ✅ Corrigidos |
| 4, 5, 13, 14 | ✅ Feitos |
| 6 a 11 (US04) | ✅ Feitos; ativar/desativar passou para o portal |
| 12 | ✅ Escrita bloqueada na rota antiga |
| 17 | ✅ Cada empresa vê só os próprios cashbacks. O cadastro de empresa continua aberto |
| Conta `empresa@verde.com` herdava o acesso da EcoLuz | ✅ Corrigido |
| 1 (validação pelo ponto) e seção 3 | ⬜ Não feitos |

**Ainda existe:** lotes de PET e o peso de lotes no certificado ESG são separados pelo **nome** da empresa.

**Mudaram testes de outras pessoas:** o teste da rota antiga em `EmpresasEOfertasIntegracaoTest` e o id usado em
`SegurancaEValidacoesIntegracaoTest`.

**Banco já existente:** ofertas criadas antes no portal ficam sem dono. Para a apresentação, usar banco limpo.
