package br.com.icb.ingressos.usecase;

import java.time.Clock;
import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import br.com.icb.ingressos.domain.Pedido;
import br.com.icb.ingressos.domain.enums.StatusPagamento;
import br.com.icb.ingressos.ports.in.ConfirmarPagamentoUseCase;
import br.com.icb.ingressos.ports.in.ConfirmarPagamentoUseCase.NotificacaoPagamento;
import br.com.icb.ingressos.ports.in.ConfirmarPagamentoUseCase.ResultadoPagamento;
import br.com.icb.ingressos.ports.in.VerificarPagamentosUseCase;
import br.com.icb.ingressos.ports.out.GatewayPagamentoPort;
import br.com.icb.ingressos.ports.out.PagamentoRepositoryPort;
import br.com.icb.ingressos.ports.out.PedidoRepositoryPort;

/**
 * Confirma os pagamentos aprovados consultando o gateway (RF-37).
 *
 * <p>De propósito sem {@code @Transactional}: a consulta ao gateway é uma chamada
 * de rede e não deve segurar transação. Cada confirmação abre a sua, no
 * {@link ConfirmarPagamentoUseCase}. Falha em um pedido não impede os demais.
 */
@Service
public class VerificarPagamentosService implements VerificarPagamentosUseCase {

    private static final Logger log = LoggerFactory.getLogger(VerificarPagamentosService.class);

    private final PedidoRepositoryPort pedidoRepository;
    private final PagamentoRepositoryPort pagamentoRepository;
    private final GatewayPagamentoPort gatewayPagamento;
    private final ConfirmarPagamentoUseCase confirmarPagamento;
    private final Clock clock;

    public VerificarPagamentosService(PedidoRepositoryPort pedidoRepository,
                                      PagamentoRepositoryPort pagamentoRepository,
                                      GatewayPagamentoPort gatewayPagamento,
                                      ConfirmarPagamentoUseCase confirmarPagamento,
                                      Clock clock) {
        this.pedidoRepository = pedidoRepository;
        this.pagamentoRepository = pagamentoRepository;
        this.gatewayPagamento = gatewayPagamento;
        this.confirmarPagamento = confirmarPagamento;
        this.clock = clock;
    }

    @Override
    public int verificarPendentes() {
        var confirmados = 0;
        for (var pedido : pedidoRepository.listarPendentesCriadosAntesDe(LocalDateTime.now(clock))) {
            try {
                if (confirmarSePago(pedido)) {
                    confirmados++;
                }
            } catch (RuntimeException excecao) {
                log.warn("Não foi possível verificar o pagamento do pedido {}; nova tentativa em instantes. {}",
                        pedido.getId(), excecao.getMessage());
            }
        }
        return confirmados;
    }

    private boolean confirmarSePago(Pedido pedido) {
        var referencia = pagamentoRepository.buscarPorPedido(pedido.getId())
                .filter(pagamento -> pagamento.getStatus() == StatusPagamento.PENDENTE)
                .map(pagamento -> pagamento.getReferenciaGateway());
        if (referencia.isEmpty() || !gatewayPagamento.cobrancaPaga(referencia.get())) {
            return false;
        }
        confirmarPagamento.confirmar(new NotificacaoPagamento(referencia.get(), ResultadoPagamento.APROVADO));
        log.info("Pagamento do pedido {} confirmado por consulta ao gateway.", pedido.getId());
        return true;
    }
}
