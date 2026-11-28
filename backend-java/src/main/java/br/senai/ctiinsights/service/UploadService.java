package br.senai.ctiinsights.service;

import br.senai.ctiinsights.dto.ClienteDTO;
import br.senai.ctiinsights.dto.LoteRequest;
import br.senai.ctiinsights.dto.UploadResponse;
import br.senai.ctiinsights.exception.AnaliseException;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Caminho do envio: o Java valida e encaminha; o Python limpa, calcula e grava.
 *
 * 1. ClienteValidacaoService: codigo repetido e padronizacao (aula 10);
 * 2. PythonEtlService: POST /etl com as linhas preparadas;
 * 3. telemetria: registra se o Python deu certo ou nao (tela de Relatorios).
 */
@Service
public class UploadService {

    private final ClienteValidacaoService validacao;
    private final PythonEtlService etl;
    private final TelemetriaService telemetria;

    public UploadService(ClienteValidacaoService validacao, PythonEtlService etl, TelemetriaService telemetria) {
        this.validacao = validacao;
        this.etl = etl;
        this.telemetria = telemetria;
    }

    public UploadResponse enviarValidadas(LoteRequest pedido) {
        long inicio = System.currentTimeMillis();
        List<ClienteDTO> preparadas = validacao.validarEPreparar(pedido.linhas());

        PythonEtlService.ResultadoEtl resultado;
        try {
            resultado = etl.enviar(pedido.arquivoNome(), pedido.recebidas(), pedido.invalidas(), preparadas);
        } catch (AnaliseException e) {
            telemetria.registrar("ETL_PYTHON", "ERRO", e.getMessage(), System.currentTimeMillis() - inicio);
            throw e;
        }

        long duracao = System.currentTimeMillis() - inicio;
        telemetria.registrar("ETL_PYTHON", "OK",
                "Lote " + resultado.loteId() + ": " + resultado.clientes() + " clientes gravados", duracao);
        return new UploadResponse(resultado.loteId(), pedido.arquivoNome(), pedido.recebidas(),
                resultado.clientes(), resultado.contratos(), resultado.insights(), resultado.recusadas(), duracao);
    }
}
