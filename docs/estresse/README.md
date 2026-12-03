# Testes de estresse (k6)

Comprovam o RNF-07 e o RNF-23: compras simultâneas nunca vendem ingresso a mais.
Resultado em [`relatorio.html`](relatorio.html); imagens para slides em `resultados/*.png`.

| Arquivo | Cenário |
|---|---|
| `1-ultimo-ingresso.js` | 100 compradores disputam 1 ingresso |
| `2-virada-de-lote.js` | 200 compradores, 1º lote com 50 ingressos |
| `3-carga.js` | visitantes subindo até 200, 1 em cada 10 compra |
| `conferencia.sql` | confere no banco se o estoque bate com os pedidos |

## Como rodar

**Nunca contra o Neon nem com o token do Mercado Pago.** Os scripts recusam endereços
que não sejam locais, mas não têm como saber qual banco o backend usa.

1. Suba um PostgreSQL local e vazio (aqui, porta 5433).
2. Suba o backend nele, com o perfil `prod` e o gateway fake (PowerShell):

   ```powershell
   $env:JDBC_DATABASE_URL = 'jdbc:postgresql://127.0.0.1:5433/postgres'
   $env:JDBC_DATABASE_URL_UNPOOLED = $env:JDBC_DATABASE_URL
   $env:DATABASE_USERNAME = 'postgres'
   $env:DATABASE_PASSWORD = 'local'
   $env:MERCADOPAGO_ACCESS_TOKEN = ''
   mvn spring-boot:run "-Dspring-boot.run.profiles=prod" "-Dspring-boot.run.arguments=--server.port=8082"
   ```

3. Nesta pasta: `k6 run 1-ultimo-ingresso.js` (e os outros). O k6 termina com erro se a
   quantidade vendida não for exatamente a esperada.
4. Rode `conferencia.sql`, salve a saída em `resultados/conferencia.txt` e gere o
   relatório com `python gera_relatorio.py`.
