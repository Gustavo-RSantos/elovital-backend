package br.com.elovital.service;

import br.com.elovital.config.AppClock;
import br.com.elovital.model.*;
import br.com.elovital.model.enums.TipoMedicao;
import br.com.elovital.push.PushSender;
import br.com.elovital.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Envia os pushes dos lembretes, conferindo a cada minuto:
 *  - medicamento, água e medição: no minuto do horário cadastrado (fuso elovital.fuso), se ainda não foi feito hoje;
 *  - consulta: quando chega (dataHora - antecedência), uma única vez por lembrete.
 *
 * Formato (o que o app espera): notification {title, body} + data {type, refId},
 * com type = medicine | water | measurement | appointment.
 *
 * Premissas: uma única instância da API (com várias, cada uma enviaria os mesmos avisos; seria preciso
 * um lock distribuído, como o ShedLock). Os avisos vão para o aparelho do próprio idoso.
 * Após uma pausa longa (API fora do ar), só recupera os últimos 5 minutos de lembretes por horário.
 */
@Service
public class LembretePushService {

    private static final Logger log = LoggerFactory.getLogger(LembretePushService.class);
    private static final Duration MAX_RECUPERACAO = Duration.ofMinutes(5);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DIA_MES = DateTimeFormatter.ofPattern("dd/MM");

    private final AppClock clock;
    private final PushSender sender;
    private final TransactionTemplate tx;
    private final LembreteMedicamentoRepository medicamentoRepo;
    private final LembreteAguaRepository aguaRepo;
    private final LembreteMedicaoRepository medicaoRepo;
    private final LembreteConsultaRepository consultaRepo;
    private final RegistroMedicamentoRepository registroMedicamentoRepo;
    private final RegistroAguaRepository registroAguaRepo;
    private final MedicaoSaudeRepository medicaoSaudeRepo;
    private final DispositivoRepository dispositivoRepo;

    private LocalDateTime ultimoMinuto;

    public LembretePushService(AppClock clock, PushSender sender, PlatformTransactionManager txManager,
                               LembreteMedicamentoRepository medicamentoRepo,
                               LembreteAguaRepository aguaRepo,
                               LembreteMedicaoRepository medicaoRepo,
                               LembreteConsultaRepository consultaRepo,
                               RegistroMedicamentoRepository registroMedicamentoRepo,
                               RegistroAguaRepository registroAguaRepo,
                               MedicaoSaudeRepository medicaoSaudeRepo,
                               DispositivoRepository dispositivoRepo) {
        this.clock = clock;
        this.sender = sender;
        this.tx = new TransactionTemplate(txManager);
        this.medicamentoRepo = medicamentoRepo;
        this.aguaRepo = aguaRepo;
        this.medicaoRepo = medicaoRepo;
        this.consultaRepo = consultaRepo;
        this.registroMedicamentoRepo = registroMedicamentoRepo;
        this.registroAguaRepo = registroAguaRepo;
        this.medicaoSaudeRepo = medicaoSaudeRepo;
        this.dispositivoRepo = dispositivoRepo;
    }

    private record Aviso(Long usuarioId, String titulo, String corpo, String tipo, Long refId,
                         Long lembreteConsultaId) {
    }

    @Scheduled(cron = "0 * * * * *")
    public void executar() {
        try {
            LocalDateTime agora = LocalDateTime.now(clock.zona()).truncatedTo(ChronoUnit.MINUTES);

            LocalDateTime de = ultimoMinuto == null ? agora : ultimoMinuto.plusMinutes(1);
            LocalDateTime limite = agora.minus(MAX_RECUPERACAO);
            if (de.isBefore(limite)) de = limite;
            ultimoMinuto = agora;
            if (de.isAfter(agora)) return;

            final LocalDateTime inicio = de;
            List<Aviso> avisos = tx.execute(s -> coletar(inicio, agora));
            if (avisos == null || avisos.isEmpty()) return;
            enviar(avisos);
        } catch (RuntimeException e) {
            log.error("Erro no job de lembretes por push", e);
        }
    }

    private List<Aviso> coletar(LocalDateTime de, LocalDateTime ate) {
        List<Aviso> avisos = new ArrayList<>();

        for (LocalDateTime m = de; !m.isAfter(ate); m = m.plusMinutes(1)) {
            LocalTime ini = m.toLocalTime();
            LocalTime fim = ini.plusSeconds(59);
            LocalDate dia = m.toLocalDate();
            Instant inicioDia = clock.inicioDoDia(dia);
            Instant fimDia = clock.fimDoDia(dia);

            for (LembreteMedicamento lm : medicamentoRepo.findByAtivoTrueAndHorarioBetween(ini, fim)) {
                if (registroMedicamentoRepo.existsByLembreteMedicamentoIdAndDataHoraBetween(
                        lm.getId(), inicioDia, fimDia)) continue;
                Medicamento med = lm.getMedicamento();
                String corpo = med.getDosagem() != null && !med.getDosagem().isBlank()
                        ? med.getNome() + " (" + med.getDosagem() + ")" : med.getNome();
                avisos.add(new Aviso(med.getIdoso().getUsuario().getId(), "Hora do remédio", corpo,
                        "medicine", lm.getId(), null));
            }

            for (LembreteAgua la : aguaRepo.findByHorarioBetween(ini, fim)) {
                if (registroAguaRepo.existsByLembreteAguaIdAndDataHoraBetween(la.getId(), inicioDia, fimDia)) continue;
                String corpo = la.getMetaMl() != null ? "Beba cerca de " + la.getMetaMl() + " ml." : "Beba um copo de água.";
                avisos.add(new Aviso(la.getIdoso().getUsuario().getId(), "Hora de beber água", corpo,
                        "water", la.getId(), null));
            }

            for (LembreteMedicao lm : medicaoRepo.findByAtivoTrueAndHorarioBetween(ini, fim)) {
                Long idosoId = lm.getIdoso().getId();
                boolean jaMediu = medicaoSaudeRepo.findByIdosoIdAndDataHoraBetween(idosoId, inicioDia, fimDia)
                        .stream().anyMatch(x -> x.getTipo() == lm.getTipo());
                if (jaMediu) continue;
                String o = lm.getTipo() == TipoMedicao.PRESSAO ? "a pressão arterial" : "a glicemia";
                avisos.add(new Aviso(lm.getIdoso().getUsuario().getId(), "Hora de medir", "Meça " + o + ".",
                        "measurement", lm.getId(), null));
            }
        }

        Instant limiteConsulta = ate.atZone(clock.zona()).toInstant().plusSeconds(59);
        Instant agora = Instant.now();
        for (LembreteConsulta lc : consultaRepo.pendentesDeConsultasAgendadas()) {
            Consulta c = lc.getConsulta();
            if (!c.getDataHora().isAfter(agora)) continue; // a consulta já passou: não avisa mais
            Instant momento = c.getDataHora().minus(Duration.ofMinutes(lc.getAntecedenciaMinutos()));
            if (momento.isAfter(limiteConsulta)) continue;
            avisos.add(new Aviso(c.getIdoso().getUsuario().getId(), "Consulta: " + c.getEspecialidade(),
                    corpoConsulta(c), "appointment", c.getId(), lc.getId()));
        }
        return avisos;
    }

    private String corpoConsulta(Consulta c) {
        ZonedDateTime quando = c.getDataHora().atZone(clock.zona());
        LocalDate hoje = clock.hoje();
        String dia = quando.toLocalDate().equals(hoje) ? "hoje"
                : quando.toLocalDate().equals(hoje.plusDays(1)) ? "amanhã"
                : "em " + quando.toLocalDate().format(DIA_MES);
        StringBuilder corpo = new StringBuilder();
        if (c.getMedicoNome() != null) corpo.append(c.getMedicoNome()).append(", ");
        corpo.append(dia).append(" às ").append(quando.format(HORA));
        if (c.getLocalAtendimento() != null) corpo.append(". ").append(c.getLocalAtendimento());
        return corpo.toString();
    }

    /** O envio (rede) fica fora da transação do banco. */
    private void enviar(List<Aviso> avisos) {
        Set<String> invalidos = new HashSet<>();
        List<Long> lembretesEnviados = new ArrayList<>();

        for (Aviso aviso : avisos) {
            List<Dispositivo> aparelhos = dispositivoRepo.findByUsuarioId(aviso.usuarioId());
            if (aparelhos.isEmpty()) {
                log.debug("Usuário {} sem aparelho cadastrado: '{}' não enviado.", aviso.usuarioId(), aviso.titulo());
            }
            Map<String, String> dados = Map.of("type", aviso.tipo(), "refId", String.valueOf(aviso.refId()));
            for (Dispositivo d : aparelhos) {
                if (sender.enviar(d.getTokenPush(), aviso.titulo(), aviso.corpo(), dados)
                        == PushSender.Resultado.TOKEN_INVALIDO) {
                    invalidos.add(d.getTokenPush());
                }
            }
            if (aviso.lembreteConsultaId() != null) lembretesEnviados.add(aviso.lembreteConsultaId());
        }

        tx.executeWithoutResult(s -> {
            for (String token : invalidos) dispositivoRepo.findByTokenPush(token).ifPresent(dispositivoRepo::delete);
            for (Long id : lembretesEnviados) consultaRepo.findById(id).ifPresent(l -> l.setEnviado(true));
        });
    }
}
