-- Remove os dados de dados.sql, INCLUSIVE compras feitas depois nesses quatro eventos
-- (por exemplo, a compra ao vivo da apresentação). Outros eventos e clientes não mudam.
do $demo$
declare
    v_eventos bigint[] := array(select id from evento where nome in ('Cantata de Natal 2026', 'Congresso de Jovens 2027', 'Conferência de Mulheres 2027', 'Retiro de Carnaval 2027'));
    v_pedidos bigint[] := array(select p.id from pedido p join lote l on l.id = p.lote_id where l.evento_id = any(v_eventos));
begin
    delete from ingresso where evento_id = any(v_eventos);
    delete from pagamento where pedido_id = any(v_pedidos);
    delete from pedido where id = any(v_pedidos);
    delete from lote where evento_id = any(v_eventos);
    delete from evento where id = any(v_eventos);
    delete from usuario u where u.email like '%@demo.example.com'
        and not exists (select 1 from pedido p where p.usuario_id = u.id);
end
$demo$;
