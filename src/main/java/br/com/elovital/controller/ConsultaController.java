package br.com.elovital.controller;

import br.com.elovital.dto.ConsultaCriarRequest;
import br.com.elovital.dto.ConsultaRemarcarRequest;
import br.com.elovital.dto.ConsultaResponse;
import br.com.elovital.dto.ConsultaStatusRequest;
import br.com.elovital.service.ConsultaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/idosos/{idosoId}/consultas")
public class ConsultaController {

    private final ConsultaService consultaService;

    public ConsultaController(ConsultaService consultaService) {
        this.consultaService = consultaService;
    }

    @GetMapping
    public List<ConsultaResponse> listar(@PathVariable Long idosoId) {
        return consultaService.listar(idosoId);
    }

    @GetMapping("/{id}")
    public ConsultaResponse buscar(@PathVariable Long idosoId, @PathVariable Long id) {
        return consultaService.buscar(idosoId, id);
    }

    @PostMapping
    public ResponseEntity<ConsultaResponse> criar(@PathVariable Long idosoId,
                                                  @Valid @RequestBody ConsultaCriarRequest req) {
        ConsultaResponse criada = consultaService.criar(idosoId, req);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criada.id()).toUri();
        return ResponseEntity.created(location).body(criada);
    }

    @PatchMapping("/{id}/status")
    public ConsultaResponse atualizarStatus(@PathVariable Long idosoId, @PathVariable Long id,
                                            @Valid @RequestBody ConsultaStatusRequest req) {
        return consultaService.atualizarStatus(idosoId, id, req);
    }

    @PostMapping("/{id}/remarcar")
    public ResponseEntity<ConsultaResponse> remarcar(@PathVariable Long idosoId, @PathVariable Long id,
                                                     @Valid @RequestBody ConsultaRemarcarRequest req) {
        ConsultaResponse nova = consultaService.remarcar(idosoId, id, req);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/idosos/{idosoId}/consultas/{id}").buildAndExpand(idosoId, nova.id()).toUri();
        return ResponseEntity.created(location).body(nova);
    }
}
