// Cenário 3: visitantes simultâneos subindo até 200. Cada um abre a lista e o evento; 1 em cada 10 compra.
import http from 'k6/http';
import { check, sleep } from 'k6';
import { API, comprar, prepararCompradores, prepararEvento, resumoEmJson } from './comum.js';

const COMPRADORES = 50;

export const options = {
  setupTimeout: '5m',
  scenarios: {
    visitantes: {
      executor: 'ramping-vus',
      startVUs: 0,
      stages: [
        { duration: '20s', target: 50 },
        { duration: '30s', target: 50 },
        { duration: '20s', target: 100 },
        { duration: '30s', target: 100 },
        { duration: '20s', target: 200 },
        { duration: '30s', target: 200 },
        { duration: '10s', target: 0 },
      ],
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    erros_inesperados: ['count==0'],
    'http_req_duration{name:GET /api/eventos}': ['p(95)<1000'],
    'http_req_duration{name:GET /api/eventos/{id}}': ['p(95)<1000'],
    'http_req_duration{name:POST /api/compras}': ['p(95)<1000'],
  },
  summaryTrendStats: ['avg', 'med', 'p(95)', 'p(99)', 'max'],
};

export function setup() {
  const { evento, lotes } = prepararEvento('Estresse 3 - carga', [['Lote unico', 40, 3000]]);
  return { evento, lote: lotes[0], tokens: prepararCompradores(COMPRADORES) };
}

export default function (dados) {
  const lista = http.get(`${API}/api/eventos`, { tags: { name: 'GET /api/eventos' } });
  check(lista, { 'lista abriu': (r) => r.status === 200 });
  sleep(1 + Math.random());

  const evento = http.get(`${API}/api/eventos/${dados.evento}`, { tags: { name: 'GET /api/eventos/{id}' } });
  check(evento, { 'evento abriu': (r) => r.status === 200 });
  sleep(1 + Math.random());

  if (Math.random() < 0.1) comprar(dados.tokens[(__VU - 1) % dados.tokens.length], dados.lote);
}

export const handleSummary = resumoEmJson('resultados/3-carga.json');
