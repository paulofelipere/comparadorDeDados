package org.example.pdf;

/**
 * Um atendimento/exame extraído de um relatório em PDF.
 *
 * @param paciente       nome do paciente
 * @param exame          tipo/descrição do exame
 * @param convenio       convênio ou plano de saúde
 * @param data           data de realização, quando disponível
 * @param codigoPaciente código do paciente no relatório, quando disponível
 * @param codigoExame    código do exame no relatório, quando disponível
 * @param quantidade     quantidade realizada, quando disponível
 * @param pagina         página do PDF de origem
 */
public record Atendimento(
        String paciente,
        String exame,
        String convenio,
        String data,
        String codigoPaciente,
        String codigoExame,
        String quantidade,
        int pagina) {
}
