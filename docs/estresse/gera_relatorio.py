"""Gera relatorio.html e os trechos para imagem a partir de resultados/. Uso: python gera_relatorio.py"""
import json
import re
from pathlib import Path

AQUI = Path(__file__).parent
RES = AQUI / 'resultados'


def metricas(nome):
    return json.loads((RES / f'{nome}.json').read_text(encoding='utf-8'))['metrics']


def conta(m, chave):
    return int(m[chave]['values']['count']) if chave in m else 0


def ms(valor):
    return f'{valor:,.0f} ms'.replace(',', '.') if valor >= 10 else f'{valor:.1f} ms'.replace('.', ',')


def inteiro(valor):
    return f'{valor:,}'.replace(',', '.')


c1, c2, c3 = metricas('1-ultimo-ingresso'), metricas('2-virada-de-lote'), metricas('3-carga')
conferencia = (RES / 'conferencia.txt').read_text(encoding='utf-8')
rodadas, _, _, vendidos = map(int, re.search(
    r'ultimo ingresso \| Lote unico \| (\d+) \| (\d+) \| (\d+) \| (\d+)', conferencia).groups())
problemas = re.findall(r'^\s+(\d+) \| (\d+) \| (\d+) \| (\d+) \|\s*$', conferencia, re.M)[-1]
assert rodadas == vendidos and set(problemas) == {'0'}, 'a conferência no banco não bate: não gere o relatório'

ok1, nao1 = conta(c1, 'compras_confirmadas'), conta(c1, 'compras_recusadas')
l1, l2 = conta(c2, 'vendas_lote_1'), conta(c2, 'vendas_lote_2')
assert (ok1, nao1, l1, l2) == (1, 99, 50, 150)

pontos = ''.join(f'<i class="{"sim" if n == 0 else ""}"></i>' for n in range(ok1 + nao1))
sec1 = f'''<section><p class="sobre">Cenário 1 · último ingresso</p>
<h2>100 pessoas, 1 ingresso: só 1 conseguiu comprar</h2>
<div class="duas"><div class="pontos" role="img" aria-label="1 compra aceita e 99 recusadas">{pontos}</div>
<dl class="numeros"><div><dt><i class="cor sim"></i>Compra aceita</dt><dd>{ok1}</dd></div>
<div><dt><i class="cor"></i>Recusadas com aviso de esgotado</dt><dd>{nao1}</dd></div>
<div><dt>Erros do sistema</dt><dd>{conta(c1, "erros_inesperados")}</dd></div></dl></div>
<p class="nota">Cada bolinha é uma pessoa tentando comprar no mesmo instante. Repetido {rodadas} vezes, sempre com o mesmo resultado.
<span class="detalhe">Na primeira rodada, a resposta mais lenta levou {ms(c1["tempo_da_compra"]["values"]["max"])}.</span></p></section>'''


MAIOR_LOTE = 200


def barra(nome, preco, vendidos_lote, total):
    """As barras dividem a mesma escala: o comprimento do trilho é a capacidade do lote."""
    situacao = 'esgotou' if vendidos_lote == total else f'sobraram {total - vendidos_lote}'
    return f'''<div class="lote"><p><strong>{nome}</strong> <span>{preco}</span></p>
<div class="trilho" style="width:{total / MAIOR_LOTE * 100:.1f}%"><b style="width:{vendidos_lote / total * 100:.1f}%"></b></div>
<p><strong class="valor">{vendidos_lote}</strong> vendidos de {total}: {situacao}</p></div>'''


sec2 = f'''<section><p class="sobre">Cenário 2 · virada de lote</p>
<h2>O 1º lote parou em 50 e o 2º assumiu sozinho</h2>
{barra("1º Lote", "R$ 20,00", l1, 50)}{barra("2º Lote", "R$ 30,00", l2, 200)}
<p class="nota">200 pessoas compraram ao mesmo tempo e todas saíram com ingresso, sem erros.
<span class="detalhe">Quem tentou o 1º lote depois de esgotado foi recusado ({conta(c2, "compras_recusadas")} recusas), recarregou o evento e comprou do 2º.</span></p></section>'''

linhas = ''
for rotulo, chave in (('Abrir a lista de eventos', 'GET /api/eventos'), ('Abrir um evento', 'GET /api/eventos/{id}'),
                      ('Comprar um ingresso', 'POST /api/compras')):
    v = c3[f'http_req_duration{{name:{chave}}}']['values']
    linhas += f'<tr><td>{rotulo}</td><td>{ms(v["med"])}</td><td>{ms(v["p(95)"])}</td><td>{ms(v["max"])}</td></tr>'
sec3 = f'''<section><p class="sobre">Cenário 3 · carga</p>
<h2>200 visitantes simultâneos, nenhum erro</h2>
<dl class="numeros linha"><div><dt>Requisições</dt><dd>{inteiro(conta(c3, "http_reqs"))}</dd></div>
<div><dt>Compras</dt><dd>{conta(c3, "compras_confirmadas")}</dd></div>
<div><dt>Falhas</dt><dd>{int(c3["http_req_failed"]["values"]["passes"])}</dd></div></dl>
<table><thead><tr><th>Operação</th><th>Tempo típico</th><th>95% responderam em até</th><th>Mais lenta</th></tr></thead><tbody>{linhas}</tbody></table>
<p class="nota">1.000 ms = 1 segundo. Teste em um único notebook, sem internet no caminho.
<span class="detalhe">O número de visitantes subiu de 0 a 200 em pouco menos de 3 minutos. Os tempos não representam um servidor de produção.</span></p></section>'''

CSS = '''*{box-sizing:border-box;margin:0}body{font:16px/1.55 Inter,"Segoe UI",Arial,sans-serif;color:#111;background:#fff}
main{max-width:1000px;margin:auto;padding:48px 32px}h1{font-size:34px;letter-spacing:-.02em;line-height:1.2}h2{font-size:28px;letter-spacing:-.02em;line-height:1.25;margin-bottom:28px}
h3{font-size:19px;margin:40px 0 10px}main>p,main>ul{margin-top:12px;max-width:75ch}section{padding:40px 0;border-top:1px solid #e4e4e4;break-inside:avoid}main>section:first-of-type{margin-top:36px}
.sobre{font-size:14px;font-weight:600;color:#183b56;margin-bottom:6px}.nota{margin-top:26px;color:#555;max-width:80ch}.duas{display:grid;grid-template-columns:320px 1fr;gap:64px;align-items:center}
.pontos{display:grid;grid-template-columns:repeat(10,1fr);gap:8px}.pontos i{aspect-ratio:1;border-radius:50%;background:#b3bac1}.pontos i.sim,.cor.sim{background:#1a7f37}.cor{display:inline-block;width:12px;height:12px;border-radius:50%;background:#b3bac1;margin-right:8px}
.numeros{display:grid;gap:14px}.numeros dt{color:#555}.numeros dd{font-size:38px;font-weight:650;line-height:1.15}.numeros.linha{grid-template-columns:repeat(3,1fr);margin-bottom:28px}
.lote{margin-bottom:24px}.lote span{color:#555}.lote .valor{font-size:24px}.trilho{height:20px;margin:8px 0 6px;border-radius:4px;background:#d5e1eb;overflow:hidden}.trilho b{display:block;height:100%;background:#2f6f9f}
table{width:100%;border-collapse:collapse;font-variant-numeric:tabular-nums}th,td{padding:11px 8px;border-bottom:1px solid #e4e4e4;text-align:right}th{color:#555;font-weight:600}th:first-child,td:first-child{text-align:left}
body.imagem{width:1200px;height:675px;display:grid;align-items:center;padding:0 80px}body.imagem section{border:0;padding:0}
body.imagem{padding:0 64px}.imagem .detalhe,.imagem .sobre,.imagem tr>:nth-child(2),.imagem tr>:nth-child(4){display:none}.imagem h2{font-size:46px;line-height:1.15;margin-bottom:34px}
.imagem .nota{font-size:24px;line-height:1.4;max-width:none;color:#333;margin-top:30px}.imagem .duas{grid-template-columns:370px 1fr;gap:80px}.imagem .numeros dt{font-size:26px;color:#333}.imagem .numeros dd{font-size:68px;line-height:1.1}
.imagem .numeros .cor{width:20px;height:20px}.imagem .lote{font-size:28px;margin-bottom:26px}.imagem .lote .valor{font-size:46px}.imagem .trilho{height:44px}.imagem table{font-size:26px}.imagem th{color:#333}
@media(max-width:760px){.duas,.numeros.linha{grid-template-columns:1fr;gap:24px}}'''


def pagina(corpo, classe=''):
    return (f'<!doctype html><html lang="pt-BR"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width">'
            f'<title>Testes de estresse: venda de ingressos ICB</title><style>{CSS}</style></head><body class="{classe}">{corpo}</body></html>')


relatorio = f'''<main><h1>Testes de estresse do sistema de venda de ingressos</h1>
<p>O sistema não vendeu nenhum ingresso a mais em três situações de acesso simultâneo. O resultado atende ao RNF-07
(bloqueio na reserva, estoque nunca negativo) e à meta do RNF-23 (100 compras concorrentes).</p>
<p>Em todos os cenários, comprar significa reservar o ingresso e gerar a cobrança, que é o momento da disputa pelo estoque.
O pagamento vem depois e não foi executado.</p>
{sec1}{sec2}{sec3}
<section><h2>Conferência no banco de dados</h2><p>Depois dos testes, os registros foram comparados com os números contados pelo k6:</p>
<table><thead><tr><th>Verificação</th><th>Ocorrências</th></tr></thead><tbody>
<tr><td>Lotes com estoque negativo</td><td>{problemas[0]}</td></tr><tr><td>Lotes com estoque diferente dos ingressos ocupados</td><td>{problemas[1]}</td></tr>
<tr><td>Lotes vendidos acima da capacidade</td><td>{problemas[2]}</td></tr><tr><td>Pedidos sem os ingressos correspondentes</td><td>{problemas[3]}</td></tr></tbody></table>
<h3>Por que funciona</h3><p>Ao comprar, o sistema bloqueia o registro do lote no PostgreSQL (<code>SELECT … FOR UPDATE</code>) até concluir a reserva.
Os outros compradores esperam a vez e, ao entrar, já encontram o estoque atualizado.</p>
<h3>Ambiente</h3><p>k6 2.4.0, PostgreSQL 16.4 e Spring Boot 3.3 em um notebook com Intel Core i5-1135G7 e 16 GB de memória, em 3 de dezembro de 2026.
Configuração de produção da API, com até 5 conexões ao banco. O gateway de pagamento foi simulado: o Mercado Pago não fez parte do teste.</p>
<h3>Limites do teste</h3><p>Com 200 visitantes o sistema ainda respondia rápido, então o limite máximo não foi encontrado.
Os testes cobrem uma única instância da aplicação, como prevê o RNF-24.</p></section></main>'''

(AQUI / 'relatorio.html').write_text(pagina(relatorio), encoding='utf-8')
for nome, sec in (('1-ultimo-ingresso', sec1), ('2-virada-de-lote', sec2), ('3-carga', sec3)):
    (RES / f'{nome}.imagem.html').write_text(pagina(sec, 'imagem'), encoding='utf-8')
print('relatorio.html gerado')
