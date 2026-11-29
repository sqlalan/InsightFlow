package br.senai.ctiinsights.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Relacionamentos da aula de Model, lidos de volta do banco nos dois sentidos:
 * Consultor 1:N Cliente, Cliente 1:N Contrato, Servico 1:N Contrato e
 * Contrato 1:N Insight.
 */
@DataJpaTest
@ActiveProfiles("local")
class RelacionamentosTest {

    @Autowired EntityManager em;

    @Test
    void relacionamentosDoProjetoCti() {
        Consultor consultor = new Consultor("Ana Souza", null);
        Servico firewall = new Servico("Firewall", null);
        em.persist(consultor);
        em.persist(firewall);

        Cliente cliente = new Cliente("CTI001", "Indústria", NivelCliente.A, new BigDecimal("1850000"));
        cliente.setConsultor(consultor);
        Contrato contrato = new Contrato(LocalDate.of(2025, 1, 15), StatusContrato.ATIVO, firewall);
        cliente.adicionarContrato(contrato);
        em.persist(cliente);   // cascade: grava o contrato junto

        Insight insight = new InsightServico("Contrato candidato a renovação.", "Firewall", 1);
        insight.setContrato(contrato);
        em.persist(insight);

        em.flush();   // manda tudo para o banco
        em.clear();   // esquece os objetos: o que vier agora e lido do banco

        assertEquals(1, em.find(Consultor.class, consultor.getId()).getClientes().size());
        assertEquals(1, em.find(Servico.class, firewall.getId()).getContratos().size());
        Contrato lido = em.find(Contrato.class, contrato.getId());
        assertEquals("CTI001", lido.getCliente().getCodigoCti());
        assertEquals(1, lido.getInsights().size());
        assertEquals("Firewall", lido.getInsights().get(0).getContrato().getServico().getNome());
    }
}
