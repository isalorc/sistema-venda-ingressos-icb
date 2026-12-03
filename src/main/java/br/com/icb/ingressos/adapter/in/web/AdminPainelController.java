package br.com.icb.ingressos.adapter.in.web;

import java.lang.management.ManagementFactory;
import java.util.concurrent.TimeUnit;

import org.springframework.boot.actuate.health.CompositeHealth;
import org.springframework.boot.actuate.health.HealthEndpoint;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import br.com.icb.ingressos.adapter.in.web.dto.PainelResponse;
import br.com.icb.ingressos.adapter.in.web.dto.SistemaResponse;
import br.com.icb.ingressos.ports.in.ConsultarPainelUseCase;
import io.micrometer.core.instrument.MeterRegistry;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * Observabilidade para o administrador: acompanhamento das vendas (RF-35) e
 * saúde técnica da API (RF-36). Exige administrador autenticado (RF-26).
 *
 * <p>A saúde técnica vem direto do Actuator/Micrometer: é dado de infraestrutura,
 * sem regra de negócio, por isso não passa por um caso de uso.
 */
@RestController
@RequestMapping("/api/admin")
@Tag(name = "Painel", description = "Acompanhamento de vendas e saúde do sistema (requer login)")
public class AdminPainelController {

    private final ConsultarPainelUseCase consultarPainel;
    private final HealthEndpoint saude;
    private final MeterRegistry metricas;

    public AdminPainelController(ConsultarPainelUseCase consultarPainel,
                                 HealthEndpoint saude,
                                 MeterRegistry metricas) {
        this.consultarPainel = consultarPainel;
        this.saude = saude;
        this.metricas = metricas;
    }

    @GetMapping("/painel")
    @Operation(summary = "Resumo de vendas dos últimos N dias e ocupação atual dos eventos")
    public PainelResponse painel(@RequestParam(defaultValue = "30") @Min(1) @Max(365) int dias) {
        return PainelResponse.de(consultarPainel.consultar(dias));
    }

    @GetMapping("/sistema")
    @Operation(summary = "Saúde da API e do banco, com tráfego desde a subida")
    public SistemaResponse sistema() {
        var geral = saude.health();
        var banco = geral instanceof CompositeHealth composto && composto.getComponents() != null
                ? composto.getComponents().get("db")
                : null;

        var requisicoes = 0L;
        var erros = 0L;
        var tempoTotalMs = 0.0;
        for (var timer : metricas.find("http.server.requests").timers()) {
            var uri = timer.getId().getTag("uri");
            if (uri == null || !uri.startsWith("/api/")) {
                continue;
            }
            requisicoes += timer.count();
            tempoTotalMs += timer.totalTime(TimeUnit.MILLISECONDS);
            if ("SERVER_ERROR".equals(timer.getId().getTag("outcome"))) {
                erros += timer.count();
            }
        }

        return new SistemaResponse(
                geral.getStatus().getCode(),
                banco == null ? null : banco.getStatus().getCode(),
                TimeUnit.MILLISECONDS.toSeconds(ManagementFactory.getRuntimeMXBean().getUptime()),
                requisicoes,
                erros,
                requisicoes == 0 ? 0 : Math.round(tempoTotalMs / requisicoes));
    }
}
