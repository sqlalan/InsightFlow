package br.senai.ctiinsights.repository;

import br.senai.ctiinsights.domain.EstatisticaLote;
import org.springframework.data.jpa.repository.JpaRepository;

/** O id e o proprio lote_id: findById(loteId) traz o JSON daquele lote. */
public interface EstatisticaLoteRepository extends JpaRepository<EstatisticaLote, Long> {
}
