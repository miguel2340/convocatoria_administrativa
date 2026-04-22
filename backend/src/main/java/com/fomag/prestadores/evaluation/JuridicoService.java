package com.fomag.prestadores.evaluation;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class JuridicoService extends BaseAreaEvaluationService {

    public JuridicoService(JdbcTemplate jdbc) {
        super("juridico", jdbc);
    }
}
