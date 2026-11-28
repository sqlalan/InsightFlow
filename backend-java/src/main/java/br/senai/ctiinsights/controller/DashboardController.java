package br.senai.ctiinsights.controller;

import br.senai.ctiinsights.dto.DashboardResponse;
import br.senai.ctiinsights.dto.IndicadoresResponse;
import br.senai.ctiinsights.dto.InsightResponse;
import br.senai.ctiinsights.dto.LoteResponse;
import br.senai.ctiinsights.dto.TelemetriaResponse;
import br.senai.ctiinsights.service.DashboardService;
import br.senai.ctiinsights.service.TelemetriaService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Alimenta os cartoes, graficos e insights da tela de dashboard. */
@RestController
@RequestMapping("/api")
public class DashboardController {

    private final DashboardService dashboard;
    private final TelemetriaService telemetria;

    public DashboardController(DashboardService dashboard, TelemetriaService telemetria) {
        this.dashboard = dashboard;
        this.telemetria = telemetria;
    }

    /** Graficos da ultima planilha processada (ou de ?loteId=3), lidos do JSON do Python. */
    @GetMapping("/dashboard")
    public DashboardResponse dashboard(@RequestParam(required = false) Long loteId) {
        return dashboard.obter(loteId);
    }

    /** Ultimos lotes enviados, para escolher qual planilha ver. */
    @GetMapping("/dashboard/lotes")
    public List<LoteResponse> lotes() {
        return dashboard.listarLotes();
    }

    /** Numeros da carteira atual, calculados direto nas tabelas (group by). */
    @GetMapping("/indicadores")
    public IndicadoresResponse indicadores() {
        return dashboard.indicadores();
    }

    @GetMapping("/insights")
    public List<InsightResponse> insights() {
        return dashboard.insights();
    }

    @GetMapping("/telemetria")
    public List<TelemetriaResponse> telemetria() {
        return telemetria.ultimosEventos().stream().map(TelemetriaResponse::de).toList();
    }
}
