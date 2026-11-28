package br.senai.ctiinsights.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "lote_importacao")
public class LoteImportacao {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 255, nullable = false, updatable = false)
    private String arquivo;

    @Column(nullable = false, updatable = false)
    private Instant processadoEm;

    @Column(nullable = false, updatable = false)
    private int linhasRecebidas;

    @Column(nullable = false, updatable = false)
    private int linhasProcessadas;

    @Column(columnDefinition = "text", nullable = false, updatable = false)
    private String resultado;

    protected LoteImportacao() {
    }

    public LoteImportacao(String arquivo, Instant processadoEm, int linhasRecebidas,
            int linhasProcessadas, String resultado) {
        this.arquivo = arquivo;
        this.processadoEm = processadoEm;
        this.linhasRecebidas = linhasRecebidas;
        this.linhasProcessadas = linhasProcessadas;
        this.resultado = resultado;
    }

    public Long getId() { return id; }
    public String getArquivo() { return arquivo; }
    public Instant getProcessadoEm() { return processadoEm; }
    public int getLinhasRecebidas() { return linhasRecebidas; }
    public int getLinhasProcessadas() { return linhasProcessadas; }
    public String getResultado() { return resultado; }
}
