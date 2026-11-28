package br.senai.ctiinsights.controller;

import br.senai.ctiinsights.dto.LoteRequest;
import br.senai.ctiinsights.dto.UploadResponse;
import br.senai.ctiinsights.service.UploadService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Recebe do Pinia so as linhas validas da planilha, em JSON.
 * O arquivo .xlsx nunca chega ao servidor: quem le a planilha e o navegador.
 */
@RestController
@RequestMapping("/api/uploads")
public class UploadController {

    private final UploadService uploads;

    public UploadController(UploadService uploads) {
        this.uploads = uploads;
    }

    @PostMapping("/validadas")   // POST /api/uploads/validadas
    public UploadResponse enviarValidadas(@Valid @RequestBody LoteRequest pedido) {
        return uploads.enviarValidadas(pedido);
    }
}
