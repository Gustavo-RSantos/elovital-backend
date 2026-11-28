package br.com.elovital.service;

import br.com.elovital.dto.ConsultaCriarRequest;
import br.com.elovital.dto.ConsultaRemarcarRequest;
import br.com.elovital.dto.ConsultaResponse;
import br.com.elovital.dto.ConsultaStatusRequest;
import br.com.elovital.exception.RecursoNaoEncontradoException;
import br.com.elovital.exception.RegraNegocioException;
import br.com.elovital.model.Consulta;
import br.com.elovital.model.Idoso;
import br.com.elovital.model.LembreteConsulta;
import br.com.elovital.model.Usuario;
import br.com.elovital.model.enums.StatusConsulta;
import br.com.elovital.repository.ConsultaRepository;
import br.com.elovital.repository.IdosoRepository;
import br.com.elovital.repository.LembreteConsultaRepository;
import br.com.elovital.repository.UsuarioRepository;
import br.com.elovital.security.SecurityUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

@Service
@Transactional
public class ConsultaService {

    private static final Set<StatusConsulta> STATUS_PERMITIDOS_NA_ALTERACAO =
            Set.of(StatusConsulta.REALIZADA, StatusConsulta.CANCELADA, StatusConsulta.FALTEI);

    private final ConsultaRepository consultaRepository;
    private final LembreteConsultaRepository lembreteConsultaRepository;
    private final IdosoRepository idosoRepository;
    private final UsuarioRepository usuarioRepository;

    public ConsultaService(ConsultaRepository consultaRepository,
                           LembreteConsultaRepository lembreteConsultaRepository,
                           IdosoRepository idosoRepository,
                           UsuarioRepository usuarioRepository) {
        this.consultaRepository = consultaRepository;
        this.lembreteConsultaRepository = lembreteConsultaRepository;
        this.idosoRepository = idosoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<ConsultaResponse> listar(Long idosoId) {
        if (!idosoRepository.existsById(idosoId)) {
            throw new RecursoNaoEncontradoException("Idoso", idosoId);
        }
        List<Consulta> consultas = consultaRepository.findByIdosoIdOrderByDataHoraAsc(idosoId);
        if (consultas.isEmpty()) return List.of();

        // Uma única consulta ao banco para todos os lembretes (evita N+1).
        List<Long> ids = consultas.stream().map(Consulta::getId).toList();
        Map<Long, List<Integer>> minutosPorConsulta = new HashMap<>();
        for (LembreteConsulta l : lembreteConsultaRepository.findByConsultaIdIn(ids)) {
            minutosPorConsulta.computeIfAbsent(l.getConsulta().getId(), k -> new java.util.ArrayList<>())
                    .add(l.getAntecedenciaMinutos());
        }
        return consultas.stream()
                .map(c -> paraResposta(c, ordenados(minutosPorConsulta.get(c.getId()))))
                .toList();
    }

    @Transactional(readOnly = true)
    public ConsultaResponse buscar(Long idosoId, Long id) {
        Consulta consulta = obter(idosoId, id);
        return paraResposta(consulta, minutosDe(consulta.getId()));
    }

    public ConsultaResponse criar(Long idosoId, ConsultaCriarRequest req) {
        Idoso idoso = idosoRepository.findById(idosoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Idoso", idosoId));

        Consulta consulta = new Consulta();
        consulta.setIdoso(idoso);
        consulta.setCriadoPor(usuarioAtual());
        consulta.setEspecialidade(req.especialidade().trim());
        consulta.setMedicoNome(textoOuNulo(req.medicoNome()));
        consulta.setDataHora(req.dataHora());
        consulta.setLocalAtendimento(textoOuNulo(req.localAtendimento()));
        consulta.setPreparo(textoOuNulo(req.preparo()));
        consulta.setObservacoes(textoOuNulo(req.observacoes()));
        consulta.setStatus(StatusConsulta.AGENDADA);

        if (req.consultaOrigemId() != null) {
            consulta.setConsultaOrigem(obter(idosoId, req.consultaOrigemId()));
        }

        Consulta salva = consultaRepository.save(consulta);
        List<Integer> minutos = salvarLembretes(salva, req.lembretesMinutos());
        return paraResposta(salva, minutos);
    }

    /** "Fui", "Faltei" ou "Cancelei". Só consultas agendadas mudam de status. */
    public ConsultaResponse atualizarStatus(Long idosoId, Long id, ConsultaStatusRequest req) {
        if (!STATUS_PERMITIDOS_NA_ALTERACAO.contains(req.status())) {
            throw new RegraNegocioException(
                    "Status inválido para esta operação. Use REALIZADA, CANCELADA ou FALTEI (para remarcar, use /remarcar).");
        }
        Consulta consulta = obter(idosoId, id);
        exigirAgendada(consulta);

        consulta.setStatus(req.status());
        if (req.status() == StatusConsulta.REALIZADA) {
            consulta.setAnotacaoPosConsulta(textoOuNulo(req.anotacaoPosConsulta()));
        }
        return paraResposta(consultaRepository.save(consulta), minutosDe(consulta.getId()));
    }

    /**
     * Mantém o histórico: a consulta original vira REMARCADA e nasce uma nova AGENDADA ligada a ela,
     * com os mesmos dados e lembretes (todos ainda não enviados). Devolve a nova consulta.
     */
    public ConsultaResponse remarcar(Long idosoId, Long id, ConsultaRemarcarRequest req) {
        Consulta original = obter(idosoId, id);
        exigirAgendada(original);

        List<Integer> minutos = minutosDe(original.getId());

        original.setStatus(StatusConsulta.REMARCADA);
        consultaRepository.save(original);

        Consulta nova = new Consulta();
        nova.setIdoso(original.getIdoso());
        nova.setCriadoPor(usuarioAtual());
        nova.setConsultaOrigem(original);
        nova.setEspecialidade(original.getEspecialidade());
        nova.setMedicoNome(original.getMedicoNome());
        nova.setDataHora(req.dataHora());
        nova.setLocalAtendimento(original.getLocalAtendimento());
        nova.setPreparo(original.getPreparo());
        nova.setObservacoes(original.getObservacoes());
        nova.setStatus(StatusConsulta.AGENDADA);

        Consulta salva = consultaRepository.save(nova);
        return paraResposta(salva, salvarLembretes(salva, minutos));
    }

    // ---------------------------------------------------------------- helpers

    private Consulta obter(Long idosoId, Long id) {
        return consultaRepository.findByIdAndIdosoId(id, idosoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Consulta", id));
    }

    private void exigirAgendada(Consulta consulta) {
        if (consulta.getStatus() != StatusConsulta.AGENDADA) {
            throw new RegraNegocioException("Somente consultas AGENDADAS podem ser alteradas.");
        }
    }

    private Usuario usuarioAtual() {
        Long usuarioId = SecurityUtils.usuarioIdAtual();
        return usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário", usuarioId));
    }

    private List<Integer> salvarLembretes(Consulta consulta, Collection<Integer> minutos) {
        List<Integer> unicos = ordenados(minutos);
        for (Integer m : unicos) {
            LembreteConsulta l = new LembreteConsulta();
            l.setConsulta(consulta);
            l.setAntecedenciaMinutos(m);
            l.setEnviado(false);
            lembreteConsultaRepository.save(l);
        }
        return unicos;
    }

    private List<Integer> minutosDe(Long consultaId) {
        return ordenados(lembreteConsultaRepository.findByConsultaId(consultaId).stream()
                .map(LembreteConsulta::getAntecedenciaMinutos).toList());
    }

    /** Sem repetidos, do maior para o menor (ex.: [1440, 120]). */
    private static List<Integer> ordenados(Collection<Integer> minutos) {
        if (minutos == null) return List.of();
        return new TreeSet<>(minutos).descendingSet().stream().toList();
    }

    private static String textoOuNulo(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }

    private ConsultaResponse paraResposta(Consulta c, List<Integer> minutos) {
        return new ConsultaResponse(
                c.getId(),
                c.getIdoso().getId(),
                c.getEspecialidade(),
                c.getMedicoNome(),
                c.getDataHora(),
                c.getLocalAtendimento(),
                c.getPreparo(),
                c.getObservacoes(),
                c.getStatus(),
                c.getAnotacaoPosConsulta(),
                c.getConsultaOrigem() != null ? c.getConsultaOrigem().getId() : null,
                minutos
        );
    }
}
