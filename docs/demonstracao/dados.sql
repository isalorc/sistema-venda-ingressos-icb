-- DADOS FICTÍCIOS para a demonstração do painel. Nenhuma pessoa ou venda aqui é real.
-- Banco de desenvolvimento apenas; nunca rodar em produção. Para remover: desfazer.sql
-- Os horários estão em UTC (3 h à frente de São Paulo), como o Hibernate grava.
do $demo$
declare
    p record;
    v_evento bigint;
    v_lote bigint;
    v_pedido bigint;
begin
    if exists (select 1 from evento where nome in ('Cantata de Natal 2026', 'Congresso de Jovens 2027', 'Conferência de Mulheres 2027', 'Retiro de Carnaval 2027'))
       or exists (select 1 from usuario where email like '%@demo.example.com') then
        raise exception 'Dados de demonstração já existem. Rode desfazer.sql antes.';
    end if;

    create temp table d_cliente (n int, nome text, email text, telefone text, criado timestamp, id bigint) on commit drop;
    insert into d_cliente (n, nome, email, telefone, criado) values
(1,'Carla Gomes','carla.gomes.1@demo.example.com','13990000001','2026-10-05 19:19:19'),
(2,'Vanessa Nascimento','vanessa.nascimento.2@demo.example.com','13990000002','2026-10-10 15:15:23'),
(3,'Gustavo Souza','gustavo.souza.3@demo.example.com','13990000003','2026-10-11 20:30:33'),
(4,'Camila Teixeira','camila.teixeira.4@demo.example.com','13990000004','2026-10-16 23:17:35'),
(5,'Gabriela Teixeira','gabriela.teixeira.5@demo.example.com','13990000005','2026-10-18 01:30:13'),
(6,'Diego Pereira','diego.pereira.6@demo.example.com','13990000006','2026-10-18 13:25:41'),
(7,'Caio Martins','caio.martins.7@demo.example.com','13990000007','2026-10-19 02:27:06'),
(8,'Ricardo Oliveira','ricardo.oliveira.8@demo.example.com','13990000008','2026-10-19 23:09:50'),
(9,'Caio Silva','caio.silva.9@demo.example.com','13990000009','2026-10-22 01:18:52'),
(10,'Marcelo Santana','marcelo.santana.10@demo.example.com','13990000010','2026-10-23 20:53:57'),
(11,'Rafael Moreira','rafael.moreira.11@demo.example.com','13990000011','2026-10-23 21:07:20'),
(12,'Paulo Santana','paulo.santana.12@demo.example.com','13990000012','2026-10-24 12:03:06'),
(13,'Daniel Mendes','daniel.mendes.13@demo.example.com','13990000013','2026-10-25 14:35:15'),
(14,'Helena Almeida','helena.almeida.14@demo.example.com','13990000014','2026-10-25 19:36:29'),
(15,'Eduardo Barbosa','eduardo.barbosa.15@demo.example.com','13990000015','2026-10-27 00:02:27'),
(16,'Carla Ferreira','carla.ferreira.16@demo.example.com','13990000016','2026-10-28 00:17:55'),
(17,'Samuel Batista','samuel.batista.17@demo.example.com','13990000017','2026-10-29 00:20:00'),
(18,'Renata Almeida','renata.almeida.18@demo.example.com','13990000018','2026-10-29 14:46:58'),
(19,'Samuel Teixeira','samuel.teixeira.19@demo.example.com','13990000019','2026-10-30 12:33:42'),
(20,'João Moreira','joao.moreira.20@demo.example.com','13990000020','2026-10-30 15:25:31'),
(21,'João Gomes','joao.gomes.21@demo.example.com','13990000021','2026-10-30 22:09:27'),
(22,'Fernanda Lopes','fernanda.lopes.22@demo.example.com','13990000022','2026-10-30 23:44:22'),
(23,'Isabela Lima','isabela.lima.23@demo.example.com','13990000023','2026-10-30 23:44:47'),
(24,'Marcela Santos','marcela.santos.24@demo.example.com','13990000024','2026-11-01 15:25:32'),
(25,'Natália Rocha','natalia.rocha.25@demo.example.com','13990000025','2026-11-01 22:12:08'),
(26,'Vanessa Pinto','vanessa.pinto.26@demo.example.com','13990000026','2026-11-01 22:34:56'),
(27,'Beatriz Rocha','beatriz.rocha.27@demo.example.com','13990000027','2026-11-01 22:56:40'),
(28,'Luciana Barbosa','luciana.barbosa.28@demo.example.com','13990000028','2026-11-03 01:42:42'),
(29,'Caio Nunes','caio.nunes.29@demo.example.com','13990000029','2026-11-04 13:09:14'),
(30,'Juliana Ferreira','juliana.ferreira.30@demo.example.com','13990000030','2026-11-05 00:42:13'),
(31,'Sabrina Cardoso','sabrina.cardoso.31@demo.example.com','13990000031','2026-11-05 15:29:30'),
(32,'Gustavo Ribeiro','gustavo.ribeiro.32@demo.example.com','13990000032','2026-11-05 17:12:16'),
(33,'Lucas Oliveira','lucas.oliveira.33@demo.example.com','13990000033','2026-11-06 15:25:27'),
(34,'Larissa Almeida','larissa.almeida.34@demo.example.com','13990000034','2026-11-07 00:13:20'),
(35,'Vinícius Ribeiro','vinicius.ribeiro.35@demo.example.com','13990000035','2026-11-07 15:47:29'),
(36,'Mariana Lima','mariana.lima.36@demo.example.com','13990000036','2026-11-07 17:32:26'),
(37,'Sabrina Martins','sabrina.martins.37@demo.example.com','13990000037','2026-11-07 22:49:54'),
(38,'Bruna Lopes','bruna.lopes.38@demo.example.com','13990000038','2026-11-08 01:04:40'),
(39,'Daniel Nunes','daniel.nunes.39@demo.example.com','13990000039','2026-11-08 02:25:13'),
(40,'Tatiane Souza','tatiane.souza.40@demo.example.com','13990000040','2026-11-11 23:01:35'),
(41,'Carla Martins','carla.martins.41@demo.example.com','13990000041','2026-11-12 22:29:50'),
(42,'Vanessa Santos','vanessa.santos.42@demo.example.com','13990000042','2026-11-13 14:43:57'),
(43,'Paulo Souza','paulo.souza.43@demo.example.com','13990000043','2026-11-14 01:37:49'),
(44,'Diego Teixeira','diego.teixeira.44@demo.example.com','13990000044','2026-11-14 12:10:40'),
(45,'Tatiane Lopes','tatiane.lopes.45@demo.example.com','13990000045','2026-11-14 15:52:07'),
(46,'André Fernandes','andre.fernandes.46@demo.example.com','13990000046','2026-11-14 16:41:47'),
(47,'Vinícius Martins','vinicius.martins.47@demo.example.com','13990000047','2026-11-14 19:20:12'),
(48,'Carlos Vieira','carlos.vieira.48@demo.example.com','13990000048','2026-11-14 21:35:51'),
(49,'Simone Nascimento','simone.nascimento.49@demo.example.com','13990000049','2026-11-14 21:46:43'),
(50,'André Santos','andre.santos.50@demo.example.com','13990000050','2026-11-14 23:04:34'),
(51,'Alessandra Oliveira','alessandra.oliveira.51@demo.example.com','13990000051','2026-11-14 23:22:53'),
(52,'Gabriela Santana','gabriela.santana.52@demo.example.com','13990000052','2026-11-15 01:42:11'),
(53,'Cristiane Silva','cristiane.silva.53@demo.example.com','13990000053','2026-11-15 15:36:26'),
(54,'Amanda Ribeiro','amanda.ribeiro.54@demo.example.com','13990000054','2026-11-15 16:49:04'),
(55,'André Teixeira','andre.teixeira.55@demo.example.com','13990000055','2026-11-16 00:20:19'),
(56,'Henrique Batista','henrique.batista.56@demo.example.com','13990000056','2026-11-17 00:31:02'),
(57,'Lucas Pereira','lucas.pereira.57@demo.example.com','13990000057','2026-11-17 19:57:35'),
(58,'Raquel Moreira','raquel.moreira.58@demo.example.com','13990000058','2026-11-17 22:38:35'),
(59,'Daniela Moreira','daniela.moreira.59@demo.example.com','13990000059','2026-11-17 23:18:30'),
(60,'Gabriela Souza','gabriela.souza.60@demo.example.com','13990000060','2026-11-18 01:18:20'),
(61,'Carla Pinto','carla.pinto.61@demo.example.com','13990000061','2026-11-18 21:20:51'),
(62,'Leandro Mendes','leandro.mendes.62@demo.example.com','13990000062','2026-11-19 23:35:02'),
(63,'Lucas Vieira','lucas.vieira.63@demo.example.com','13990000063','2026-11-20 01:18:51'),
(64,'Bruno Fernandes','bruno.fernandes.64@demo.example.com','13990000064','2026-11-20 01:28:52'),
(65,'Caio Lopes','caio.lopes.65@demo.example.com','13990000065','2026-11-20 21:10:43'),
(66,'Henrique Ferreira','henrique.ferreira.66@demo.example.com','13990000066','2026-11-20 21:39:56'),
(67,'Caio Santos','caio.santos.67@demo.example.com','13990000067','2026-11-21 14:14:36'),
(68,'Gustavo Nascimento','gustavo.nascimento.68@demo.example.com','13990000068','2026-11-21 15:13:27'),
(69,'Leandro Moreira','leandro.moreira.69@demo.example.com','13990000069','2026-11-21 15:18:41'),
(70,'Rodrigo Teixeira','rodrigo.teixeira.70@demo.example.com','13990000070','2026-11-21 15:37:34'),
(71,'Patrícia Martins','patricia.martins.71@demo.example.com','13990000071','2026-11-21 18:46:22'),
(72,'Fabiana Ferreira','fabiana.ferreira.72@demo.example.com','13990000072','2026-11-21 21:33:22'),
(73,'Thiago Fernandes','thiago.fernandes.73@demo.example.com','13990000073','2026-11-21 22:55:55'),
(74,'Adriana Araújo','adriana.araujo.74@demo.example.com','13990000074','2026-11-22 17:22:42'),
(75,'Daniela Pinto','daniela.pinto.75@demo.example.com','13990000075','2026-11-22 21:54:07');

    create temp table d_evento (n int, nome text, descricao text, inicio timestamp, fim timestamp, id bigint) on commit drop;
    insert into d_evento (n, nome, descricao, inicio, fim) values
(1,'Cantata de Natal 2026','Coral, orquestra e teatro celebrando o nascimento de Jesus.','2026-12-20 22:00:00','2026-12-21 00:30:00'),
(2,'Congresso de Jovens 2027','Dois dias de louvor, palavra e comunhão para jovens e adolescentes.','2027-01-23 17:00:00','2027-01-25 00:00:00'),
(3,'Conferência de Mulheres 2027','Um dia de ministrações, louvor e oração para mulheres de todas as idades.','2027-03-06 12:00:00','2027-03-06 21:00:00'),
(4,'Retiro de Carnaval 2027','Quatro dias de descanso, estudo e atividades ao ar livre. Hospedagem e refeições inclusas.','2027-02-06 11:00:00','2027-02-09 20:00:00');

    create temp table d_lote (evento int, n int, nome text, preco numeric, total int, abre timestamp, id bigint) on commit drop;
    insert into d_lote (evento, n, nome, preco, total, abre) values
(1,1,'1º Lote',20,50,null),
(1,2,'2º Lote',30,60,null),
(2,1,'1º Lote',45,60,null),
(2,2,'2º Lote',60,90,null),
(3,1,'1º Lote',60,120,null),
(4,1,'1º Lote',180,50,null),
(4,2,'2º Lote',220,30,'2027-01-05 11:00:00');

    create temp table d_pedido (n int, cliente int, evento int, lote int, quantidade int, status text, metodo text,
                                criado timestamp, pago timestamp, participantes text[]) on commit drop;
    insert into d_pedido values
(1,1,2,1,3,'PAGO','PIX','2026-10-05 19:23:19','2026-10-05 19:28:19',array['Carla Gomes','Vinícius Gomes','Jéssica Gomes']),
(2,2,2,1,3,'PAGO','PIX','2026-10-10 15:19:23','2026-10-10 15:23:20',array['Vanessa Nascimento','Cristiane Nascimento','Alessandra Nascimento']),
(3,3,2,1,4,'PAGO','PIX','2026-10-11 20:34:33','2026-10-11 20:38:31',array['Gustavo Souza','Isabela Souza','Vinícius Souza','Rafael Souza']),
(4,4,2,1,1,'PAGO','PIX','2026-10-16 23:21:35','2026-10-16 23:25:49',array['Camila Teixeira']),
(5,5,2,1,2,'PAGO','PIX','2026-10-18 01:34:13','2026-10-18 01:35:30',array['Gabriela Teixeira','Letícia Teixeira']),
(6,6,1,1,4,'PAGO','CARTAO','2026-10-18 13:29:41','2026-10-18 13:36:01',array['Diego Pereira','Thiago Pereira','Priscila Pereira','Beatriz Pereira']),
(7,7,2,1,2,'PAGO','PIX','2026-10-19 02:31:06','2026-10-19 02:36:28',array['Caio Martins','João Martins']),
(8,8,1,1,5,'PAGO','PIX','2026-10-19 23:13:50','2026-10-19 23:19:00',array['Ricardo Oliveira','Rafael Oliveira','Larissa Oliveira','Simone Oliveira','Eduardo Oliveira']),
(9,9,2,1,1,'PAGO','CARTAO','2026-10-22 01:22:52','2026-10-22 01:28:47',array['Caio Silva']),
(10,10,1,1,3,'PAGO','PIX','2026-10-23 20:57:57','2026-10-23 21:01:40',array['Marcelo Santana','Letícia Santana','Tatiane Santana']),
(11,11,2,1,5,'PAGO','CARTAO','2026-10-23 21:11:20','2026-10-23 21:13:39',array['Rafael Moreira','Mariana Moreira','Elaine Moreira','Beatriz Moreira','Caio Moreira']),
(12,12,1,1,2,'EXPIRADO','PIX','2026-10-24 12:07:06',null,array['Paulo Santana','Rafael Santana']),
(13,13,2,1,1,'PAGO','CARTAO','2026-10-25 14:39:15','2026-10-25 14:44:35',array['Daniel Mendes']),
(14,14,2,1,1,'PAGO','PIX','2026-10-25 19:40:29','2026-10-25 19:44:35',array['Helena Almeida']),
(15,15,1,1,4,'PAGO','CARTAO','2026-10-27 00:06:27','2026-10-27 00:07:31',array['Eduardo Barbosa','Gustavo Barbosa','Camila Barbosa','Diego Barbosa']),
(16,16,2,1,5,'PAGO','PIX','2026-10-28 00:21:55','2026-10-28 00:27:14',array['Carla Ferreira','Simone Ferreira','Isabela Ferreira','Gabriela Ferreira','Renata Ferreira']),
(17,17,1,1,2,'PAGO','PIX','2026-10-29 00:24:00','2026-10-29 00:27:08',array['Samuel Batista','Cristiane Batista']),
(18,18,1,1,1,'PAGO','CARTAO','2026-10-29 14:50:58','2026-10-29 14:57:54',array['Renata Almeida']),
(19,19,2,1,1,'PAGO','PIX','2026-10-30 12:37:42','2026-10-30 12:43:18',array['Samuel Teixeira']),
(20,20,1,1,2,'PAGO','CARTAO','2026-10-30 15:29:31','2026-10-30 15:33:07',array['João Moreira','Leandro Moreira']),
(21,21,1,1,2,'PAGO','CARTAO','2026-10-30 22:13:27','2026-10-30 22:17:37',array['João Gomes','Mariana Gomes']),
(22,22,1,1,3,'PAGO','CARTAO','2026-10-30 23:48:22','2026-10-30 23:50:48',array['Fernanda Lopes','Caio Lopes','Felipe Lopes']),
(23,23,2,1,1,'PAGO','PIX','2026-10-30 23:48:47','2026-10-30 23:54:19',array['Isabela Lima']),
(24,24,3,1,3,'PAGO','CARTAO','2026-11-01 15:29:32','2026-11-01 15:31:29',array['Marcela Santos','Marcelo Santos','Daniela Santos']),
(25,25,3,1,2,'PAGO','CARTAO','2026-11-01 22:16:08','2026-11-01 22:22:34',array['Natália Rocha','Samuel Rocha']),
(26,26,1,1,2,'PAGO','PIX','2026-11-01 22:38:56','2026-11-01 22:45:27',array['Vanessa Pinto','Daniel Pinto']),
(27,27,2,1,1,'PAGO','CARTAO','2026-11-01 23:00:40','2026-11-01 23:03:53',array['Beatriz Rocha']),
(28,28,2,1,2,'EXPIRADO','PIX','2026-11-03 01:46:42',null,array['Luciana Barbosa','Rodrigo Barbosa']),
(29,29,1,1,2,'PAGO','PIX','2026-11-04 13:13:14','2026-11-04 13:16:20',array['Caio Nunes','Thiago Nunes']),
(30,30,1,1,2,'PAGO','CARTAO','2026-11-05 00:46:13','2026-11-05 00:48:08',array['Juliana Ferreira','Caio Ferreira']),
(31,31,1,1,1,'PAGO','PIX','2026-11-05 15:33:30','2026-11-05 15:35:55',array['Sabrina Cardoso']),
(32,32,1,1,1,'PAGO','CARTAO','2026-11-05 17:16:16','2026-11-05 17:18:41',array['Gustavo Ribeiro']),
(33,33,1,1,3,'EXPIRADO','PIX','2026-11-06 15:29:27',null,array['Lucas Oliveira','João Oliveira','Daniela Oliveira']),
(34,34,3,1,1,'PAGO','CARTAO','2026-11-07 00:17:20','2026-11-07 00:22:49',array['Larissa Almeida']),
(35,35,2,1,1,'CANCELADO','CARTAO','2026-11-07 15:51:29',null,array['Vinícius Ribeiro']),
(36,36,3,1,2,'EXPIRADO','PIX','2026-11-07 17:36:26',null,array['Mariana Lima','Larissa Lima']),
(37,37,1,1,2,'PAGO','CARTAO','2026-11-07 22:53:54','2026-11-07 22:55:31',array['Sabrina Martins','Mariana Martins']),
(38,38,2,1,2,'PAGO','CARTAO','2026-11-08 01:08:40','2026-11-08 01:12:58',array['Bruna Lopes','Simone Lopes']),
(39,39,3,1,2,'EXPIRADO','CARTAO','2026-11-08 02:29:13',null,array['Daniel Nunes','Daniela Nunes']),
(40,40,3,1,3,'PAGO','PIX','2026-11-11 23:05:35','2026-11-11 23:10:26',array['Tatiane Souza','Daniela Souza','Marcelo Souza']),
(41,41,1,1,3,'PAGO','PIX','2026-11-12 22:33:50','2026-11-12 22:39:40',array['Carla Martins','Adriana Martins','Amanda Martins']),
(42,42,2,1,2,'PAGO','CARTAO','2026-11-13 14:47:57','2026-11-13 14:50:58',array['Vanessa Santos','Marcelo Santos']),
(43,43,2,1,5,'PAGO','PIX','2026-11-14 01:41:49','2026-11-14 01:43:25',array['Paulo Souza','Luciana Souza','Rafael Souza','Alessandra Souza','Débora Souza']),
(44,44,3,1,2,'PAGO','CARTAO','2026-11-14 12:14:40','2026-11-14 12:17:12',array['Diego Teixeira','Raquel Teixeira']),
(45,45,2,1,1,'PAGO','CARTAO','2026-11-14 15:56:07','2026-11-14 15:58:24',array['Tatiane Lopes']),
(46,46,2,1,2,'PAGO','PIX','2026-11-14 16:45:47','2026-11-14 16:50:50',array['André Fernandes','Helena Fernandes']),
(47,47,2,1,1,'PAGO','PIX','2026-11-14 19:24:12','2026-11-14 19:26:23',array['Vinícius Martins']),
(48,48,1,1,2,'PAGO','CARTAO','2026-11-14 21:39:51','2026-11-14 21:44:17',array['Carlos Vieira','Bruno Vieira']),
(49,49,2,1,2,'PAGO','PIX','2026-11-14 21:50:43','2026-11-14 21:54:38',array['Simone Nascimento','Mateus Nascimento']),
(50,50,1,1,3,'PAGO','CARTAO','2026-11-14 23:08:34','2026-11-14 23:14:46',array['André Santos','Marcelo Santos','Fernanda Santos']),
(51,51,3,1,1,'PAGO','CARTAO','2026-11-14 23:26:53','2026-11-14 23:32:29',array['Alessandra Oliveira']),
(52,52,3,1,1,'PAGO','CARTAO','2026-11-15 01:46:11','2026-11-15 01:47:47',array['Gabriela Santana']),
(53,53,2,1,2,'PAGO','CARTAO','2026-11-15 15:40:26','2026-11-15 15:42:15',array['Cristiane Silva','Gabriela Silva']),
(54,54,1,1,5,'PAGO','CARTAO','2026-11-15 16:53:04','2026-11-15 16:59:46',array['Amanda Ribeiro','Rafael Ribeiro','Camila Ribeiro','Mariana Ribeiro','Marcelo Ribeiro']),
(55,55,1,1,1,'PAGO','PIX','2026-11-16 00:24:19','2026-11-16 00:26:37',array['André Teixeira']),
(56,56,2,1,3,'PAGO','PIX','2026-11-17 00:35:02','2026-11-17 00:39:31',array['Henrique Batista','Fernanda Batista','Gustavo Batista']),
(57,57,3,1,3,'PAGO','CARTAO','2026-11-17 20:01:35','2026-11-17 20:07:56',array['Lucas Pereira','Alessandra Pereira','Caio Pereira']),
(58,58,1,2,4,'PAGO','PIX','2026-11-17 22:42:35','2026-11-17 22:46:31',array['Raquel Moreira','Gustavo Moreira','Rodrigo Moreira','Jéssica Moreira']),
(59,59,2,1,2,'PAGO','PIX','2026-11-17 23:22:30','2026-11-17 23:27:46',array['Daniela Moreira','Priscila Moreira']),
(60,60,1,2,2,'EXPIRADO','CARTAO','2026-11-18 01:22:20',null,array['Gabriela Souza','Simone Souza']),
(61,61,1,2,1,'PAGO','CARTAO','2026-11-18 21:24:51','2026-11-18 21:29:50',array['Carla Pinto']),
(62,62,1,2,3,'EXPIRADO','CARTAO','2026-11-19 23:39:02',null,array['Leandro Mendes','Cristiane Mendes','Camila Mendes']),
(63,63,2,1,3,'PAGO','CARTAO','2026-11-20 01:22:51','2026-11-20 01:27:34',array['Lucas Vieira','Caio Vieira','Gabriela Vieira']),
(64,64,2,1,1,'PAGO','PIX','2026-11-20 01:32:52','2026-11-20 01:39:06',array['Bruno Fernandes']),
(65,65,1,2,2,'PAGO','PIX','2026-11-20 21:14:43','2026-11-20 21:21:30',array['Caio Lopes','Diego Lopes']),
(66,66,1,2,3,'PAGO','PIX','2026-11-20 21:43:56','2026-11-20 21:46:56',array['Henrique Ferreira','João Ferreira','Caio Ferreira']),
(67,67,3,1,1,'PAGO','CARTAO','2026-11-21 14:18:36','2026-11-21 14:20:06',array['Caio Santos']),
(68,68,1,2,4,'PAGO','CARTAO','2026-11-21 15:17:27','2026-11-21 15:22:46',array['Gustavo Nascimento','Sabrina Nascimento','Marcela Nascimento','Bruno Nascimento']),
(69,69,3,1,4,'PAGO','CARTAO','2026-11-21 15:22:41','2026-11-21 15:26:02',array['Leandro Moreira','Thiago Moreira','André Moreira','Camila Moreira']),
(70,70,1,2,2,'PAGO','PIX','2026-11-21 15:41:34','2026-11-21 15:42:45',array['Rodrigo Teixeira','Aline Teixeira']),
(71,71,2,1,1,'CANCELADO','PIX','2026-11-21 18:50:22',null,array['Patrícia Martins']),
(72,72,2,1,1,'EXPIRADO','CARTAO','2026-11-21 21:37:22',null,array['Fabiana Ferreira']),
(73,73,1,2,4,'PAGO','CARTAO','2026-11-21 22:59:55','2026-11-21 23:05:39',array['Thiago Fernandes','Carlos Fernandes','Camila Fernandes','Natália Fernandes']),
(74,74,1,2,2,'PAGO','CARTAO','2026-11-22 17:26:42','2026-11-22 17:32:08',array['Adriana Araújo','Simone Araújo']),
(75,75,1,2,1,'PAGO','PIX','2026-11-22 21:58:07','2026-11-22 22:01:40',array['Daniela Pinto']),
(76,18,1,2,4,'PAGO','PIX','2026-11-22 22:02:12','2026-11-22 22:07:35',array['Renata Almeida','Alessandra Almeida','Camila Almeida','Patrícia Almeida']),
(77,33,1,2,1,'CANCELADO','PIX','2026-11-23 01:18:44',null,array['Lucas Oliveira']),
(78,6,2,1,2,'EXPIRADO','CARTAO','2026-11-23 15:20:27',null,array['Diego Pereira','Paulo Pereira']),
(79,67,1,2,1,'PAGO','PIX','2026-11-23 15:40:06','2026-11-23 15:43:47',array['Caio Santos']),
(80,20,2,1,1,'EXPIRADO','PIX','2026-11-24 13:31:49',null,array['João Moreira']),
(81,61,2,1,1,'PAGO','PIX','2026-11-24 15:18:18','2026-11-24 15:25:15',array['Carla Pinto']),
(82,60,1,2,4,'PAGO','PIX','2026-11-24 19:00:20','2026-11-24 19:03:50',array['Gabriela Souza','Lucas Souza','Isabela Souza','Priscila Souza']),
(83,54,3,1,2,'PAGO','PIX','2026-11-24 22:00:06','2026-11-24 22:06:00',array['Amanda Ribeiro','Aline Ribeiro']),
(84,24,3,1,1,'CANCELADO','PIX','2026-11-24 22:06:01',null,array['Marcela Santos']),
(85,15,2,1,2,'PAGO','PIX','2026-11-25 00:56:34','2026-11-25 01:00:39',array['Eduardo Barbosa','Daniel Barbosa']),
(86,62,3,1,1,'PAGO','PIX','2026-11-25 01:58:43','2026-11-25 02:03:48',array['Leandro Mendes']),
(87,28,1,2,1,'PAGO','PIX','2026-11-25 20:00:03','2026-11-25 20:01:10',array['Luciana Barbosa']),
(88,68,3,1,2,'PAGO','CARTAO','2026-11-25 23:21:06','2026-11-25 23:24:26',array['Gustavo Nascimento','Sabrina Nascimento']),
(89,31,1,2,2,'PAGO','PIX','2026-11-26 15:39:45','2026-11-26 15:44:16',array['Sabrina Cardoso','Bruno Cardoso']),
(90,75,2,2,2,'PAGO','PIX','2026-11-26 23:32:06','2026-11-26 23:37:22',array['Daniela Pinto','Alessandra Pinto']),
(91,22,3,1,1,'PAGO','CARTAO','2026-11-27 21:56:30','2026-11-27 21:58:22',array['Fernanda Lopes']),
(92,73,2,2,2,'PAGO','CARTAO','2026-11-27 23:19:36','2026-11-27 23:25:26',array['Thiago Fernandes','Mariana Fernandes']),
(93,10,1,2,2,'PAGO','PIX','2026-11-28 15:01:22','2026-11-28 15:05:39',array['Marcelo Santana','Caio Santana']),
(94,15,1,2,3,'PAGO','CARTAO','2026-11-28 18:43:36','2026-11-28 18:47:58',array['Eduardo Barbosa','Samuel Barbosa','Camila Barbosa']),
(95,52,2,2,4,'PAGO','PIX','2026-11-28 23:23:50','2026-11-28 23:26:06',array['Gabriela Santana','Adriana Santana','Isabela Santana','Fabiana Santana']),
(96,68,2,2,3,'PAGO','PIX','2026-11-28 23:24:16','2026-11-28 23:26:31',array['Gustavo Nascimento','Jéssica Nascimento','Mariana Nascimento']),
(97,5,1,2,2,'PAGO','CARTAO','2026-11-28 23:59:49','2026-11-29 00:06:02',array['Gabriela Teixeira','Fernanda Teixeira']),
(98,72,2,2,2,'EXPIRADO','CARTAO','2026-11-29 14:33:15',null,array['Fabiana Ferreira','Carla Ferreira']),
(99,71,4,1,2,'PAGO','PIX','2026-11-29 16:56:20','2026-11-29 17:03:05',array['Patrícia Martins','João Martins']),
(100,60,4,1,1,'PAGO','CARTAO','2026-11-29 18:22:20','2026-11-29 18:27:33',array['Gabriela Souza']),
(101,5,1,2,2,'EXPIRADO','CARTAO','2026-11-29 23:55:32',null,array['Gabriela Teixeira','Fabiana Teixeira']),
(102,62,1,2,1,'PAGO','PIX','2026-11-30 01:08:10','2026-11-30 01:09:46',array['Leandro Mendes']),
(103,22,3,1,3,'PAGO','PIX','2026-11-30 01:42:48','2026-11-30 01:43:41',array['Fernanda Lopes','Henrique Lopes','Beatriz Lopes']),
(104,37,1,2,1,'PAGO','CARTAO','2026-11-30 12:55:48','2026-11-30 12:57:00',array['Sabrina Martins']),
(105,61,1,2,1,'CANCELADO','CARTAO','2026-11-30 19:52:22',null,array['Carla Pinto']),
(106,10,1,2,1,'PAGO','CARTAO','2026-12-01 12:30:20','2026-12-01 12:35:49',array['Marcelo Santana']),
(107,22,1,2,2,'PAGO','CARTAO','2026-12-01 19:04:03','2026-12-01 19:09:51',array['Fernanda Lopes','Carlos Lopes']),
(108,70,2,2,1,'PAGO','PIX','2026-12-01 22:26:50','2026-12-01 22:28:07',array['Rodrigo Teixeira']),
(109,70,2,2,1,'PAGO','PIX','2026-12-02 21:14:43','2026-12-02 21:20:07',array['Rodrigo Teixeira']),
(110,51,2,2,1,'PAGO','PIX','2026-12-02 23:54:38','2026-12-02 23:57:32',array['Alessandra Oliveira']),
(111,5,1,2,1,'PAGO','PIX','2026-12-03 10:56:45','2026-12-03 11:00:52',array['Gabriela Teixeira']),
(112,72,4,1,3,'PAGO','CARTAO','2026-12-03 11:04:16','2026-12-03 11:06:37',array['Fabiana Ferreira','Bruna Ferreira','Sabrina Ferreira']);

    -- senha_hash fica nulo: ninguém consegue entrar com essas contas.
    insert into usuario (nome, email, telefone, data_criacao)
        select nome, email, telefone, criado from d_cliente order by n;
    update d_cliente c set id = u.id from usuario u where u.email = c.email;

    for p in select * from d_evento order by n loop
        insert into evento (nome, descricao, data_hora, data_fim)
            values (p.nome, p.descricao, p.inicio, p.fim) returning id into v_evento;
        update d_evento set id = v_evento where n = p.n;
    end loop;

    for p in select l.*, e.id as evento_id from d_lote l join d_evento e on e.n = l.evento order by l.evento, l.n loop
        insert into lote (evento_id, nome, preco, quantidade_total, quantidade_disponivel, inicio_vendas)
            values (p.evento_id, p.nome, p.preco, p.total, p.total, p.abre) returning id into v_lote;
        update d_lote set id = v_lote where evento = p.evento and n = p.n;
        insert into ingresso (evento_id, lote_id, status)
            select p.evento_id, v_lote, 'DISPONIVEL' from generate_series(1, p.total);
    end loop;

    for p in select d.*, c.id as usuario_id, l.id as lote_id, l.preco
               from d_pedido d join d_cliente c on c.n = d.cliente
               join d_lote l on l.evento = d.evento and l.n = d.lote order by d.n loop
        insert into pedido (usuario_id, lote_id, quantidade_ingressos, data_pedido, valor_total, status)
            values (p.usuario_id, p.lote_id, p.quantidade, p.criado, p.preco * p.quantidade, p.status)
            returning id into v_pedido;
        insert into pagamento (pedido_id, valor, metodo, data_pagamento, status, referencia_gateway)
            values (v_pedido, p.preco * p.quantidade, p.metodo, p.pago,
                    case p.status when 'PAGO' then 'APROVADO' when 'CANCELADO' then 'RECUSADO' else 'CANCELADO' end,
                    'demo-' || gen_random_uuid());
        if p.status = 'PAGO' then
            update ingresso i
               set status = 'VENDIDO', pedido_id = v_pedido, codigo_qr = gen_random_uuid()::text,
                   nome_participante = p.participantes[livre.ordem]
              from (select id, row_number() over (order by id) as ordem from ingresso
                     where lote_id = p.lote_id and status = 'DISPONIVEL' order by id limit p.quantidade) livre
             where i.id = livre.id;
            update lote set quantidade_disponivel = quantidade_disponivel - p.quantidade where id = p.lote_id;
        end if;
    end loop;
end
$demo$;
