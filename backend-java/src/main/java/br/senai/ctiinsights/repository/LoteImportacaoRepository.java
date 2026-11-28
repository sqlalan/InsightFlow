package br.senai.ctiinsights.repository;

import br.senai.ctiinsights.domain.LoteImportacao;
import br.senai.ctiinsights.dto.LoteResumo;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LoteImportacaoRepository extends JpaRepository<LoteImportacao, Long> {
    List<LoteResumo> findAllProjectedByOrderByIdDesc();
}
