-- Seed dos clientes de demonstracao.
--
-- Idempotente: CPF/CNPJ e unico; clientes ja existentes nao sao alterados, preservando
-- o e-mail gravado pela abertura de OS. CPF/CNPJ so com digitos e e-mail em minusculas,
-- como os objetos de valor CpfCnpj e Email normalizam. Os e-mails chegam no Mailpit.
--
-- Perfis:
-- - Carlos Andrade: caminho principal, mesmo CPF dos exemplos do Swagger.
-- - Mariana Souza: cliente com dois veiculos.
-- - Transportes Rapido Ltda: pessoa juridica (CNPJ).
-- - Joao Lima: sem e-mail; nenhuma notificacao sai ate a abertura gravar um.
-- O CPF 111.444.777-35 e valido e fica fora do seed, para testar cliente inexistente.

insert into cliente (nome, cpf_cnpj, email) values
    ('Carlos Andrade', '52998224725', 'carlos.andrade@email.com'),
    ('Mariana Souza', '39053344705', 'mariana.souza@email.com'),
    ('Transportes Rápido Ltda', '11222333000181', 'frota@rapido.com.br'),
    ('João Lima', '12345678909', null)
on conflict (cpf_cnpj) do nothing;
