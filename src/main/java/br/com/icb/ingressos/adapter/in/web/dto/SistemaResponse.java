package br.com.icb.ingressos.adapter.in.web.dto;

/**
 * Saúde técnica da API (RF-36). Requisições, erros e tempo médio são acumulados
 * desde que a aplicação subiu e consideram só as rotas {@code /api/**}.
 *
 * @param status        situação geral no padrão do Actuator ({@code UP}, {@code DOWN}…)
 * @param bancoDeDados  situação do banco; nulo quando a persistência é em memória
 * @param errosServidor respostas 5xx
 * @param tempoMedioMs  tempo médio de resposta, em milissegundos
 */
public record SistemaResponse(
        String status,
        String bancoDeDados,
        long noArHaSegundos,
        long requisicoes,
        long errosServidor,
        long tempoMedioMs) {
}
