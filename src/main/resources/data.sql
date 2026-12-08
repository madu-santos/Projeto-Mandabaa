-- Carga inicial de demonstração

-- Usuários de demonstração com senha criptografada via BCrypt (123456) e perfis (US08 / Segurança)
INSERT INTO usuario (id, nome, email, senha, cpf, saldo_pontos, perfil)
VALUES (1, 'Alex Silva', 'alex@mandabaa.com', '$2a$10$BEHESQGLtYpJqA7Uvk8cn.NcLa.T1IQfY5HSmFugWmY4SDfdtYE0K', '12345678900', 1250, 'USUARIO')
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, senha = EXCLUDED.senha, perfil = EXCLUDED.perfil;

INSERT INTO usuario (id, nome, email, senha, cpf, saldo_pontos, perfil)
VALUES (2, 'Maria Souza', 'maria@mandabaa.com', '$2a$10$BEHESQGLtYpJqA7Uvk8cn.NcLa.T1IQfY5HSmFugWmY4SDfdtYE0K', '98765432100', 0, 'USUARIO')
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, senha = EXCLUDED.senha, perfil = EXCLUDED.perfil;

-- Conta antiga de demonstração. Empresas entram pelo Portal B2B (tabela empresa): esta fica como cidadão para não
-- herdar o acesso da empresa que tiver o mesmo número.
INSERT INTO usuario (id, nome, email, senha, cpf, saldo_pontos, perfil)
VALUES (3, 'Supermercado Verde Ltda', 'empresa@verde.com', '$2a$10$BEHESQGLtYpJqA7Uvk8cn.NcLa.T1IQfY5HSmFugWmY4SDfdtYE0K', NULL, 0, 'USUARIO')
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, senha = EXCLUDED.senha, perfil = EXCLUDED.perfil;

-- Coletas validadas pelo ponto de coleta (US01 — soma exata: 24,5 kg = 1.225 pts base + 25 bônus = 1.250 pts do Alex)
INSERT INTO coleta (id, usuario_id, ponto_coleta, data_entrega, peso_kg, pontos_recebidos, bonus_recebido, validada)
VALUES (1, 1, 'Cooperativa Verde', '2026-11-14', 2.5, 125, 25, true)
ON CONFLICT (id) DO NOTHING;

INSERT INTO coleta (id, usuario_id, ponto_coleta, data_entrega, peso_kg, pontos_recebidos, bonus_recebido, validada)
VALUES (2, 1, 'Ecoponto Central', '2026-11-09', 1.8, 90, 0, true)
ON CONFLICT (id) DO NOTHING;

INSERT INTO coleta (id, usuario_id, ponto_coleta, data_entrega, peso_kg, pontos_recebidos, bonus_recebido, validada)
VALUES (3, 1, 'Recicla Capital', '2026-11-02', 8.2, 410, 0, true)
ON CONFLICT (id) DO NOTHING;

INSERT INTO coleta (id, usuario_id, ponto_coleta, data_entrega, peso_kg, pontos_recebidos, bonus_recebido, validada)
VALUES (4, 1, 'Cooperativa Verde', '2026-10-24', 12.0, 600, 0, true)
ON CONFLICT (id) DO NOTHING;

-- Catálogo de ofertas (US03) — alinhado à regra oficial: 100 pontos = R$ 2,00 (250 pts = R$ 5,00)
INSERT INTO oferta (id, parceiro, titulo, descricao, condicoes, tipo, valor_cashback, custo_pontos, estoque, validade, ativa)
VALUES (10, 'Mandabaa Cashback', 'Cashback de R$ 5,00', 'Solicite R$ 5,00 via PIX (equivalente a 250 pontos na regra oficial: 100 pontos = R$ 2,00).', 'Recebimento via PIX após confirmação (até 2 dias úteis).', 'CASHBACK', 5.00, 250, 10, '2026-12-31', true)
ON CONFLICT (id) DO UPDATE SET descricao = EXCLUDED.descricao, condicoes = EXCLUDED.condicoes, valor_cashback = EXCLUDED.valor_cashback, custo_pontos = EXCLUDED.custo_pontos;

INSERT INTO oferta (id, parceiro, titulo, descricao, condicoes, tipo, valor_cashback, custo_pontos, estoque, validade, ativa)
VALUES (20, 'Supermercado Verde', 'Desconto de 10% em compras', '10% de desconto em produtos sustentáveis nas lojas parceiras.', 'Válido em produtos selecionados nas lojas parceiras.', 'CUPOM', NULL, 500, 15, '2026-12-31', true)
ON CONFLICT (id) DO NOTHING;

INSERT INTO oferta (id, parceiro, titulo, descricao, condicoes, tipo, valor_cashback, custo_pontos, estoque, validade, ativa)
VALUES (30, 'EcoLuz Solar', 'Desconto na Conta de Energia', 'Desconto especial na tarifa de energia sustentável.', 'Oferta temporariamente esgotada.', 'CUPOM', NULL, 1500, 0, '2026-12-31', true)
ON CONFLICT (id) DO NOTHING;

-- As ofertas de exemplo valem sempre pelos próximos seis meses, para a demonstração não ficar vazia
UPDATE oferta SET validade = CURRENT_DATE + 180 WHERE id IN (10, 20, 30);

-- Dono de cada oferta no Portal B2B (1 = Supermercado Verde, 3 = EcoLuz Solar)
UPDATE oferta SET empresa_portal_id = 1 WHERE id IN (10, 20);
UPDATE oferta SET empresa_portal_id = 3 WHERE id = 30;

-- Empresas parceiras de demonstração (US04 / Portal B2B / ESG) - senha padrão: 123456 (BCrypt)
INSERT INTO empresa (id, nome_fantasia, razao_social, cnpj, email, senha, ramo_atuacao, descricao, criado_em)
VALUES (1, 'Supermercado Verde', 'Rede Supermercado Verde Ltda', '12345678000199', 'verde@empresa.com', '$2a$10$BEHESQGLtYpJqA7Uvk8cn.NcLa.T1IQfY5HSmFugWmY4SDfdtYE0K', 'Supermercado e Alimentos', 'Rede de supermercados comprometida com a redução de resíduos plásticos.', '2026-01-10')
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, senha = EXCLUDED.senha;

INSERT INTO empresa (id, nome_fantasia, razao_social, cnpj, email, senha, ramo_atuacao, descricao, criado_em)
VALUES (2, 'EcoPlast Reciclagem', 'EcoPlast Indústria e Reciclagem S/A', '98765432000188', 'ecoplast@empresa.com', '$2a$10$BEHESQGLtYpJqA7Uvk8cn.NcLa.T1IQfY5HSmFugWmY4SDfdtYE0K', 'Indústria / Recicladora', 'Especializada em transformação e reaproveitamento de plástico PET pós-consumo.', '2026-02-15')
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, senha = EXCLUDED.senha;

INSERT INTO empresa (id, nome_fantasia, razao_social, cnpj, email, senha, ramo_atuacao, descricao, criado_em)
VALUES (3, 'EcoLuz Solar', 'EcoLuz Energia Renovável do Brasil', '44555666000177', 'ecoluz@empresa.com', '$2a$10$BEHESQGLtYpJqA7Uvk8cn.NcLa.T1IQfY5HSmFugWmY4SDfdtYE0K', 'Energia Limpa', 'Pioneira em soluções de energia solar e compensação ambiental.', '2026-03-01')
ON CONFLICT (id) DO UPDATE SET email = EXCLUDED.email, senha = EXCLUDED.senha;

-- Lotes antigos, gravados só com o nome, passam a pertencer à empresa mais antiga com aquele nome
UPDATE ordem_coleta_lote SET empresa_id = (SELECT MIN(e.id) FROM empresa e WHERE LOWER(e.nome_fantasia) = LOWER(ordem_coleta_lote.empresa_nome))
WHERE empresa_id IS NULL;

-- Sincronização de sequências para novos cadastros via JPA
SELECT setval(pg_get_serial_sequence('usuario', 'id'), COALESCE((SELECT MAX(id) FROM usuario), 1));
SELECT setval(pg_get_serial_sequence('coleta', 'id'), COALESCE((SELECT MAX(id) FROM coleta), 1));
SELECT setval(pg_get_serial_sequence('oferta', 'id'), COALESCE((SELECT MAX(id) FROM oferta), 1));
SELECT setval(pg_get_serial_sequence('empresa', 'id'), COALESCE((SELECT MAX(id) FROM empresa), 1));


-- Pontos de coleta (US02 e US08). Dados FICTICIOS para demonstracao.
-- As datas sao relativas a hoje para que a demonstracao continue valida.
INSERT INTO ponto_coleta (id, nome, endereco, bairro, cidade, cep, latitude, longitude, dias_funcionamento, horario_abertura, horario_fechamento, condicoes_recebimento, limite_entrega_kg, verificado, data_verificacao, origem_dados, data_atualizacao, itens_verificados, responsavel_verificacao, canal_contato)
VALUES
(1, 'Cooperativa Verde', 'Rua das Garrafas, 100', 'Centro', 'Rio Tinto', '58297-000', -6.8045, -35.0790, 'MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY,SATURDAY', '08:00', '17:00', 'Garrafas PET limpas, sem tampa e amassadas', 20, true, CURRENT_DATE - 15, 'Cadastro feito pela cooperativa', CURRENT_DATE - 10, 'Horário comercial, pesagem na balança certificada e aceitação exclusiva de garrafas PET transparentes e coloridas', 'Supervisão Técnica Mandabaa (Auditoria Presencial)', 'suporte@mandabaa.com'),
(2, 'Ecoponto Central', 'Praça do Mercado, 25', 'Vila Regina', 'Rio Tinto', '58297-000', -6.8105, -35.0720, 'MONDAY,WEDNESDAY,FRIDAY', '09:00', '15:00', 'Garrafas PET vazias', 10, false, NULL, 'Levantamento da equipe', CURRENT_DATE - 120, NULL, 'Comunidade Local', 'ouvidoria@mandabaa.com'),
(3, 'Ponto Praça da Matriz', 'Rua do Imperador, 40', 'Centro', 'Mamanguape', '58280-000', -6.8386, -35.1261, NULL, NULL, NULL, NULL, NULL, false, NULL, NULL, CURRENT_DATE - 5, NULL, 'Não auditado', 'contato@mandabaa.com'),
(4, 'Recicla Capital', 'Avenida das Águas, 500', 'Mangabeira', 'João Pessoa', '58000-000', -7.1195, -34.8450, 'MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY', '07:00', '19:00', 'Aceita PET e tampas separadas', NULL, true, CURRENT_DATE - 30, 'Cadastro feito pela empresa', CURRENT_DATE - 3, 'Pesagem automatizada de lotes, triagem por cor e cumprimento de limite diário', 'Núcleo de Vistoria Ambiental UFPB', 'recicla.capital@mandabaa.com')
ON CONFLICT (id) DO UPDATE SET data_atualizacao = EXCLUDED.data_atualizacao, data_verificacao = EXCLUDED.data_verificacao, itens_verificados = EXCLUDED.itens_verificados, responsavel_verificacao = EXCLUDED.responsavel_verificacao, canal_contato = EXCLUDED.canal_contato;

SELECT setval(pg_get_serial_sequence('ponto_coleta', 'id'), COALESCE((SELECT MAX(id) FROM ponto_coleta), 1));
