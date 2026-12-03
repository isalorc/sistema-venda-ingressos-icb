package br.com.icb.ingressos.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/** Painel do admin (RF-35 / RF-36) de ponta a ponta, com a credencial de dev e persistência em memória. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AdminPainelControllerTest {

    @Autowired private TestRestTemplate cliente;

    @Test
    void painelESistemaExigemToken() {
        assertThat(cliente.getForEntity("/api/admin/painel", Map.class).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(cliente.getForEntity("/api/admin/sistema", Map.class).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void painelDevolveUmPontoPorDiaDoPeriodo() {
        var resposta = consultar("/api/admin/painel?dias=7");

        assertThat(resposta.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(resposta.getBody().get("dias")).isEqualTo(7);
        assertThat((List<?>) resposta.getBody().get("vendasPorDia")).hasSize(7);
    }

    @Test
    void periodoForaDoLimiteEhErroDoCliente() {
        assertThat(consultar("/api/admin/painel?dias=0").getStatusCode().is4xxClientError()).isTrue();
        assertThat(consultar("/api/admin/painel?dias=9999").getStatusCode().is4xxClientError()).isTrue();
    }

    @Test
    void sistemaInformaSaudeETrafego() {
        consultar("/api/admin/painel");

        var corpo = consultar("/api/admin/sistema").getBody();

        assertThat(corpo.get("status")).isEqualTo("UP");
        assertThat(corpo.get("bancoDeDados")).isNull(); // perfil dev: persistência em memória
        assertThat(((Number) corpo.get("requisicoes")).longValue()).isPositive();
    }

    @SuppressWarnings("rawtypes")
    private ResponseEntity<Map> consultar(String caminho) {
        var login = cliente.postForEntity("/api/admin/login",
                Map.of("email", "admin@icb.local", "senha", "admin123"), Map.class);
        var headers = new HttpHeaders();
        headers.setBearerAuth((String) login.getBody().get("token"));
        return cliente.exchange(caminho, HttpMethod.GET, new HttpEntity<>(headers), Map.class);
    }
}
