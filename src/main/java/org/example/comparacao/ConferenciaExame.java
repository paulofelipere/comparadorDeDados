package org.example.comparacao;

/**
 * Conferência de um exame para um paciente: se ele foi confirmado, o motivo e a data.
 *
 * @param paciente nome do paciente
 * @param exame    exame conferido
 * @param feito    {@code true} quando o exame consta nos dois arquivos
 * @param motivo    explicação do resultado (em qual arquivo consta ou não)
 * @param data      data(s) encontrada(s) para o exame nos arquivos
 */
public record ConferenciaExame(
        String paciente,
        String exame,
        boolean feito,
        String motivo,
        String data) {

    public ConferenciaExame {
        data = data == null ? "" : data.strip();
    }

    public ConferenciaExame(String paciente, String exame, boolean feito, String motivo) {
        this(paciente, exame, feito, motivo, "");
    }

    public String feitoTexto() {
        return feito ? "Sim" : "Não";
    }

    public String dataTexto() {
        return data.isEmpty() ? "—" : data;
    }
}
