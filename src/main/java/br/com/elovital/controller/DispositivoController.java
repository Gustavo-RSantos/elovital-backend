package br.com.elovital.controller;

import br.com.elovital.dto.DispositivoRemoverRequest;
import br.com.elovital.dto.DispositivoRequest;
import br.com.elovital.service.DispositivoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Cadastro do aparelho do usuário logado para push (rota sem idosoId: vale para qualquer perfil). */
@RestController
@RequestMapping("/api/dispositivos")
public class DispositivoController {

    private final DispositivoService dispositivoService;

    public DispositivoController(DispositivoService dispositivoService) {
        this.dispositivoService = dispositivoService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void registrar(@Valid @RequestBody DispositivoRequest req) {
        dispositivoService.registrar(req);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@Valid @RequestBody DispositivoRemoverRequest req) {
        dispositivoService.remover(req);
    }
}
