package br.senai.ctiinsights.exception;

/** Falha ao entregar o lote ao servico Python (desligado, chave errada ou erro no ETL). */
public class AnaliseException extends RuntimeException {

    public AnaliseException(String mensagem) {
        super(mensagem);
    }

    public AnaliseException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
