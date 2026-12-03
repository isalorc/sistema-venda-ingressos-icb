// Cenário 1 (RNF-07, RNF-23): 100 pessoas tentam comprar o único ingresso no mesmo instante.
import { comprar, esperarLargada, prepararCompradores, prepararEvento, resumoEmJson } from './comum.js';

const COMPRADORES = 100;

export const options = {
  setupTimeout: '5m',
  scenarios: {
    disputa: { executor: 'per-vu-iterations', vus: COMPRADORES, iterations: 1, maxDuration: '2m' },
  },
  thresholds: {
    compras_confirmadas: ['count==1'],
    compras_recusadas: [`count==${COMPRADORES - 1}`],
    erros_inesperados: ['count==0'],
  },
};

export function setup() {
  const { lotes } = prepararEvento('Estresse 1 - ultimo ingresso', [['Lote unico', 50, 1]]);
  const tokens = prepararCompradores(COMPRADORES);
  return { lote: lotes[0], tokens, largada: Date.now() + 3000 };
}

export default function (dados) {
  esperarLargada(dados.largada);
  comprar(dados.tokens[__VU - 1], dados.lote);
}

export const handleSummary = resumoEmJson('resultados/1-ultimo-ingresso.json');
