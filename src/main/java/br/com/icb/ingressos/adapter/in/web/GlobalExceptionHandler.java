package br.com.icb.ingressos.adapter.in.web;

import br.com.icb.ingressos.domain.exception.DominioException;
import br.com.icb.ingressos.domain.exception.IngressoEsgotadoException;
import br.com.icb.ingressos.domain.exception.LoteIndisponivelException;
import br.com.icb.ingressos.domain.exception.QuantidadeIndisponivelException;
import br.com.icb.ingressos.domain.exception.RecursoNaoEncontradoException;
import br.com.icb.ingressos.domain.exception.TransicaoInvalidaException;
import br.com.icb.ingressos.ports.out.GatewayPagamentoIndisponivelException;
import br.com.icb.ingressos.usecase.CredenciaisInvalidasException;
import br.com.icb.ingressos.usecase.EmailJaCadastradoException;
import jakarta.validation.ConstraintViolationException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Converte exceções não tratadas em respostas HTTP padronizadas ({@link ErroResponse}),
 * sem vazar stack trace para o consumidor da API.
 *
 * <p>Estende {@link ResponseEntityExceptionHandler} para reaproveitar o tratamento
 * das exceções nativas do Spring MVC (rota inexistente, método não suportado,
 * JSON malformado etc.), apenas trocando o corpo da resposta pelo formato padrão.
 *
 * <p>As exceções de domínio ({@link DominioException} e subtipos) são traduzidas
 * abaixo: recurso inexistente &rarr; 404, violação de invariante de estado ou
 * estoque &rarr; 409, demais violações de regra &rarr; 422.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Erros de validação do corpo ({@code @Valid} em {@code @RequestBody}) → 422 com a lista de campos. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException excecao,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest requisicao) {
        var campos = excecao.getBindingResult().getFieldErrors().stream()
                .map(GlobalExceptionHandler::paraCampoInvalido)
                .toList();
        var corpo = ErroResponse.de(HttpStatus.UNPROCESSABLE_ENTITY,
                "Um ou mais campos são inválidos.", caminho(requisicao), campos);
        return handleExceptionInternal(excecao, corpo, headers, HttpStatus.UNPROCESSABLE_ENTITY, requisicao);
    }

    /** Padroniza o corpo de todas as exceções tratadas pela superclasse (404, 405, 415, 400…). */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception excecao,
                                                             Object corpo,
                                                             HttpHeaders headers,
                                                             HttpStatusCode statusCode,
                                                             WebRequest requisicao) {
        var status = resolverStatus(statusCode);
        if (status.is5xxServerError()) {
            log.error("Erro do Spring MVC ao processar {}", caminho(requisicao), excecao);
        }
        var corpoPadronizado = (corpo instanceof ErroResponse erro)
                ? erro
                : ErroResponse.de(status, mensagemPara(status), caminho(requisicao));
        return super.handleExceptionInternal(excecao, corpoPadronizado, headers, statusCode, requisicao);
    }

    /** Validação de parâmetros/query ({@code @Validated} no controller) — não coberta pela superclasse. */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErroResponse> tratarParametroInvalido(ConstraintViolationException excecao,
                                                                WebRequest requisicao) {
        var campos = excecao.getConstraintViolations().stream()
                .map(violacao -> new ErroResponse.CampoInvalido(
                        violacao.getPropertyPath().toString(), violacao.getMessage()))
                .toList();
        return ResponseEntity.unprocessableEntity().body(ErroResponse.de(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "Um ou mais parâmetros são inválidos.",
                caminho(requisicao),
                campos));
    }

    /** Entidade referenciada não existe (RN — compra de lote inexistente etc.). */
    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErroResponse> tratarRecursoNaoEncontrado(RecursoNaoEncontradoException excecao,
                                                                   WebRequest requisicao) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ErroResponse.de(
                HttpStatus.NOT_FOUND, excecao.getMessage(), caminho(requisicao)));
    }

    /** Lote esgotado (RN-1) → 409, conforme {@code docs/regrasDeNegocio.md}. */
    @ExceptionHandler(IngressoEsgotadoException.class)
    public ResponseEntity<ErroResponse> tratarIngressoEsgotado(IngressoEsgotadoException excecao,
                                                               WebRequest requisicao) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ErroResponse.de(
                HttpStatus.CONFLICT, excecao.getMessage(), caminho(requisicao)));
    }

    /** Transição de estado não permitida pela máquina de estados → 409 (conflito com o estado atual). */
    @ExceptionHandler(TransicaoInvalidaException.class)
    public ResponseEntity<ErroResponse> tratarTransicaoInvalida(TransicaoInvalidaException excecao,
                                                                WebRequest requisicao) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ErroResponse.de(
                HttpStatus.CONFLICT, excecao.getMessage(), caminho(requisicao)));
    }

    /** Compra de lote que não é o ativo do evento (agendado/encerrado/na fila — RN virada de lote) → 409. */
    @ExceptionHandler(LoteIndisponivelException.class)
    public ResponseEntity<ErroResponse> tratarLoteIndisponivel(LoteIndisponivelException excecao,
                                                               WebRequest requisicao) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ErroResponse.de(
                HttpStatus.CONFLICT, excecao.getMessage(), caminho(requisicao)));
    }

    /** Fallback para qualquer outra violação de regra de negócio → 422. */
    @ExceptionHandler(QuantidadeIndisponivelException.class)
    public ResponseEntity<ErroResponse> tratarQuantidadeIndisponivel(QuantidadeIndisponivelException excecao,
                                                                     WebRequest requisicao) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ErroResponse.de(
                HttpStatus.CONFLICT, excecao.getMessage(), caminho(requisicao)));
    }

    @ExceptionHandler(EmailJaCadastradoException.class)
    public ResponseEntity<ErroResponse> tratarEmailJaCadastrado(EmailJaCadastradoException excecao,
                                                                WebRequest requisicao) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ErroResponse.de(
                HttpStatus.CONFLICT, excecao.getMessage(), caminho(requisicao)));
    }

    @ExceptionHandler(DominioException.class)
    public ResponseEntity<ErroResponse> tratarViolacaoDeRegra(DominioException excecao,
                                                              WebRequest requisicao) {
        return ResponseEntity.unprocessableEntity().body(ErroResponse.de(
                HttpStatus.UNPROCESSABLE_ENTITY, excecao.getMessage(), caminho(requisicao)));
    }

    /** Login de admin com e-mail/senha que não conferem (RF-19) → 401. */
    @ExceptionHandler(CredenciaisInvalidasException.class)
    public ResponseEntity<ErroResponse> tratarCredenciaisInvalidas(CredenciaisInvalidasException excecao,
                                                                   WebRequest requisicao) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ErroResponse.de(
                HttpStatus.UNAUTHORIZED, excecao.getMessage(), caminho(requisicao)));
    }

    /** Webhook de pagamento sem segredo válido (RF-16) → 401. */
    @ExceptionHandler(AutenticacaoWebhookException.class)
    public ResponseEntity<ErroResponse> tratarWebhookNaoAutenticado(AutenticacaoWebhookException excecao,
                                                                    WebRequest requisicao) {
        log.warn("Notificação de webhook rejeitada em {}: segredo inválido.", caminho(requisicao));
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ErroResponse.de(
                HttpStatus.UNAUTHORIZED, excecao.getMessage(), caminho(requisicao)));
    }

    /** Gateway de pagamento fora do ar ou recusando a requisição → 503; a reserva é desfeita. */
    @ExceptionHandler(GatewayPagamentoIndisponivelException.class)
    public ResponseEntity<ErroResponse> tratarGatewayIndisponivel(GatewayPagamentoIndisponivelException excecao,
                                                                  WebRequest requisicao) {
        log.error("Gateway de pagamento indisponível em {}: {}", caminho(requisicao), excecao.getMessage());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(ErroResponse.de(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Não foi possível iniciar o pagamento agora. Tente de novo em instantes.",
                caminho(requisicao)));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErroResponse> tratarArgumentoIlegal(IllegalArgumentException excecao,
                                                              WebRequest requisicao) {
        return ResponseEntity.badRequest().body(ErroResponse.de(
                HttpStatus.BAD_REQUEST,
                excecao.getMessage(),
                caminho(requisicao)));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroResponse> tratarInesperado(Exception excecao, WebRequest requisicao) {
        log.error("Erro inesperado ao processar {}", caminho(requisicao), excecao);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ErroResponse.de(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocorreu um erro inesperado. Tente novamente mais tarde.",
                caminho(requisicao)));
    }

    private static ErroResponse.CampoInvalido paraCampoInvalido(FieldError erro) {
        return new ErroResponse.CampoInvalido(erro.getField(), erro.getDefaultMessage());
    }

    private static HttpStatus resolverStatus(HttpStatusCode codigo) {
        var status = HttpStatus.resolve(codigo.value());
        return status != null ? status : HttpStatus.INTERNAL_SERVER_ERROR;
    }

    private static String mensagemPara(HttpStatus status) {
        return switch (status) {
            case NOT_FOUND -> "Recurso não encontrado.";
            case METHOD_NOT_ALLOWED -> "Método HTTP não suportado para este recurso.";
            case UNSUPPORTED_MEDIA_TYPE -> "Tipo de conteúdo não suportado.";
            case NOT_ACCEPTABLE -> "Nenhuma representação aceitável disponível.";
            case BAD_REQUEST -> "Requisição inválida.";
            default -> status.getReasonPhrase();
        };
    }

    private static String caminho(WebRequest requisicao) {
        if (requisicao instanceof ServletWebRequest servlet) {
            return servlet.getRequest().getRequestURI();
        }
        return "";
    }
}
