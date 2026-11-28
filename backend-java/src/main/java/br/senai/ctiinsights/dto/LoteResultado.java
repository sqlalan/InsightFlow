package br.senai.ctiinsights.dto;

import br.senai.ctiinsights.domain.StatusContrato;
import java.time.LocalDate;
import java.util.List;

public record LoteResultado(IndicadoresResponse indicadores, List<ClienteResponse> clientes,
        List<ContratoDoLote> contratos, List<InsightResponse> insights, Qualidade qualidade, List<String> avisos) {
    public record ContratoDoLote(String codigoCti, String servico, LocalDate dataInicio, StatusContrato status) {
    }

    public record Qualidade(int foraDoEnvio, int descartadasNoTratamento, int semCodigo,
            int codigosDuplicados, int faturamentoAusente, int semServico) {
    }
}
