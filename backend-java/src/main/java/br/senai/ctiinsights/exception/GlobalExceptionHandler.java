package br.senai.ctiinsights.exception;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

/**
 * Traduz as excecoes do dominio em respostas HTTP claras para o Front-end.
 * Sem isso, um erro de validacao chegaria na tela como 500 sem explicacao.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(org.springframework.security.authentication.BadCredentialsException.class)
    public ResponseEntity<ApiError> credenciaisInvalidas(Exception ex) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ApiError.of(
                401, "CREDENCIAIS_INVALIDAS", "E-mail ou senha inválidos."));
    }

    @ExceptionHandler(ContaNaoLiberadaException.class)
    public ResponseEntity<ApiError> contaNaoLiberada(ContaNaoLiberadaException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(ApiError.of(
                403, ex.getCodigo(), ex.getMessage()));
    }

    @ExceptionHandler(EmailJaCadastradoException.class)
    public ResponseEntity<ApiError> emailJaCadastrado(EmailJaCadastradoException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiError.of(
                409, "EMAIL_JA_CADASTRADO", ex.getMessage()));
    }

    @ExceptionHandler({HttpMessageNotReadableException.class,
            MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiError> requisicaoInvalida(Exception ex) {
        return ResponseEntity.badRequest().body(ApiError.of(
                HttpStatus.BAD_REQUEST.value(), "DADOS_INVALIDOS",
                "Revise o formato e os campos da requisição enviada."));
    }



    @ExceptionHandler(ClienteDuplicadoException.class)
    public ResponseEntity<ApiError> clienteDuplicado(ClienteDuplicadoException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiError.of(
                HttpStatus.CONFLICT.value(),
                "CLIENTE_DUPLICADO",
                ex.getMessage()));
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ApiError> naoEncontrado(RecursoNaoEncontradoException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiError.of(
                HttpStatus.NOT_FOUND.value(),
                "NAO_ENCONTRADO",
                ex.getMessage()));
    }

    @ExceptionHandler(AnaliseException.class)
    public ResponseEntity<ApiError> analise(AnaliseException ex) {
        // A mensagem diz o motivo (Python desligado, chave errada, erro no ETL):
        // e o que a pessoa precisa para resolver. O detalhe tecnico fica no log.
        log.error("Falha no ETL do Python: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(ApiError.of(
                HttpStatus.SERVICE_UNAVAILABLE.value(),
                "FALHA_NA_ANALISE",
                ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> validacao(MethodArgumentNotValidException ex) {
        List<String> detalhes = ex.getBindingResult().getFieldErrors().stream()
                .map(erro -> erro.getField() + ": " + erro.getDefaultMessage())
                .toList();
        return ResponseEntity.badRequest().body(ApiError.of(
                HttpStatus.BAD_REQUEST.value(),
                "DADOS_INVALIDOS",
                "Revise os campos enviados.",
                detalhes));
    }

    /**
     * Erro de DTO dentro de uma lista (POST /api/clientes/validar).
     *
     * A apostila trata so MethodArgumentNotValidException, mas com
     * List<@Valid ClienteDTO> o Spring Boot 3 lanca HandlerMethodValidationException.
     * Sem este metodo a resposta seria 400 com corpo vazio. "indice" diz qual
     * item da lista falhou (comeca em 0), para o Front apontar a linha.
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<Map<String, String>> validacaoDaLista(HandlerMethodValidationException ex) {
        ParameterErrors item = ex.getBeanResults().get(0);
        FieldError erro = item.getFieldErrors().get(0);
        return ResponseEntity.badRequest().body(Map.of(
                "mensagem", "Dados inválidos",
                "campo", erro.getField(),
                "erro", erro.getDefaultMessage(),
                "indice", String.valueOf(item.getContainerIndex())));
    }

    /** Regra de lote quebrada no ClienteValidacaoService, como codigo repetido. */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> regraDeNegocio(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of(
                "mensagem", "Regra de validação não atendida",
                "erro", ex.getMessage()));
    }

}
