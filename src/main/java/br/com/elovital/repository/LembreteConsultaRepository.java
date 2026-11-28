package br.com.elovital.repository;

import br.com.elovital.model.LembreteConsulta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LembreteConsultaRepository extends JpaRepository<LembreteConsulta, Long> {

    List<LembreteConsulta> findByConsultaId(Long consultaId);
    List<LembreteConsulta> findByConsultaIdIn(java.util.Collection<Long> consultaIds);

    /** Lembretes ainda não enviados de consultas agendadas (carrega consulta, idoso e usuário de uma vez). */
    @Query("select l from LembreteConsulta l join fetch l.consulta c join fetch c.idoso i join fetch i.usuario "
            + "where l.enviado = false and c.status = br.com.elovital.model.enums.StatusConsulta.AGENDADA")
    List<LembreteConsulta> pendentesDeConsultasAgendadas();
}
