-- Seed dos servicos da oficina.
--
-- Idempotente: nome e unico sem diferenciar maiusculas; servicos ja existentes nao
-- sao alterados. O valor padrao do servico e a mao de obra; o kit sugerido de
-- pecas e insumos de cada servico esta em 01_item_estoque.sql.

insert into servico (nome, valor_padrao) values
    ('Troca de óleo do motor e filtro', 90.00),
    ('Substituição de pastilhas e fluido de freio dianteiro', 180.00),
    ('Substituição da correia dentada e bomba d''água', 380.00),
    ('Revisão do sistema de ignição e admissão', 150.00)
on conflict ((lower(nome))) do nothing;
