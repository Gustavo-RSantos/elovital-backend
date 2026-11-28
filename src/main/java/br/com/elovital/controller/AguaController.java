package br.com.elovital.controller;

import br.com.elovital.dto.AguaRegistroRequest;
import br.com.elovital.dto.AguaRegistroResponse;
import br.com.elovital.service.AguaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/idosos/{idosoId}/agua")
public class AguaController {

    private final AguaService aguaService;

    public AguaController(AguaService aguaService) {
        this.aguaService = aguaService;
    }

    @GetMapping
    public List<AguaRegistroResponse> listar(@PathVariable Long idosoId,
                                             @RequestParam(required = false) LocalDate data) {
        return aguaService.listarDoDia(idosoId, data);
    }

    @PostMapping
    public ResponseEntity<AguaRegistroResponse> registrar(@PathVariable Long idosoId,
                                                          @Valid @RequestBody AguaRegistroRequest req) {
        AguaRegistroResponse criado = aguaService.registrar(idosoId, req);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(criado.id()).toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@PathVariable Long idosoId, @PathVariable Long id) {
        aguaService.remover(idosoId, id);
    }
}
