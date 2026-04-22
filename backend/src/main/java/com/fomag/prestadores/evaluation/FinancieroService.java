package com.fomag.prestadores.evaluation;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class FinancieroService extends BaseAreaEvaluationService {

    public FinancieroService(JdbcTemplate jdbc) {
        super("financiero", jdbc);
    }
}
