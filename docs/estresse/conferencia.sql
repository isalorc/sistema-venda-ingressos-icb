-- Conferência no banco depois dos testes: o que o k6 contou tem de bater com o que foi gravado.
-- "ocupados" = ingressos reservados ou vendidos; em todos os lotes, ocupados + restantes = total.
select e.nome as evento, l.nome as lote, count(distinct e.id) as rodadas, sum(l.quantidade_total) as total,
       sum(l.quantidade_disponivel) as restantes,
       sum((select count(*) from ingresso i where i.lote_id = l.id and i.status <> 'DISPONIVEL')) as ocupados,
       sum((select count(*) from pedido p where p.lote_id = l.id)) as pedidos
  from evento e join lote l on l.evento_id = e.id
 group by e.nome, l.nome order by e.nome, l.nome;

select (select count(*) from lote where quantidade_disponivel < 0) as lotes_com_estoque_negativo,
       (select count(*) from lote l where l.quantidade_total - l.quantidade_disponivel <>
               (select count(*) from ingresso i where i.lote_id = l.id and i.status <> 'DISPONIVEL')) as lotes_com_estoque_errado,
       (select count(*) from lote l where l.quantidade_total <
               (select coalesce(sum(p.quantidade_ingressos), 0) from pedido p
                 where p.lote_id = l.id and p.status in ('PENDENTE', 'PAGO'))) as lotes_vendidos_a_mais,
       (select count(*) from pedido p where p.status in ('PENDENTE', 'PAGO') and p.quantidade_ingressos <>
               (select count(*) from ingresso i where i.pedido_id = p.id)) as pedidos_sem_ingresso;
