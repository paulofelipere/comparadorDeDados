package org.example.pdf;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LeitorTabelaOcrTest {

    @Test
    void reconstroiColunasEPreservaLinhaSemExame() {
        List<PalavraOcr> palavras = new ArrayList<>();
        cabecalho(palavras);

        linha(palavras, 120,
                "ANA PAULA SOUZA",
                "ToraxPA",
                "25/08/2026",
                "DX",
                "R$", "12,00");

        linha(palavras, 170,
                "MARIA ANGELICA SANTOS",
                "",
                "07/10/2026",
                "DX",
                "R$", "12,00");

        List<Atendimento> atendimentos = LeitorTabelaOcr.extrair(palavras, 2, 1000);

        assertEquals(2, atendimentos.size());
        assertEquals("ANA PAULA SOUZA", atendimentos.get(0).paciente());
        assertEquals("ToraxPA", atendimentos.get(0).exame());
        assertEquals("DX", atendimentos.get(0).convenio());
        assertEquals("25/08/2026", atendimentos.get(0).data());
        assertEquals(2, atendimentos.get(0).pagina());

        assertEquals("MARIA ANGELICA SANTOS", atendimentos.get(1).paciente());
        assertEquals("", atendimentos.get(1).exame());
        assertEquals("DX", atendimentos.get(1).convenio());
        assertEquals("07/10/2026", atendimentos.get(1).data());
    }

    private static void cabecalho(List<PalavraOcr> palavras) {
        palavras.add(new PalavraOcr("UNIT", 40, 20, 30, 20));
        palavras.add(new PalavraOcr("Paciente", 50, 90, 60, 20));
        palavras.add(new PalavraOcr("Exame", 450, 90, 50, 20));
        palavras.add(new PalavraOcr("Data", 650, 90, 40, 20));
        palavras.add(new PalavraOcr("Categoria", 800, 90, 70, 20));
        palavras.add(new PalavraOcr("Valor", 930, 90, 40, 20));
    }

    private static void linha(List<PalavraOcr> palavras, int y, String paciente, String exame,
                              String data, String categoria, String... valor) {
        int x = 50;
        for (String parte : paciente.split(" ")) {
            palavras.add(new PalavraOcr(parte, x, y, parte.length() * 8, 18));
            x += parte.length() * 9;
        }
        if (!exame.isEmpty()) {
            palavras.add(new PalavraOcr(exame, 450, y, exame.length() * 7, 18));
        }
        if (data != null && !data.isEmpty()) {
            palavras.add(new PalavraOcr(data, 650, y, 80, 18));
        }
        palavras.add(new PalavraOcr(categoria, 800, y, 30, 18));
        int xv = 930;
        for (String parte : valor) {
            palavras.add(new PalavraOcr(parte, xv, y, parte.length() * 7, 18));
            xv += 40;
        }
    }
}
