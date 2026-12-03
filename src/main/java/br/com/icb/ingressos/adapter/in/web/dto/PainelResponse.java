package br.com.icb.ingressos.adapter.in.web.dto;

import java.util.List;

import br.com.icb.ingressos.ports.in.ConsultarPainelUseCase.OcupacaoEvento;
import br.com.icb.ingressos.ports.in.ConsultarPainelUseCase.Painel;
import br.com.icb.ingressos.ports.in.ConsultarPainelUseCase.PedidoRecente;
import br.com.icb.ingressos.ports.in.ConsultarPainelUseCase.Resumo;
import br.com.icb.ingressos.ports.in.ConsultarPainelUseCase.VendasDoDia;

/** Painel de acompanhamento de vendas (RF-35). */
public record PainelResponse(
        int dias,
        Resumo atual,
        Resumo anterior,
        List<VendasDoDia> vendasPorDia,
        List<OcupacaoEvento> eventos,
        List<PedidoRecente> pedidosRecentes) {

    public static PainelResponse de(Painel painel) {
        return new PainelResponse(painel.dias(), painel.atual(), painel.anterior(),
                painel.vendasPorDia(), painel.eventos(), painel.pedidosRecentes());
    }
}
