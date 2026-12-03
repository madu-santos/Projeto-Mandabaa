# Sprint 6 — Pessoa 2 — US04: Cadastro e Gestão de Ofertas por Empresas Parceiras

## 🤖 Ferramenta de IA Utilizada
* **Ferramenta:** ChatGPT (OpenAI).
* **Finalidade:** Apoio à análise do código da US04, identificação de incompatibilidades entre serviço, entidade e repositórios, revisão dos testes unitários e elaboração deste registro.

---

## 📋 Resumo dos Prompts e das Atividades

Os pedidos feitos à IA foram, em síntese:
1. Analisar a implementação da **Pessoa 2** para a **US04** e identificar o que ainda precisava ser ajustado após a revisão da equipe.
2. Conferir a compatibilidade entre `ServicoGestaoOfertas`, `ServicoGestaoOfertasTest`, `Oferta`, `RepositorioOferta` e `RepositorioResgate`.
3. Ajustar o serviço e os testes sem ampliar o escopo da tarefa nem alterar indevidamente a implementação de outros integrantes.
4. Preparar o registro de uso de IA e uma evidência textual sobre a execução dos testes.

> **Nota de Contexto:** Na análise do ZIP do projeto, foram encontrados a entidade `Oferta` com relacionamento `empresa`, os campos de validade inicial e promoção, além dos campos de cashback por valor e percentual. Também foram encontrados no repositório os métodos de consulta por empresa e de contagem de resgates. Portanto, este registro considera a **versão real dos arquivos** contida no projeto enviado, e não versões anteriores compartilhadas parcialmente na conversa.

---

## 🧪 TDD — RED, GREEN e REFACTOR

### 🔴 RED — Definição dos cenários e identificação dos problemas
A classe `ServicoGestaoOfertasTest` contém cenários para verificar:
* Cadastro de oferta vinculada a uma empresa parceira;
* Rejeição de cashback sem valor monetário ou percentual;
* Aceitação de cashback por percentual;
* Impedimento de edição de oferta pertencente a outra empresa;
* Registro da utilização de um cupom.

A análise também considerou os pontos críticos do serviço: validação dos dados recebidos, vínculo da oferta com a empresa responsável, consulta da oferta por empresa e verificação de que o resgate pertence à oferta antes de confirmar a utilização.

### 🟢 GREEN — Implementação correspondente aos cenários
O serviço `ServicoGestaoOfertas` implementa os fluxos de cadastro e atualização de ofertas, alteração de ativação, listagem das ofertas da empresa e registro de utilização de cupom.

Na implementação analisada:
* A oferta é associada à empresa por `setEmpresa(empresa)` e mantém o nome do parceiro em `parceiro`;
* A edição e a alteração de ativação consultam a oferta por `findByIdAndEmpresaId`;
* A listagem usa `findByEmpresaIdOrderByIdDesc` e apresenta quantidades de resgates e utilizações;
* A utilização confere se a oferta pertence à empresa e se o resgate pertence à oferta;
* Somente cupons com situação `DISPONIVEL` podem ter a situação alterada para `UTILIZADO`;
* A validação contempla tipo, validade, período promocional e cashback por valor ou percentual.

> ⚠️ **Situação da execução:** Não foi possível confirmar a etapa **GREEN** por execução automatizada neste ambiente. A tentativa de executar o comando abaixo foi interrompida porque o `mvn` não está instalado/disponível no `PATH` deste ambiente:
> ```bash
> mvn -q -Dtest=ServicoGestaoOfertasTest test
> ```
> *Isso não representa uma falha dos testes ou do código; significa apenas que não houve execução. A saída está registrada em `evidencias/sprint6-pessoa2-us04-testes.txt`.*

### 🔵 REFACTOR — Organização e revisão
Na revisão do código foram observados:
* Separação da busca da empresa no método `buscarEmpresa`;
* Separação do preenchimento dos dados da oferta no método `criarOuAtualizar`;
* Uso de métodos específicos dos repositórios para restringir operações à empresa e à oferta correspondentes;
* Mensagens de erro específicas para empresa, oferta, resgate e validações;
* Uso de testes unitários com **JUnit 5** e **Mockito**, isolando os repositórios por meio de mocks.

---

## 🔍 Revisão Manual do Código

A revisão manual realizada com apoio da análise dos arquivos do projeto considerou os seguintes pontos:

| Ponto Avaliado | Detalhes da Conferência |
| :--- | :--- |
| **Vínculo com a empresa** | Conferência do uso de `Oferta.empresa` e da consulta `findByIdAndEmpresaId` para evitar que uma empresa edite ou desative oferta de outra. |
| **Cadastro e atualização** | Conferência do preenchimento de parceiro, título, descrição, condições, tipo, custo em pontos, estoque e datas. |
| **Tipos de benefício** | Conferência da conversão de `DESCONTO` para `CUPOM` e do tratamento de `CASHBACK`. |
| **Validade e promoção** | Conferência da rejeição de validade passada, da exigência de início para oferta promocional e da ordem entre início e validade final. |
| **Cashback** | Conferência da exigência de valor ou percentual e dos limites positivos, com percentual máximo de `100`. |
| **Listagem** | Conferência da consulta das ofertas da empresa e dos totais de resgates e utilizações. |
| **Utilização de cupom** | Conferência de que o resgate pertence à oferta, é do tipo `CUPOM` e está `DISPONIVEL` antes de passar para `UTILIZADO`. |
| **Testes** | Conferência de que os cenários da classe `ServicoGestaoOfertasTest` correspondem aos comportamentos principais descritos acima. |

---

## 📁 Observação sobre as Evidências

O arquivo de evidência incluído (`evidencias/sprint6-pessoa2-us04-testes.txt`) registra a tentativa de execução feita neste ambiente e o motivo pelo qual não foi possível obter um resultado de testes.

* **Atenção:** Ele **não** deve ser apresentado como log de testes aprovados. Quando houver uma execução no ambiente de desenvolvimento com Maven disponível, o resultado real poderá ser acrescentado ao arquivo de evidências.

---

## ✅ Confirmação Posterior de Execução (03/12/2026 — Integração na `main`)

* A execução real de `mvn -B -Dtest=ServicoGestaoOfertasTest test` no ambiente Java 21 + Maven foi concluída e anexada ao final de [`evidencias/sprint6-pessoa2-us04-testes.txt`](evidencias/sprint6-pessoa2-us04-testes.txt): **`Tests run: 5, Failures: 0, Errors: 0, Skipped: 0` (`BUILD SUCCESS`)**, além de integrar a suíte geral consolidada **`157/157`** (`evidencias/sprint6-pessoa5-mvn-test.txt`).