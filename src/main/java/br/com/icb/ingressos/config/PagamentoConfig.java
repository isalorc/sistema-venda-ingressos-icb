package br.com.icb.ingressos.config;

import java.time.Clock;
import java.time.Duration;

import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.client.preference.PreferenceClient;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import br.com.icb.ingressos.adapter.out.payment.GatewayMercadoPago;
import br.com.icb.ingressos.adapter.out.payment.GatewayPagamentoFake;
import br.com.icb.ingressos.ports.out.GatewayPagamentoPort;

/**
 * Escolhe o gateway de pagamento: Mercado Pago quando há Access Token configurado,
 * senão o fake. Apagar o token basta para rodar sem internet.
 */
@Configuration
public class PagamentoConfig {

    private static final Logger log = LoggerFactory.getLogger(PagamentoConfig.class);

    @Bean
    public GatewayPagamentoPort gatewayPagamento(@Value("${app.mercadopago.access-token}") String accessToken,
                                                 @Value("${app.reserva.ttl}") Duration ttlReserva,
                                                 Clock clock) {
        if (accessToken.isBlank()) {
            log.warn("Gateway de pagamento: FAKE (app.mercadopago.access-token vazio). Nenhuma cobrança é real.");
            return new GatewayPagamentoFake();
        }
        log.info("Gateway de pagamento: Mercado Pago.");
        return new GatewayMercadoPago(new PreferenceClient(), new PaymentClient(),
                accessToken.strip(), ttlReserva, clock);
    }
}
