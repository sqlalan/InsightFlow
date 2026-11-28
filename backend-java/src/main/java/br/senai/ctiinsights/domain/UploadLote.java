package br.senai.ctiinsights.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * Lote = uma planilha enviada.
 *
 * Quem GRAVA nesta tabela e o Python (banco.py): ele cria o lote como
 * PROCESSANDO e depois muda para PROCESSADO ou ERRO. O Java so cria a tabela
 * (Hibernate, a partir deste Model) e le o lote para mostrar no dashboard.
 */
@Entity
@Table(name = "upload_lote")
public class UploadLote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "arquivo_nome", nullable = false)
    private String arquivoNome;

    @Column(name = "enviado_em", nullable = false)
    private LocalDateTime enviadoEm;

    /** PROCESSANDO, PROCESSADO ou ERRO. */
    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "total_linhas", nullable = false)
    private int totalLinhas;

    @Column(name = "linhas_validas", nullable = false)
    private int linhasValidas;

    @Column(name = "linhas_invalidas", nullable = false)
    private int linhasInvalidas;

    @Column(name = "linhas_com_aviso", nullable = false)
    private int linhasComAviso;

    /** Resumo do ETL ou, quando der ERRO, o motivo mostrado na tela. */
    @Column(length = 500)
    private String mensagem;

    protected UploadLote() {
        // exigido pelo JPA
    }

    public Long getId() {
        return id;
    }

    public String getArquivoNome() {
        return arquivoNome;
    }

    public LocalDateTime getEnviadoEm() {
        return enviadoEm;
    }

    public String getStatus() {
        return status;
    }

    public int getTotalLinhas() {
        return totalLinhas;
    }

    public int getLinhasValidas() {
        return linhasValidas;
    }

    public int getLinhasInvalidas() {
        return linhasInvalidas;
    }

    public int getLinhasComAviso() {
        return linhasComAviso;
    }

    public String getMensagem() {
        return mensagem;
    }
}
