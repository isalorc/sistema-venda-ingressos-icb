// Cenário 2 (docs/viradaDeLote.md): 200 pessoas compram ao mesmo tempo; o 1º lote tem só 50 ingressos.
// Quem chega depois do esgotamento recarrega o evento, como no site, e compra do 2º lote.
import http from 'k6/http';
import { Counter } from 'k6/metrics';
import { API, comprar, erros, esperarLargada, prepararCompradores, prepararEvento, resumoEmJson } from './comum.js';

const COMPRADORES = 200;
const PRIMEIRO_LOTE = 50;

const vendasLote1 = new Counter('vendas_lote_1');
const vendasLote2 = new Counter('vendas_lote_2');

export const options = {
  setupTimeout: '5m',
  scenarios: {
    virada: { executor: 'per-vu-iterations', vus: COMPRADORES, iterations: 1, maxDuration: '2m' },
  },
  thresholds: {
    vendas_lote_1: [`count==${PRIMEIRO_LOTE}`],
    vendas_lote_2: [`count==${COMPRADORES - PRIMEIRO_LOTE}`],
    erros_inesperados: ['count==0'],
  },
};

export function setup() {
  const { evento, lotes } = prepararEvento('Estresse 2 - virada de lote',
    [['1o Lote', 20, PRIMEIRO_LOTE], ['2o Lote', 30, COMPRADORES]]);
  const tokens = prepararCompradores(COMPRADORES);
  return { evento, lotes, tokens, largada: Date.now() + 3000 };
}

function loteAVenda(evento) {
  const r = http.get(`${API}/api/eventos/${evento}`, { tags: { name: 'GET /api/eventos/{id}' } });
  const lote = r.status === 200 && r.json('lotes').find((l) => l.status === 'A_VENDA');
  return lote ? lote.id : null;
}

export default function (dados) {
  const token = dados.tokens[__VU - 1];
  esperarLargada(dados.largada);
  for (let tentativa = 0; tentativa < 5; tentativa++) {
    const lote = loteAVenda(dados.evento);
    if (lote === null) break;
    const status = comprar(token, lote);
    if (status === 201) {
      (lote === dados.lotes[0] ? vendasLote1 : vendasLote2).add(1);
      return;
    }
    if (status !== 409) return;
  }
  erros.add(1); // havia ingresso para todos: ninguém deveria sair sem
}

export const handleSummary = resumoEmJson('resultados/2-virada-de-lote.json');
