package com.fomag.prestadores.evaluation;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class EvaluationDetail {
    String tipoCalificacion;
    Integer numero;
    String documentoRevisar;
    String descripcion;
    String resultado;
    String observacion;
    String fechaEvaluacion;
}
