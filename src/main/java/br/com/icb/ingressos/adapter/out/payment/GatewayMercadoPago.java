package br.com.icb.ingressos.adapter.out.payment;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.client.preference.PreferenceClient;
import com.mercadopago.client.preference.PreferenceItemRequest;
import com.mercadopago.client.preference.PreferencePaymentMethodsRequest;
import com.mercadopago.client.preference.PreferencePaymentTypeRequest;
import com.mercadopago.client.preference.PreferenceRequest;
import com.mercadopago.core.MPRequestOptions;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.net.MPSearchRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import br.com.icb.ingressos.domain.enums.MetodoPagamento;
import br.com.icb.ingressos.ports.out.GatewayPagamentoIndisponivelException;
import br.com.icb.ingressos.ports.out.GatewayPagamentoPort;

/**
 * Gateway de pagamento real: Mercado Pago, Checkout Pro com a API de Preferences
 * (RES-03). O cliente paga na página do Mercado Pago — nenhum dado de cartão passa
 * por este sistema.
 *
 * <p>A referência da cobrança é gerada aqui e enviada como {@code external_reference};
 * é por ela que o pagamento é localizado depois. O nome e o e-mail do cliente não são
 * enviados: o Mercado Pago já identifica quem paga, e assim não se compartilha dado
 * pessoal sem necessidade (LGPD).
 */
public class GatewayMercadoPago implements GatewayPagamentoPort {

    private static final Logger log = LoggerFactory.getLogger(GatewayMercadoPago.class);
    private static final int TIMEOUT_MS = 8_000;

    private final PreferenceClient preferencias;
    private final PaymentClient pagamentos;
    private final String accessToken;
    private final Duration ttlReserva;
    private final Clock clock;

    public GatewayMercadoPago(PreferenceClient preferencias, PaymentClient pagamentos,
                              String accessToken, Duration ttlReserva, Clock clock) {
        this.preferencias = preferencias;
        this.pagamentos = pagamentos;
        this.accessToken = accessToken;
        this.ttlReserva = ttlReserva;
        this.clock = clock;
    }

    @Override
    public CobrancaCriada criarCobranca(DadosCobranca dados) {
        var referencia = "icb-" + UUID.randomUUID();
        var requisicao = PreferenceRequest.builder()
                .items(List.of(PreferenceItemRequest.builder()
                        .id(String.valueOf(dados.pedidoId()))
                        .title("Ingressos ICB Santos - pedido " + dados.pedidoId())
                        .quantity(1)
                        .currencyId("BRL")
                        .unitPrice(dados.valor())
                        .build()))
                .externalReference(referencia)
                .paymentMethods(apenas(dados.metodo()))
                // O link deixa de aceitar pagamento quando a reserva vence (RN-2).
                .expires(true)
                .expirationDateTo(OffsetDateTime.now(clock).plus(ttlReserva))
                .build();
        try {
            var preferencia = preferencias.create(requisicao, opcoes());
            log.info("Cobrança {} criada no Mercado Pago para o pedido {}.", referencia, dados.pedidoId());
            // Tokens "TEST-" (formato antigo) pagam pela URL de sandbox; os demais, pela normal.
            var url = accessToken.startsWith("TEST-")
                    ? preferencia.getSandboxInitPoint()
                    : preferencia.getInitPoint();
            return new CobrancaCriada(referencia, url, null);
        } catch (MPApiException | MPException excecao) {
            throw indisponivel("criar a cobrança do pedido " + dados.pedidoId(), excecao);
        }
    }

    /**
     * Só {@code approved} conta. Uma tentativa recusada não encerra a cobrança: na
     * mesma página o cliente pode tentar outro cartão até a reserva vencer.
     */
    @Override
    public boolean cobrancaPaga(String referenciaGateway) {
        var busca = MPSearchRequest.builder()
                .limit(30)
                .offset(0)
                .filters(Map.of(
                        "external_reference", referenciaGateway,
                        "sort", "date_created",
                        "criteria", "desc"))
                .build();
        try {
            var resultados = pagamentos.search(busca, opcoes()).getResults();
            return resultados != null && resultados.stream()
                    .anyMatch(pagamento -> referenciaGateway.equals(pagamento.getExternalReference())
                            && "approved".equals(pagamento.getStatus()));
        } catch (MPApiException | MPException excecao) {
            throw indisponivel("consultar a cobrança " + referenciaGateway, excecao);
        }
    }

    /** Restringe a página do Mercado Pago ao método que o cliente escolheu no site. */
    private static PreferencePaymentMethodsRequest apenas(MetodoPagamento metodo) {
        var excluidos = switch (metodo) {
            case PIX -> Stream.of("credit_card", "debit_card", "ticket");
            case CARTAO -> Stream.of("bank_transfer", "ticket");
        };
        return PreferencePaymentMethodsRequest.builder()
                .excludedPaymentTypes(excluidos
                        .map(id -> PreferencePaymentTypeRequest.builder().id(id).build())
                        .toList())
                .build();
    }

    private MPRequestOptions opcoes() {
        return MPRequestOptions.builder()
                .accessToken(accessToken)
                .connectionTimeout(TIMEOUT_MS)
                .connectionRequestTimeout(TIMEOUT_MS)
                .socketTimeout(TIMEOUT_MS)
                .build();
    }

    private static GatewayPagamentoIndisponivelException indisponivel(String acao, Exception causa) {
        var detalhe = causa instanceof MPApiException api && api.getApiResponse() != null
                ? "HTTP " + api.getStatusCode() + ": " + api.getApiResponse().getContent()
                : causa.getMessage();
        return new GatewayPagamentoIndisponivelException(
                "Falha ao " + acao + " no Mercado Pago (" + detalhe + ").", causa);
    }
}
