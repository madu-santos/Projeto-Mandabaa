-- Carga inicial de demonstração

-- Usuários de demonstração
INSERT INTO usuario (id, nome, email, senha, cpf, saldo_pontos)
VALUES (1, 'Alex Silva', 'alex@mandabaa.com', '123456', '12345678900', 1250)
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, senha = EXCLUDED.senha;

INSERT INTO usuario (id, nome, email, senha, cpf, saldo_pontos)
VALUES (2, 'Maria Souza', 'maria@mandabaa.com', '123456', '98765432100', 0)
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, senha = EXCLUDED.senha;

-- Coletas validadas (US01)
INSERT INTO coleta (id, usuario_id, ponto_coleta, data_entrega, peso_kg, pontos_recebidos, bonus_recebido, validada)
VALUES (1, 1, 'Cooperativa Verde', '2026-11-14', 2.5, 125, 25, true)
ON CONFLICT (id) DO NOTHING;

INSERT INTO coleta (id, usuario_id, ponto_coleta, data_entrega, peso_kg, pontos_recebidos, bonus_recebido, validada)
VALUES (2, 1, 'Ecoponto Central', '2026-11-09', 1.8, 90, 0, true)
ON CONFLICT (id) DO NOTHING;

-- Catálogo de ofertas (US03)
INSERT INTO oferta (id, parceiro, titulo, descricao, condicoes, tipo, valor_cashback, custo_pontos, estoque, validade, ativa)
VALUES (10, 'Mandabaa Cashback', 'Cashback de R$ 5,00', 'Receba R$ 5,00 diretamente na sua conta bancária via chave PIX.', 'Recebimento via PIX após confirmação (até 2 dias úteis).', 'CASHBACK', 5.00, 800, 10, '2026-12-31', true)
ON CONFLICT (id) DO NOTHING;

INSERT INTO oferta (id, parceiro, titulo, descricao, condicoes, tipo, valor_cashback, custo_pontos, estoque, validade, ativa)
VALUES (20, 'Supermercado Verde', 'Desconto de 10% em compras', '10% de desconto em produtos sustentáveis nas lojas parceiras.', 'Válido em produtos selecionados nas lojas parceiras.', 'CUPOM', NULL, 500, 15, '2026-12-31', true)
ON CONFLICT (id) DO NOTHING;

INSERT INTO oferta (id, parceiro, titulo, descricao, condicoes, tipo, valor_cashback, custo_pontos, estoque, validade, ativa)
VALUES (30, 'EcoLuz Solar', 'Desconto na Conta de Energia', 'Desconto especial na tarifa de energia sustentável.', 'Oferta temporariamente esgotada.', 'CUPOM', NULL, 1500, 0, '2026-12-31', true)
ON CONFLICT (id) DO NOTHING;

-- Sincronização de sequências para novos cadastros via JPA
SELECT setval(pg_get_serial_sequence('usuario', 'id'), COALESCE((SELECT MAX(id) FROM usuario), 1));
SELECT setval(pg_get_serial_sequence('coleta', 'id'), COALESCE((SELECT MAX(id) FROM coleta), 1));
SELECT setval(pg_get_serial_sequence('oferta', 'id'), COALESCE((SELECT MAX(id) FROM oferta), 1));


-- Pontos de coleta (US02). Dados FICTICIOS para demonstracao.
-- As datas sao relativas a hoje para que a demonstracao continue valida.
INSERT INTO ponto_coleta (id, nome, endereco, bairro, cidade, cep, latitude, longitude, dias_funcionamento, horario_abertura, horario_fechamento, condicoes_recebimento, limite_entrega_kg, verificado, data_verificacao, origem_dados, data_atualizacao)
VALUES
(1, 'Cooperativa Verde', 'Rua das Garrafas, 100', 'Centro', 'Rio Tinto', '58297-000', -6.8045, -35.0790, 'MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY,SATURDAY', '08:00', '17:00', 'Garrafas PET limpas, sem tampa e amassadas', 20, true, CURRENT_DATE - 15, 'Cadastro feito pela cooperativa', CURRENT_DATE - 10),
(2, 'Ecoponto Central', 'Praça do Mercado, 25', 'Vila Regina', 'Rio Tinto', '58297-000', -6.8105, -35.0720, 'MONDAY,WEDNESDAY,FRIDAY', '09:00', '15:00', 'Garrafas PET vazias', 10, false, NULL, 'Levantamento da equipe', CURRENT_DATE - 120),
(3, 'Ponto Praça da Matriz', 'Rua do Imperador, 40', 'Centro', 'Mamanguape', '58280-000', -6.8386, -35.1261, NULL, NULL, NULL, NULL, NULL, false, NULL, NULL, CURRENT_DATE - 5),
(4, 'Recicla Capital', 'Avenida das Águas, 500', 'Mangabeira', 'João Pessoa', '58000-000', -7.1195, -34.8450, 'MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY', '07:00', '19:00', 'Aceita PET e tampas separadas', NULL, true, CURRENT_DATE - 30, 'Cadastro feito pela empresa', CURRENT_DATE - 3)
ON CONFLICT (id) DO UPDATE SET data_atualizacao = EXCLUDED.data_atualizacao, data_verificacao = EXCLUDED.data_verificacao;

SELECT setval(pg_get_serial_sequence('ponto_coleta', 'id'), COALESCE((SELECT MAX(id) FROM ponto_coleta), 1));
