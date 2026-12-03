// Funções compartilhadas pelos cenários. Rodar SÓ contra um backend local com o gateway fake.
import http from 'k6/http';
import { sleep } from 'k6';
import { Counter, Trend } from 'k6/metrics';

export const API = __ENV.API || 'http://127.0.0.1:8082';
if (!/^http:\/\/(127\.0\.0\.1|localhost):/.test(API)) {
  throw new Error('Este teste só pode rodar contra um backend local.');
}

export const vendas = new Counter('compras_confirmadas');
export const recusas = new Counter('compras_recusadas');
export const erros = new Counter('erros_inesperados');
export const tempoCompra = new Trend('tempo_da_compra', true);

// 409 é resposta de negócio (esgotado, lote virou), não falha.
http.setResponseCallback(http.expectedStatuses({ min: 200, max: 299 }, 409));

const json = (token) => ({
  headers: Object.assign({ 'Content-Type': 'application/json' }, token ? { Authorization: `Bearer ${token}` } : {}),
});

function criar(caminho, corpo, token) {
  const r = http.post(`${API}${caminho}`, JSON.stringify(corpo), json(token));
  if (r.status !== 201 && r.status !== 200) throw new Error(`${caminho} -> ${r.status}: ${r.body}`);
  return r.json();
}

/** Cria um evento com os lotes informados ([nome, preço, quantidade]) e devolve os ids. */
export function prepararEvento(nome, lotes) {
  const admin = criar('/api/admin/login', { email: 'admin@icb.local', senha: 'admin123' }).token;
  const evento = criar('/api/admin/eventos', { nome, dataHora: '2099-12-31T20:00:00' }, admin).id;
  const ids = lotes.map(([n, preco, quantidadeTotal]) =>
    criar(`/api/admin/eventos/${evento}/lotes`, { nome: n, preco, quantidadeTotal }, admin).id);
  return { evento, lotes: ids };
}

/** Uma conta por comprador: o token de cada um é diferente, como na vida real. */
export function prepararCompradores(quantidade) {
  const rodada = Date.now();
  const tokens = [];
  for (let i = 0; i < quantidade; i++) {
    tokens.push(criar('/api/clientes/cadastro', {
      nome: `Comprador ${i + 1}`,
      email: `comprador${i + 1}.${rodada}@example.com`,
      telefone: '13999990000',
      senha: 'estresse123',
    }).token);
  }
  return tokens;
}

/** Segura todos os compradores até o mesmo instante, para a disputa ser de verdade. */
export function esperarLargada(largada) {
  const falta = largada - Date.now();
  if (falta > 0) sleep(falta / 1000);
}

/** Tenta comprar um ingresso. Devolve o status HTTP. */
export function comprar(token, loteId) {
  const r = http.post(`${API}/api/compras`,
    JSON.stringify({ loteId, participantes: ['Participante'], metodoPagamento: 'PIX' }),
    Object.assign(json(token), { tags: { name: 'POST /api/compras' }, timeout: '60s' }));
  tempoCompra.add(r.timings.duration);
  if (r.status === 201) vendas.add(1, { lote: String(loteId) });
  else if (r.status === 409) recusas.add(1);
  else {
    erros.add(1);
    console.error(`compra -> ${r.status}: ${r.body}`);
  }
  return r.status;
}

export function resumoEmJson(arquivo) {
  return (dados) => {
    delete dados.setup_data; // contém os tokens dos compradores de teste
    return { [arquivo]: JSON.stringify(dados, null, 2) };
  };
}
