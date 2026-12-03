package br.com.icb.ingressos.adapter.in.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import br.com.icb.ingressos.ports.in.VerificarPagamentosUseCase;

/**
 * Dispara periodicamente a verificação dos pagamentos pendentes no gateway (RF-37),
 * no intervalo {@code app.pagamento.intervalo-verificacao}. Como na expiração de
 * reservas, uma falha é logada e não interrompe o agendamento (RNF-28).
 */
@Component
public class VerificacaoDePagamentosScheduler {

    private static final Logger log = LoggerFactory.getLogger(VerificacaoDePagamentosScheduler.class);

    private final VerificarPagamentosUseCase verificarPagamentos;

    public VerificacaoDePagamentosScheduler(VerificarPagamentosUseCase verificarPagamentos) {
        this.verificarPagamentos = verificarPagamentos;
    }

    @Scheduled(fixedDelayString = "${app.pagamento.intervalo-verificacao}")
    public void verificarPagamentosPendentes() {
        try {
            verificarPagamentos.verificarPendentes();
        } catch (RuntimeException excecao) {
            log.warn("Falha na verificação de pagamentos; próxima execução tentará de novo.", excecao);
        }
    }
}
