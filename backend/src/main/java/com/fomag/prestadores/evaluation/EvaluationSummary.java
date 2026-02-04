package com.fomag.prestadores.evaluation;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class EvaluationSummary {
    String nit;
    int juridico;
    int tecnico;
    int financiero;
    String estado;
}
