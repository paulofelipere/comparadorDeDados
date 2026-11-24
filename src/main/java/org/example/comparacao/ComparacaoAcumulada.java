package org.example.comparacao;

import org.example.modelo.FonteNomes;
import org.example.modelo.RegistroNome;
import org.example.modelo.TipoArquivo;
import org.example.texto.NormalizadorNome;
import org.example.texto.SimilaridadeExame;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Consolida uma comparação já feita em uma base única, usada para congelar o
 * resultado anterior e comparar novos arquivos com ele.
 *
 * <p>A base é a <strong>união</strong> dos registros dos arquivos comparados,
 * sem duplicar o mesmo paciente/exame/convênio/data. Assim, um exame que constava
 * em qualquer um dos arquivos anteriores é reconhecido ao comparar o próximo.</p>
 */
public final class ComparacaoAcumulada {

    private ComparacaoAcumulada() {
    }

    /** Cria a base consolidada a partir de todos os resultados da comparação. */
    public static FonteNomes consolidar(ComparacaoMultipla comparacao) {
        Map<String, RegistroNome> unicos = new LinkedHashMap<>();
        for (ResultadoComparacao resultado : comparacao.resultados()) {
            adicionar(unicos, resultado.origem1());
            adicionar(unicos, resultado.origem2());
        }

        List<RegistroNome> registros = new ArrayList<>(unicos.size());
        int linha = 1;
        for (RegistroNome registro : unicos.values()) {
            registros.add(new RegistroNome(
                    registro.original(),
                    registro.normalizado(),
                    linha++,
                    registro.exame(),
                    registro.convenio(),
                    registro.data()));
        }

        return new FonteNomes(
                Path.of("resultado-anterior.csv"),
                TipoArquivo.CSV,
                null,
                "",
                "resultado congelado",
                registros);
    }

    private static void adicionar(Map<String, RegistroNome> unicos, FonteNomes fonte) {
        if (fonte == null) {
            return;
        }
        for (RegistroNome registro : fonte.registros()) {
            String chave = registro.normalizado()
                    + '\u0000' + SimilaridadeExame.canonico(registro.exame())
                    + '\u0000' + NormalizadorNome.normalizar(registro.convenio())
                    + '\u0000' + NormalizadorNome.normalizar(registro.data());
            unicos.putIfAbsent(chave, registro);
        }
    }
}
