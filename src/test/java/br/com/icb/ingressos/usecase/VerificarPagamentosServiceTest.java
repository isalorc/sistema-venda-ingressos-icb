package br.com.icb.ingressos.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.icb.ingressos.domain.Pagamento;
import br.com.icb.ingressos.domain.Pedido;
import br.com.icb.ingressos.domain.enums.MetodoPagamento;
import br.com.icb.ingressos.domain.enums.StatusPagamento;
import br.com.icb.ingressos.domain.enums.StatusPedido;
import br.com.icb.ingressos.ports.in.ConfirmarPagamentoUseCase;
import br.com.icb.ingressos.ports.in.ConfirmarPagamentoUseCase.NotificacaoPagamento;
import br.com.icb.ingressos.ports.in.ConfirmarPagamentoUseCase.ResultadoPagamento;
import br.com.icb.ingressos.ports.out.GatewayPagamentoIndisponivelException;
import br.com.icb.ingressos.ports.out.GatewayPagamentoPort;
import br.com.icb.ingressos.ports.out.PagamentoRepositoryPort;
import br.com.icb.ingressos.ports.out.PedidoRepositoryPort;

@ExtendWith(MockitoExtension.class)
class VerificarPagamentosServiceTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 8, 30, 12, 0);
    private static final BigDecimal VALOR = new BigDecimal("50.00");

    @Mock private PedidoRepositoryPort pedidoRepository;
    @Mock private PagamentoRepositoryPort pagamentoRepository;
    @Mock private GatewayPagamentoPort gatewayPagamento;
    @Mock private ConfirmarPagamentoUseCase confirmarPagamento;

    private VerificarPagamentosService service;

    @BeforeEach
    void setUp() {
        var clock = Clock.fixed(Instant.parse("2026-08-30T12:00:00Z"), ZoneOffset.UTC);
        service = new VerificarPagamentosService(pedidoRepository, pagamentoRepository,
                gatewayPagamento, confirmarPagamento, clock);
        when(pedidoRepository.listarPendentesCriadosAntesDe(AGORA)).thenReturn(List.of(pedido(1L), pedido(2L)));
        when(pagamentoRepository.buscarPorPedido(1L)).thenReturn(Optional.of(pagamento(1L, "ref-1")));
        when(pagamentoRepository.buscarPorPedido(2L)).thenReturn(Optional.of(pagamento(2L, "ref-2")));
    }

    private static Pedido pedido(long id) {
        return Pedido.reconstituir(id, 7L, AGORA.minusMinutes(5), VALOR, StatusPedido.PENDENTE);
    }

    private static Pagamento pagamento(long pedidoId, String referencia) {
        return Pagamento.reconstituir(pedidoId, pedidoId, null, VALOR, MetodoPagamento.CARTAO,
                StatusPagamento.PENDENTE, referencia);
    }

    @Test
    void confirmaSoOsPedidosPagosNoGateway() {
        when(gatewayPagamento.cobrancaPaga("ref-1")).thenReturn(false);
        when(gatewayPagamento.cobrancaPaga("ref-2")).thenReturn(true);

        assertThat(service.verificarPendentes()).isEqualTo(1);

        verify(confirmarPagamento).confirmar(new NotificacaoPagamento("ref-2", ResultadoPagamento.APROVADO));
        verify(confirmarPagamento, never())
                .confirmar(new NotificacaoPagamento("ref-1", ResultadoPagamento.APROVADO));
    }

    @Test
    void falhaEmUmPedidoNaoImpedeOsDemais() {
        when(gatewayPagamento.cobrancaPaga("ref-1"))
                .thenThrow(new GatewayPagamentoIndisponivelException("fora do ar", null));
        when(gatewayPagamento.cobrancaPaga("ref-2")).thenReturn(true);

        assertThat(service.verificarPendentes()).isEqualTo(1);

        verify(confirmarPagamento).confirmar(any());
    }
}
