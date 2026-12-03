package br.com.icb.ingressos.ports.out;

/**
 * O gateway de pagamento não respondeu ou recusou a requisição. A mensagem é
 * técnica (vai para o log); o cliente da API recebe um texto genérico.
 */
public class GatewayPagamentoIndisponivelException extends RuntimeException {

    public GatewayPagamentoIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
