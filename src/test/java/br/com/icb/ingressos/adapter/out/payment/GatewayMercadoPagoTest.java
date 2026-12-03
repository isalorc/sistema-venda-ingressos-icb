package br.com.icb.ingressos.adapter.out.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.client.preference.PreferenceClient;
import com.mercadopago.client.preference.PreferenceRequest;
import com.mercadopago.core.MPRequestOptions;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.net.MPResultsResourcesPage;
import com.mercadopago.net.MPSearchRequest;
import com.mercadopago.resources.payment.Payment;
import com.mercadopago.resources.preference.Preference;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.icb.ingressos.domain.enums.MetodoPagamento;
import br.com.icb.ingressos.ports.out.GatewayPagamentoIndisponivelException;
import br.com.icb.ingressos.ports.out.GatewayPagamentoPort.DadosCobranca;

@ExtendWith(MockitoExtension.class)
class GatewayMercadoPagoTest {

    private static final String REFERENCIA = "icb-123";

    @Mock private PreferenceClient preferencias;
    @Mock private PaymentClient pagamentos;

    private GatewayMercadoPago gateway(String token) {
        var clock = Clock.fixed(Instant.parse("2026-12-02T12:00:00Z"), ZoneOffset.UTC);
        return new GatewayMercadoPago(preferencias, pagamentos, token, Duration.ofMinutes(15), clock);
    }

    private static DadosCobranca dados(MetodoPagamento metodo) {
        return new DadosCobranca(10L, new BigDecimal("100.00"), metodo, "Maria", "maria@email.com");
    }

    private void stubPreferencia() throws Exception {
        var preferencia = mock(Preference.class);
        lenient().when(preferencia.getInitPoint()).thenReturn("https://mp/checkout");
        lenient().when(preferencia.getSandboxInitPoint()).thenReturn("https://sandbox.mp/checkout");
        when(preferencias.create(any(PreferenceRequest.class), any(MPRequestOptions.class))).thenReturn(preferencia);
    }

    private static Payment pagamento(String referencia, String status) {
        var pagamento = mock(Payment.class);
        lenient().when(pagamento.getExternalReference()).thenReturn(referencia);
        lenient().when(pagamento.getStatus()).thenReturn(status);
        return pagamento;
    }

    private void stubBusca(Payment... encontrados) throws Exception {
        var pagina = new MPResultsResourcesPage<Payment>();
        pagina.setResults(List.of(encontrados));
        when(pagamentos.search(any(MPSearchRequest.class), any(MPRequestOptions.class))).thenReturn(pagina);
    }

    @Test
    void criaPreferenciaComValorReferenciaEPrazoDaReserva() throws Exception {
        stubPreferencia();

        var cobranca = gateway("APP_USR-x").criarCobranca(dados(MetodoPagamento.CARTAO));

        var enviada = ArgumentCaptor.forClass(PreferenceRequest.class);
        var opcoes = ArgumentCaptor.forClass(MPRequestOptions.class);
        verify(preferencias).create(enviada.capture(), opcoes.capture());
        assertThat(enviada.getValue().getItems()).hasSize(1);
        assertThat(enviada.getValue().getItems().get(0).getUnitPrice()).isEqualByComparingTo("100.00");
        assertThat(enviada.getValue().getExternalReference()).isEqualTo(cobranca.referenciaGateway());
        assertThat(enviada.getValue().getExpirationDateTo())
                .isEqualTo(OffsetDateTime.parse("2026-12-02T12:15:00Z"));
        assertThat(enviada.getValue().getPayer()).isNull();
        assertThat(enviada.getValue().getPaymentMethods().getExcludedPaymentTypes())
                .extracting("id").containsExactly("bank_transfer", "ticket");
        assertThat(opcoes.getValue().getAccessToken()).isEqualTo("APP_USR-x");
        assertThat(cobranca.urlPagamento()).isEqualTo("https://mp/checkout");
        assertThat(cobranca.qrCodePix()).isNull();
    }

    @Test
    void tokenDeTesteAntigoUsaAUrlDeSandbox() throws Exception {
        stubPreferencia();

        var cobranca = gateway("TEST-x").criarCobranca(dados(MetodoPagamento.PIX));

        assertThat(cobranca.urlPagamento()).isEqualTo("https://sandbox.mp/checkout");
    }

    @Test
    void cobrancaEstaPagaQuandoUmaTentativaFoiAprovada() throws Exception {
        stubBusca(pagamento(REFERENCIA, "approved"), pagamento(REFERENCIA, "rejected"));

        assertThat(gateway("APP_USR-x").cobrancaPaga(REFERENCIA)).isTrue();
    }

    @Test
    void recusadaPendenteOuDeOutraReferenciaNaoContaComoPaga() throws Exception {
        stubBusca(pagamento(REFERENCIA, "rejected"), pagamento(REFERENCIA, "pending"),
                pagamento("icb-outra", "approved"));

        assertThat(gateway("APP_USR-x").cobrancaPaga(REFERENCIA)).isFalse();
    }

    @Test
    void falhaDoMercadoPagoViraGatewayIndisponivel() throws Exception {
        when(preferencias.create(any(PreferenceRequest.class), any(MPRequestOptions.class)))
                .thenThrow(new MPException("sem rede"));

        assertThatExceptionOfType(GatewayPagamentoIndisponivelException.class)
                .isThrownBy(() -> gateway("APP_USR-x").criarCobranca(dados(MetodoPagamento.PIX)));
    }
}
