package br.senai.ctiinsights.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * "Voce esta ligado?": a Azure, o roteiro de deploy e o testar_tudo.py abrem
 * esta rota para conferir que a API subiu. Publica, nao precisa de login.
 */
@RestController
public class HealthController {
    @GetMapping("/api/health")
    public Map<String, String> health() { return Map.of("status", "ok"); }
}
