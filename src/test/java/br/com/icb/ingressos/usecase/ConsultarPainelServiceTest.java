package br.com.icb.ingressos.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import br.com.icb.ingressos.domain.Evento;
import br.com.icb.ingressos.domain.Lote;
import br.com.icb.ingressos.domain.Pedido;
import br.com.icb.ingressos.domain.Usuario;
import br.com.icb.ingressos.domain.enums.StatusIngresso;
import br.com.icb.ingressos.domain.enums.StatusPedido;
import br.com.icb.ingressos.domain.enums.StatusVendas;
import br.com.icb.ingressos.ports.out.EventoRepositoryPort;
import br.com.icb.ingressos.ports.out.IngressoRepositoryPort;
import br.com.icb.ingressos.ports.out.LoteRepositoryPort;
import br.com.icb.ingressos.ports.out.PedidoRepositoryPort;
import br.com.icb.ingressos.ports.out.UsuarioRepositoryPort;

@ExtendWith(MockitoExtension.class)
class ConsultarPainelServiceTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 8, 30, 12, 0);
    /** Período de 7 dias: 24/08 a 30/08. O anterior começa em 17/08. */
    private static final LocalDateTime INICIO_ANTERIOR = LocalDateTime.of(2026, 8, 17, 0, 0);

    @Mock private EventoRepositoryPort eventoRepository;
    @Mock private LoteRepositoryPort loteRepository;
    @Mock private IngressoRepositoryPort ingressoRepository;
    @Mock private PedidoRepositoryPort pedidoRepository;
    @Mock private UsuarioRepositoryPort usuarioRepository;

    private ConsultarPainelService service;

    @BeforeEach
    void setUp() {
        var clock = Clock.fixed(Instant.parse("2026-08-30T12:00:00Z"), ZoneOffset.UTC);
        service = new ConsultarPainelService(eventoRepository, loteRepository, ingressoRepository,
                pedidoRepository, usuarioRepository, clock, Duration.ofMinutes(15));
        lenient().when(usuarioRepository.buscarPorId(7L)).thenReturn(Optional.of(
                Usuario.reconstituir(7L, "Maria", "maria@email.com", "11999990000", "hash", AGORA)));
    }

    private static Pedido pedido(long id, int quantidade, LocalDateTime data, String valor, StatusPedido status) {
        return Pedido.reconstituir(id, 7L, 10L, quantidade, data, new BigDecimal(valor), status);
    }

    @Test
    void resumeOPeriodoEComparaComOAnteriorAteOMesmoHorario() {
        when(pedidoRepository.listarCriadosDesde(INICIO_ANTERIOR)).thenReturn(List.of(
                pedido(1, 2, AGORA.minusHours(1), "100.00", StatusPedido.PAGO),
                pedido(2, 1, LocalDateTime.of(2026, 8, 24, 0, 0), "50.00", StatusPedido.PAGO),
                pedido(3, 1, AGORA.minusDays(1), "50.00", StatusPedido.EXPIRADO),
                pedido(4, 1, AGORA.minusDays(1), "50.00", StatusPedido.CANCELADO),
                pedido(5, 1, AGORA.minusMinutes(5), "50.00", StatusPedido.PENDENTE),
                pedido(6, 1, LocalDateTime.of(2026, 8, 20, 9, 0), "30.00", StatusPedido.PAGO),
                // 23/08 às 13h: depois do horário equivalente, fora da comparação
                pedido(7, 1, LocalDateTime.of(2026, 8, 23, 13, 0), "999.00", StatusPedido.PAGO)));

        var painel = service.consultar(7);

        assertThat(painel.atual().arrecadado()).isEqualByComparingTo("150.00");
        assertThat(painel.atual().ingressosVendidos()).isEqualTo(3);
        assertThat(painel.atual().pedidosPagos()).isEqualTo(2);
        assertThat(painel.atual().pedidosPendentes()).isEqualTo(1);
        assertThat(painel.atual().pedidosExpirados()).isEqualTo(1);
        assertThat(painel.atual().pedidosCancelados()).isEqualTo(1);
        assertThat(painel.anterior().arrecadado()).isEqualByComparingTo("30.00");

        assertThat(painel.vendasPorDia()).hasSize(7);
        assertThat(painel.vendasPorDia().get(0).data()).isEqualTo(LocalDate.of(2026, 8, 24));
        assertThat(painel.vendasPorDia().get(0).arrecadado()).isEqualByComparingTo("50.00");
        assertThat(painel.vendasPorDia().get(1).arrecadado()).isZero();
        assertThat(painel.vendasPorDia().get(6).ingressos()).isEqualTo(2);
        assertThat(painel.pedidosRecentes()).extracting("id").containsExactly(5L, 1L, 4L, 3L, 2L);
        assertThat(painel.pedidosRecentes().get(0).nomeCliente()).isEqualTo("Maria");
    }

    @Test
    void reservaVencidaContaComoExpiradaAntesDoJobPassar() {
        when(pedidoRepository.listarCriadosDesde(INICIO_ANTERIOR)).thenReturn(List.of(
                pedido(1, 1, AGORA.minusMinutes(16), "50.00", StatusPedido.PENDENTE)));

        var painel = service.consultar(7);

        assertThat(painel.atual().pedidosPendentes()).isZero();
        assertThat(painel.atual().pedidosExpirados()).isEqualTo(1);
        assertThat(painel.pedidosRecentes().get(0).status()).isEqualTo(StatusPedido.EXPIRADO);
    }

    @Test
    void ocupacaoIgnoraCanceladosESeparaVendidosDeReservados() {
        var futuro = Evento.reconstituir(1L, "Congresso", null, AGORA.plusDays(10));
        var cancelado = Evento.reconstituir(2L, "Retiro", null, AGORA.plusDays(5), null, null, AGORA);
        when(eventoRepository.listarTodos()).thenReturn(List.of(futuro, cancelado));
        when(loteRepository.listarPorEvento(1L)).thenReturn(List.of(
                Lote.reconstituir(10L, 1L, "Inteira", new BigDecimal("50.00"), 100, 60)));
        when(loteRepository.listarPorEvento(2L)).thenReturn(List.of());
        when(ingressoRepository.contarPorEventoNosStatus(1L,
                EnumSet.of(StatusIngresso.VENDIDO, StatusIngresso.UTILIZADO))).thenReturn(35L);
        when(ingressoRepository.contarPorEventoNosStatus(1L,
                EnumSet.of(StatusIngresso.RESERVADO))).thenReturn(5L);

        var eventos = service.consultar(7).eventos();

        assertThat(eventos).hasSize(1);
        assertThat(eventos.get(0).capacidade()).isEqualTo(100);
        assertThat(eventos.get(0).vendidos()).isEqualTo(35);
        assertThat(eventos.get(0).reservados()).isEqualTo(5);
        assertThat(eventos.get(0).statusVendas()).isEqualTo(StatusVendas.A_VENDA);
    }

    @Test
    void periodoInvalidoEhRecusado() {
        assertThatIllegalArgumentException().isThrownBy(() -> service.consultar(0));
    }
}
