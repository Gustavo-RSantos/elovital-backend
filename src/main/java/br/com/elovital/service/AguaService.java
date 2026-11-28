package br.com.elovital.service;

import br.com.elovital.config.AppClock;
import br.com.elovital.dto.AguaRegistroRequest;
import br.com.elovital.dto.AguaRegistroResponse;
import br.com.elovital.exception.RecursoNaoEncontradoException;
import br.com.elovital.model.Idoso;
import br.com.elovital.model.RegistroAgua;
import br.com.elovital.repository.IdosoRepository;
import br.com.elovital.repository.RegistroAguaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/** Registro livre de água (o botão "+ copo" do app), além do lembrete de água da rotina. */
@Service
@Transactional
public class AguaService {

    private final RegistroAguaRepository registroAguaRepository;
    private final IdosoRepository idosoRepository;
    private final AppClock clock;

    public AguaService(RegistroAguaRepository registroAguaRepository,
                       IdosoRepository idosoRepository,
                       AppClock clock) {
        this.registroAguaRepository = registroAguaRepository;
        this.idosoRepository = idosoRepository;
        this.clock = clock;
    }

    /** Todos os registros do dia (inclusive os feitos ao marcar o lembrete de água), do mais antigo ao mais novo. */
    @Transactional(readOnly = true)
    public List<AguaRegistroResponse> listarDoDia(Long idosoId, LocalDate data) {
        if (!idosoRepository.existsById(idosoId)) {
            throw new RecursoNaoEncontradoException("Idoso", idosoId);
        }
        LocalDate dia = data != null ? data : clock.hoje();
        return registroAguaRepository
                .findByIdosoIdAndDataHoraBetween(idosoId, clock.inicioDoDia(dia), clock.fimDoDia(dia))
                .stream()
                .sorted(Comparator.comparing(RegistroAgua::getDataHora).thenComparing(RegistroAgua::getId))
                .map(this::paraResposta)
                .toList();
    }

    public AguaRegistroResponse registrar(Long idosoId, AguaRegistroRequest req) {
        Idoso idoso = idosoRepository.findById(idosoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Idoso", idosoId));

        RegistroAgua registro = new RegistroAgua();
        registro.setIdoso(idoso);
        registro.setQuantidadeMl(req.quantidadeMl());
        registro.setDataHora(req.dataHora() != null ? req.dataHora() : Instant.now());
        return paraResposta(registroAguaRepository.save(registro));
    }

    public void remover(Long idosoId, Long id) {
        RegistroAgua registro = registroAguaRepository.findByIdAndIdosoId(id, idosoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Registro de água", id));
        registroAguaRepository.delete(registro);
    }

    private AguaRegistroResponse paraResposta(RegistroAgua r) {
        return new AguaRegistroResponse(
                r.getId(),
                r.getIdoso().getId(),
                r.getDataHora(),
                r.getQuantidadeMl(),
                r.getLembreteAgua() != null ? r.getLembreteAgua().getId() : null
        );
    }
}
