package br.com.elovital.service;

import br.com.elovital.dto.DispositivoRemoverRequest;
import br.com.elovital.dto.DispositivoRequest;
import br.com.elovital.exception.RecursoNaoEncontradoException;
import br.com.elovital.model.Dispositivo;
import br.com.elovital.model.Usuario;
import br.com.elovital.model.enums.TipoToken;
import br.com.elovital.repository.DispositivoRepository;
import br.com.elovital.repository.UsuarioRepository;
import br.com.elovital.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class DispositivoService {

    private final DispositivoRepository dispositivoRepository;
    private final UsuarioRepository usuarioRepository;

    public DispositivoService(DispositivoRepository dispositivoRepository,
                              UsuarioRepository usuarioRepository) {
        this.dispositivoRepository = dispositivoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    /**
     * Upsert: como token_push é único, se o código já existe (por exemplo, outra pessoa
     * usou o mesmo aparelho antes) ele passa a pertencer ao usuário logado.
     */
    public void registrar(DispositivoRequest req) {
        Long usuarioId = SecurityUtils.usuarioIdAtual();
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", usuarioId));

        String token = req.token().trim();
        Dispositivo dispositivo = dispositivoRepository.findByTokenPush(token).orElseGet(Dispositivo::new);
        dispositivo.setTokenPush(token);
        dispositivo.setUsuario(usuario);
        dispositivo.setPlataforma(req.plataforma());
        dispositivo.setTipoToken(req.tipoToken() != null ? req.tipoToken() : TipoToken.FCM);
        dispositivoRepository.save(dispositivo);
    }

    /**
     * Idempotente: se o código não existe ou é de outro usuário, não faz nada
     * (não revela a existência do código e não apaga o aparelho de outra pessoa).
     */
    public void remover(DispositivoRemoverRequest req) {
        Long usuarioId = SecurityUtils.usuarioIdAtual();
        dispositivoRepository.findByTokenPush(req.token().trim())
                .filter(d -> d.getUsuario().getId().equals(usuarioId))
                .ifPresent(dispositivoRepository::delete);
    }
}
