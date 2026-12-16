-- Seed dos veiculos dos clientes de demonstracao (03_cliente.sql).
--
-- Idempotente: placa e unica; veiculos ja existentes nao sao alterados. Placa sem
-- hifen e em maiusculas, como o objeto de valor Placa normaliza. O dono e buscado
-- pelo CPF/CNPJ, pois o id do cliente depende da ordem de cadastro.

insert into veiculo (placa, marca, modelo, ano, cliente_id)
select v.placa, v.marca, v.modelo, v.ano, c.id
from (values
    ('BRA2E19', 'Volkswagen', 'Gol 1.0', 2019, '52998224725'),
    ('ABC1234', 'Fiat', 'Uno', 2012, '39053344705'),
    ('RIO2A18', 'Honda', 'Civic', 2021, '39053344705'),
    ('QRS4F56', 'Mercedes-Benz', 'Sprinter', 2020, '11222333000181'),
    ('DEF5678', 'Chevrolet', 'Onix', 2016, '12345678909')
) as v (placa, marca, modelo, ano, cpf_cnpj)
join cliente c on c.cpf_cnpj = v.cpf_cnpj
on conflict (placa) do nothing;
