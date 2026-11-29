package br.senai.ctiinsights.service;

import br.senai.ctiinsights.domain.Cliente;
import br.senai.ctiinsights.domain.EstatisticaLote;
import br.senai.ctiinsights.domain.FaixaFaturamento;
import br.senai.ctiinsights.domain.UploadLote;
import br.senai.ctiinsights.dto.ContagemResponse;
import br.senai.ctiinsights.dto.DashboardResponse;
import br.senai.ctiinsights.dto.IndicadoresResponse;
import br.senai.ctiinsights.dto.InsightResponse;
import br.senai.ctiinsights.dto.LoteResponse;
import br.senai.ctiinsights.exception.RecursoNaoEncontradoException;
import br.senai.ctiinsights.repository.ClienteRepository;
import br.senai.ctiinsights.repository.ContratoRepository;
import br.senai.ctiinsights.repository.EstatisticaLoteRepository;
import br.senai.ctiinsights.repository.InsightRepository;
import br.senai.ctiinsights.repository.UploadLoteRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Monta os numeros do dashboard. As agregacoes rodam no banco (group by), nao em
 * memoria: e o mesmo raciocinio das consultas otimizadas vistas em Banco de Dados.
 */
@Service
public class DashboardService {

    private final ClienteRepository clientes;
    private final ContratoRepository contratos;
    private final InsightRepository insights;
    private final UploadLoteRepository lotes;
    private final EstatisticaLoteRepository estatisticas;
    private final ObjectMapper json;

    public DashboardService(ClienteRepository clientes, ContratoRepository contratos, InsightRepository insights,
            UploadLoteRepository lotes, EstatisticaLoteRepository estatisticas, ObjectMapper json) {
        this.clientes = clientes;
        this.contratos = contratos;
        this.insights = insights;
        this.lotes = lotes;
        this.estatisticas = estatisticas;
        this.json = json;
    }

    /**
     * GET /api/dashboard: o lote e o JSON que o Python calculou para ele.
     *
     * Sem loteId, mostra o ultimo lote PROCESSADO; se nenhum deu certo ainda,
     * o ultimo enviado (a tela mostra o motivo do ERRO). O Java so LE: quem
     * grava upload_lote e estatistica_lote e o Python (banco.py).
     */
    @Transactional(readOnly = true)
    public DashboardResponse obter(Long loteId) {
        UploadLote lote = (loteId != null)
                ? lotes.findById(loteId).orElseThrow(() -> new RecursoNaoEncontradoException("Lote", loteId))
                : lotes.findTopByStatusOrderByEnviadoEmDescIdDesc("PROCESSADO")
                        .or(lotes::findTopByOrderByEnviadoEmDescIdDesc)
                        .orElseThrow(() -> new RecursoNaoEncontradoException(
                                "Nenhuma planilha foi processada ainda. Envie uma planilha para ver os gráficos."));

        // findById(lote.getId()): a chave de estatistica_lote e o proprio id do lote.
        return estatisticas.findById(lote.getId())
                .map(conta -> new DashboardResponse(LoteResponse.de(lote), conta.getGeradoEm(), lerJson(conta)))
                .orElseGet(() -> new DashboardResponse(LoteResponse.de(lote), null, null));
    }

    /** GET /api/dashboard/lotes: os 20 ultimos envios, do mais novo para o mais antigo. */
    @Transactional(readOnly = true)
    public List<LoteResponse> listarLotes() {
        return lotes.findTop20ByOrderByEnviadoEmDescIdDesc().stream().map(LoteResponse::de).toList();
    }

    /** O banco guarda o JSON como texto; aqui ele vira JSON de verdade para o Vue. */
    private JsonNode lerJson(EstatisticaLote conta) {
        try {
            return json.readTree(conta.getResultado());
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("O resultado gravado pelo Python não é um JSON válido.", e);
        }
    }

    @Transactional(readOnly = true)
    public IndicadoresResponse indicadores() {
        Double medio = clientes.faturamentoMedio();
        Double total = clientes.faturamentoTotal();
        return new IndicadoresResponse(
                clientes.count(),
                contratos.count(),
                total == null ? 0d : total,
                medio == null ? 0d : medio,
                converter(clientes.contarPorSegmento()),
                converter(clientes.contarPorNivel()),
                contarPorFaixa(),
                converter(contratos.contarPorServico()),
                converter(contratos.evolucaoMensal()));
    }

    @Transactional(readOnly = true)
    public List<InsightResponse> insights() {
        return insights.findAllByOrderByGeradoEmDesc().stream().map(InsightResponse::de).toList();
    }

    /**
     * A faixa de faturamento nao existe como coluna: ela e calculada por
     * Cliente.calcularFaixaFaturamento(). Agrupar aqui reaproveita essa regra em
     * vez de repetir os cortes em SQL.
     */
    private List<ContagemResponse> contarPorFaixa() {
        Map<FaixaFaturamento, Long> agrupado = clientes.findAll().stream()
                .collect(Collectors.groupingBy(Cliente::calcularFaixaFaturamento,
                        () -> new EnumMap<>(FaixaFaturamento.class), Collectors.counting()));
        return agrupado.entrySet().stream()
                .map(entrada -> new ContagemResponse(entrada.getKey().getDescricao(), entrada.getValue()))
                .toList();
    }

    /** Converte o resultado bruto do group by em pares rotulo/valor para o Chart.js. */
    private List<ContagemResponse> converter(List<Object[]> linhas) {
        return linhas.stream()
                .map(linha -> new ContagemResponse(
                        String.valueOf(linha[0]),
                        ((Number) linha[1]).longValue()))
                .toList();
    }
}
