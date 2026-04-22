package com.fomag.prestadores.evaluation;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class TecnicoService extends BaseAreaEvaluationService {

    public TecnicoService(JdbcTemplate jdbc) {
        super("tecnico", jdbc);
    }
}
