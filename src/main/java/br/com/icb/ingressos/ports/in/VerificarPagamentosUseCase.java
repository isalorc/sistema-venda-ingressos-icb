package br.com.icb.ingressos.ports.in;

/**
 * Caso de uso: perguntar ao gateway se as cobranças pendentes já foram pagas e
 * confirmar as que foram (RF-37). Complementa o webhook, que depende de o sistema
 * ter um endereço público e de a notificação chegar.
 */
public interface VerificarPagamentosUseCase {

    /** @return quantos pagamentos foram confirmados nesta verificação */
    int verificarPendentes();
}
