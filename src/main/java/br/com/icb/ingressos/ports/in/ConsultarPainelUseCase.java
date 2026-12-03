package br.com.icb.ingressos.ports.in;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import br.com.icb.ingressos.domain.enums.StatusPedido;
import br.com.icb.ingressos.domain.enums.StatusVendas;

/**
 * Caso de uso: acompanhar as vendas no painel administrativo (RF-35).
 *
 * <p>Os números do período consideram a <strong>data do pedido</strong>. A
 * ocupação dos eventos é a situação de agora, independente do período.
 */
public interface ConsultarPainelUseCase {

    /** @param dias tamanho do período em dias corridos, contando hoje */
    Painel consultar(int dias);

    /**
     * @param anterior mesmos números nos {@code dias} imediatamente anteriores, até
     *                 o mesmo horário, para a comparação ser justa
     */
    record Painel(
            int dias,
            Resumo atual,
            Resumo anterior,
            List<VendasDoDia> vendasPorDia,
            List<OcupacaoEvento> eventos,
            List<PedidoRecente> pedidosRecentes) {
    }

    /** {@code arrecadado} e {@code ingressosVendidos} contam só pedidos pagos. */
    record Resumo(
            BigDecimal arrecadado,
            int ingressosVendidos,
            int pedidosPagos,
            int pedidosPendentes,
            int pedidosExpirados,
            int pedidosCancelados) {
    }

    /** Pedidos pagos de um dia. Dias sem venda vêm zerados. */
    record VendasDoDia(LocalDate data, BigDecimal arrecadado, int ingressos) {
    }

    record OcupacaoEvento(
            Long id,
            String nome,
            LocalDateTime dataHora,
            StatusVendas statusVendas,
            int capacidade,
            int vendidos,
            int reservados) {
    }

    /** @param nomeEvento nulo só em pedidos antigos cujo lote não pôde ser recuperado */
    record PedidoRecente(
            Long id,
            LocalDateTime dataPedido,
            String nomeCliente,
            String nomeEvento,
            int quantidadeIngressos,
            BigDecimal valorTotal,
            StatusPedido status) {
    }
}
