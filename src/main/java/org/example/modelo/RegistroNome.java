package org.example.modelo;

/**
 * Um nome lido de um arquivo, com sua grafia original, a forma normalizada
 * usada na comparação e o número da linha (ou registro) de origem.
 *
 * <p>Opcionalmente carrega o exame realizado, o convênio/plano de saúde e a
 * data do atendimento associados ao registro.</p>
 *
 * @param original    valor exatamente como estava no arquivo (sem espaços nas pontas)
 * @param normalizado valor sem acentos, em maiúsculas e com espaços normalizados
 * @param linha       número da linha no CSV (registro) ou na planilha (linha do Excel)
 * @param exame       exame/procedimento, quando existir no arquivo
 * @param convenio    convênio/plano de saúde, quando existir no arquivo
 * @param data        data do atendimento/exame, quando existir no arquivo
 */
public record RegistroNome(
        String original,
        String normalizado,
        int linha,
        String exame,
        String convenio,
        String data) {

    public RegistroNome {
        if (original == null) {
            original = "";
        }
        if (normalizado == null) {
            normalizado = "";
        }
        exame = exame == null ? "" : exame.strip();
        convenio = convenio == null ? "" : convenio.strip();
        data = data == null ? "" : data.strip();
    }

    public RegistroNome(String original, String normalizado, int linha,
                        String exame, String convenio) {
        this(original, normalizado, linha, exame, convenio, "");
    }

    public RegistroNome(String original, String normalizado, int linha) {
        this(original, normalizado, linha, "", "", "");
    }

    public boolean temDadosComplementares() {
        return !exame.isEmpty() || !convenio.isEmpty() || !data.isEmpty();
    }
}
