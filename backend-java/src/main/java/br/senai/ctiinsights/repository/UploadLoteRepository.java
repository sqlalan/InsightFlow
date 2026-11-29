package br.senai.ctiinsights.repository;

import br.senai.ctiinsights.domain.UploadLote;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/** Leitura dos lotes que o Python gravou. O Spring monta o SQL pelo nome do metodo. */
public interface UploadLoteRepository extends JpaRepository<UploadLote, Long> {

    /** O lote mais novo com este status (ex.: o ultimo PROCESSADO). */
    Optional<UploadLote> findTopByStatusOrderByEnviadoEmDescIdDesc(String status);

    /** O lote mais novo, qualquer que seja o status. */
    Optional<UploadLote> findTopByOrderByEnviadoEmDescIdDesc();

    /** Os 20 ultimos envios, para a caixa de escolha do dashboard. */
    List<UploadLote> findTop20ByOrderByEnviadoEmDescIdDesc();
}
