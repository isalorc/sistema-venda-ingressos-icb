package br.com.icb.ingressos.usecase;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.icb.ingressos.domain.ClassificacaoDeLotes;
import br.com.icb.ingressos.domain.Evento;
import br.com.icb.ingressos.domain.Lote;
import br.com.icb.ingressos.domain.Pedido;
import br.com.icb.ingressos.domain.Usuario;
import br.com.icb.ingressos.domain.enums.StatusIngresso;
import br.com.icb.ingressos.domain.enums.StatusPedido;
import br.com.icb.ingressos.ports.in.ConsultarPainelUseCase;
import br.com.icb.ingressos.ports.out.EventoRepositoryPort;
import br.com.icb.ingressos.ports.out.IngressoRepositoryPort;
import br.com.icb.ingressos.ports.out.LoteRepositoryPort;
import br.com.icb.ingressos.ports.out.PedidoRepositoryPort;
import br.com.icb.ingressos.ports.out.UsuarioRepositoryPort;

/**
 * Monta o painel de acompanhamento de vendas (RF-35). A autenticação do
 * administrador (RF-26) é responsabilidade do adapter de entrada.
 *
 * <p>Reserva vencida conta como expirada mesmo antes de o job de expiração
 * passar, como na área do cliente (RF-34).
 */
@Service
public class ConsultarPainelService implements ConsultarPainelUseCase {

    private static final int LIMITE_PEDIDOS_RECENTES = 8;

    private final EventoRepositoryPort eventoRepository;
    private final LoteRepositoryPort loteRepository;
    private final IngressoRepositoryPort ingressoRepository;
    private final PedidoRepositoryPort pedidoRepository;
    private final UsuarioRepositoryPort usuarioRepository;
    private final Clock clock;
    private final Duration ttlReserva;

    public ConsultarPainelService(EventoRepositoryPort eventoRepository,
                                  LoteRepositoryPort loteRepository,
                                  IngressoRepositoryPort ingressoRepository,
                                  PedidoRepositoryPort pedidoRepository,
                                  UsuarioRepositoryPort usuarioRepository,
                                  Clock clock,
                                  @Value("${app.reserva.ttl}") Duration ttlReserva) {
        this.eventoRepository = eventoRepository;
        this.loteRepository = loteRepository;
        this.ingressoRepository = ingressoRepository;
        this.pedidoRepository = pedidoRepository;
        this.usuarioRepository = usuarioRepository;
        this.clock = clock;
        this.ttlReserva = ttlReserva;
    }

    @Override
    @Transactional(readOnly = true)
    public Painel consultar(int dias) {
        if (dias < 1) {
            throw new IllegalArgumentException("dias deve ser maior que zero.");
        }
        var agora = LocalDateTime.now(clock);
        var primeiroDia = agora.toLocalDate().minusDays(dias - 1L);
        var inicio = primeiroDia.atStartOfDay();
        var fimAnterior = agora.minusDays(dias);

        var pedidos = pedidoRepository.listarCriadosDesde(inicio.minusDays(dias));
        var atuais = pedidos.stream().filter(p -> !p.getDataPedido().isBefore(inicio)).toList();
        var anteriores = pedidos.stream().filter(p -> !p.getDataPedido().isAfter(fimAnterior)).toList();

        var ocupacao = new ArrayList<OcupacaoEvento>();
        var nomeEventoPorLote = new HashMap<Long, String>();
        for (var evento : eventoRepository.listarTodos()) {
            var lotes = loteRepository.listarPorEvento(evento.getId());
            lotes.forEach(lote -> nomeEventoPorLote.put(lote.getId(), evento.getNome()));
            if (!evento.cancelado()) {
                ocupacao.add(ocupacaoDe(evento, lotes, agora));
            }
        }
        ocupacao.sort(Comparator.comparing(OcupacaoEvento::dataHora).reversed());

        return new Painel(
                dias,
                resumir(atuais, agora),
                resumir(anteriores, agora),
                vendasPorDia(atuais, primeiroDia, dias),
                List.copyOf(ocupacao),
                recentes(atuais, nomeEventoPorLote, agora));
    }

    private Resumo resumir(List<Pedido> pedidos, LocalDateTime agora) {
        var porStatus = pedidos.stream()
                .collect(Collectors.groupingBy(pedido -> statusEm(pedido, agora), Collectors.counting()));
        var pagos = pagos(pedidos);
        return new Resumo(
                somarValor(pagos),
                somarIngressos(pagos),
                pagos.size(),
                porStatus.getOrDefault(StatusPedido.PENDENTE, 0L).intValue(),
                porStatus.getOrDefault(StatusPedido.EXPIRADO, 0L).intValue(),
                porStatus.getOrDefault(StatusPedido.CANCELADO, 0L).intValue());
    }

    private static List<VendasDoDia> vendasPorDia(List<Pedido> pedidos, LocalDate primeiroDia, int dias) {
        var porDia = pagos(pedidos).stream()
                .collect(Collectors.groupingBy(pedido -> pedido.getDataPedido().toLocalDate()));
        return primeiroDia.datesUntil(primeiroDia.plusDays(dias))
                .map(dia -> {
                    var doDia = porDia.getOrDefault(dia, List.of());
                    return new VendasDoDia(dia, somarValor(doDia), somarIngressos(doDia));
                })
                .toList();
    }

    private OcupacaoEvento ocupacaoDe(Evento evento, List<Lote> lotes, LocalDateTime agora) {
        return new OcupacaoEvento(
                evento.getId(),
                evento.getNome(),
                evento.getDataHora(),
                ClassificacaoDeLotes.de(evento, lotes, agora).statusVendas(),
                lotes.stream().mapToInt(Lote::getQuantidadeTotal).sum(),
                (int) ingressoRepository.contarPorEventoNosStatus(evento.getId(),
                        EnumSet.of(StatusIngresso.VENDIDO, StatusIngresso.UTILIZADO)),
                (int) ingressoRepository.contarPorEventoNosStatus(evento.getId(),
                        EnumSet.of(StatusIngresso.RESERVADO)));
    }

    private List<PedidoRecente> recentes(List<Pedido> pedidos, Map<Long, String> nomeEventoPorLote,
                                         LocalDateTime agora) {
        return pedidos.stream()
                .sorted(Comparator.comparing(Pedido::getDataPedido).thenComparing(Pedido::getId).reversed())
                .limit(LIMITE_PEDIDOS_RECENTES)
                .map(pedido -> new PedidoRecente(
                        pedido.getId(),
                        pedido.getDataPedido(),
                        usuarioRepository.buscarPorId(pedido.getUsuarioId()).map(Usuario::getNome).orElse(null),
                        nomeEventoPorLote.get(pedido.getLoteId()),
                        pedido.getQuantidadeIngressos(),
                        pedido.getValorTotal(),
                        statusEm(pedido, agora)))
                .toList();
    }

    private StatusPedido statusEm(Pedido pedido, LocalDateTime agora) {
        return pedido.reservaExpirada(agora, ttlReserva) ? StatusPedido.EXPIRADO : pedido.getStatus();
    }

    private static List<Pedido> pagos(List<Pedido> pedidos) {
        return pedidos.stream().filter(pedido -> pedido.getStatus() == StatusPedido.PAGO).toList();
    }

    private static BigDecimal somarValor(List<Pedido> pedidos) {
        return pedidos.stream().map(Pedido::getValorTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static int somarIngressos(List<Pedido> pedidos) {
        return pedidos.stream().mapToInt(Pedido::getQuantidadeIngressos).sum();
    }
}
