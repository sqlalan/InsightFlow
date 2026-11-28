package br.senai.ctiinsights.service;

import br.senai.ctiinsights.domain.LoteImportacao;
import br.senai.ctiinsights.dto.ClienteResponse;
import br.senai.ctiinsights.dto.ContagemResponse;
import br.senai.ctiinsights.dto.IndicadoresResponse;
import br.senai.ctiinsights.dto.InsightResponse;
import br.senai.ctiinsights.dto.LoteResultado;
import br.senai.ctiinsights.dto.LoteResultado.ContratoDoLote;
import br.senai.ctiinsights.dto.LoteResultado.Qualidade;
import br.senai.ctiinsights.dto.LoteResumo;
import br.senai.ctiinsights.exception.RecursoNaoEncontradoException;
import br.senai.ctiinsights.repository.LoteImportacaoRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class LoteImportacaoService {
    private final LoteImportacaoRepository lotes;
    private final ObjectMapper mapper;

    public LoteImportacaoService(LoteImportacaoRepository lotes, ObjectMapper mapper) {
        this.lotes = lotes;
        this.mapper = mapper;
    }

    public Long registrar(String arquivo, int linhasRecebidas, List<ClienteResponse> clientes,
            List<ContratoDoLote> contratos, List<InsightResponse> insights, Qualidade qualidade, List<String> avisos) {
        var resultado = new LoteResultado(indicadores(clientes, contratos), clientes, contratos, insights, qualidade, avisos);
        try {
            return lotes.save(new LoteImportacao(arquivo, Instant.now(), linhasRecebidas,
                    clientes.size(), mapper.writeValueAsString(resultado))).getId();
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Não foi possível gravar o resultado da importação.", e);
        }
    }

    public List<LoteResumo> listar() {
        return lotes.findAllProjectedByOrderByIdDesc();
    }

    public Detalhe consultar(Long id) {
        LoteImportacao lote = lotes.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Lote", id));
        try {
            return new Detalhe(LoteResumo.de(lote), mapper.readValue(lote.getResultado(), LoteResultado.class));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Não foi possível ler o resultado do lote " + id + ".", e);
        }
    }

    private static IndicadoresResponse indicadores(List<ClienteResponse> clientes, List<ContratoDoLote> contratos) {
        var faturamentos = clientes.stream().map(ClienteResponse::faturamentoAnual)
                .filter(Objects::nonNull).mapToDouble(BigDecimal::doubleValue).summaryStatistics();
        return new IndicadoresResponse(clientes.size(), contratos.size(), faturamentos.getSum(), faturamentos.getAverage(),
                agrupar(clientes, ClienteResponse::segmento), agrupar(clientes, ClienteResponse::nivel),
                agrupar(clientes, ClienteResponse::faixaFaturamento), agrupar(contratos, ContratoDoLote::servico),
                agrupar(contratos, contrato -> YearMonth.from(contrato.dataInicio()).toString()));
    }

    private static <T> List<ContagemResponse> agrupar(List<T> registros, Function<T, String> rotulo) {
        return registros.stream().collect(Collectors.groupingBy(rotulo, TreeMap::new, Collectors.counting()))
                .entrySet().stream().map(grupo -> new ContagemResponse(grupo.getKey(), grupo.getValue())).toList();
    }

    public record Detalhe(LoteResumo lote, LoteResultado resultado) {
    }
}
