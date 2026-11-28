package br.senai.ctiinsights.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

/**
 * Resultado das contas do Python para um lote: o JSON que o dashboard le.
 *
 * Relacao 1:1 com UploadLote. @MapsId faz a chave primaria desta tabela ser o
 * proprio id do lote (lote_id), entao cada lote tem no maximo um resultado.
 * Quem grava e o Python (banco.py); o Java so le.
 */
@Entity
@Table(name = "estatistica_lote")
public class EstatisticaLote {

    @Id
    @Column(name = "lote_id")
    private Long loteId;

    @MapsId
    @OneToOne
    @JoinColumn(name = "lote_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private UploadLote lote;

    @Column(name = "gerado_em", nullable = false)
    private LocalDateTime geradoEm;

    /** JSON com resumo, porSegmento, porNivel, porConsultor, porServico, porMes, topClientes e insights. */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String resultado;

    protected EstatisticaLote() {
        // exigido pelo JPA
    }

    public Long getLoteId() {
        return loteId;
    }

    public UploadLote getLote() {
        return lote;
    }

    public LocalDateTime getGeradoEm() {
        return geradoEm;
    }

    public String getResultado() {
        return resultado;
    }
}
