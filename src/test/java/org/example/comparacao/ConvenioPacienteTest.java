package org.example.comparacao;

import org.example.modelo.FonteNomes;
import org.example.modelo.RegistroNome;
import org.example.modelo.TipoArquivo;
import org.example.texto.NormalizadorNome;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConvenioPacienteTest {

    @Test
    void comparaConveniosDosPacientesPresentesNosDoisArquivos() {
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "SUS"},
                new String[]{"Bruno Lima", "RX TORAX", "DX"});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "SUS CONTRATO"},
                new String[]{"Bruno Lima", "RX TORAX", "SUS"});

        ResultadoComparacao resultado = new ComparadorNomes(0.88, true)
                .comparar(primeiro, segundo);
        List<ConvenioPaciente> convenios = ConvenioPaciente.comparar(resultado);

        assertEquals(2, convenios.size());
        ConvenioPaciente ana = convenios.stream()
                .filter(item -> "Ana Paula".equals(item.nome()))
                .findFirst()
                .orElseThrow();
        assertFalse(ana.diferentes());
        assertEquals("HEMOGRAMA", ana.exames1Texto());
        assertEquals("SUS", ana.convenios1Texto());
        assertEquals("HEMOGRAMA", ana.exames2Texto());
        assertEquals("SUS CONTRATO", ana.convenios2Texto());

        ConvenioPaciente bruno = convenios.stream()
                .filter(item -> "Bruno Lima".equals(item.nome()))
                .findFirst()
                .orElseThrow();
        assertTrue(bruno.diferentes());
        assertEquals("RX TORAX", bruno.exames1Texto());
        assertEquals("DX", bruno.convenios1Texto());
        assertEquals("RX TORAX", bruno.exames2Texto());
        assertEquals("SUS", bruno.convenios2Texto());
    }

    @Test
    void trataConjuntosEquivalentesIndependentementeDaOrdemECaixa() {
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "São Lucas"},
                new String[]{"Ana Paula", "RX TORAX", "DX"});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "DX"},
                new String[]{"Ana Paula", "RX TORAX", "SAO LUCAS"});

        ConvenioPaciente convenio = ConvenioPaciente.comparar(
                new ComparadorNomes(0.88, true).comparar(primeiro, segundo)).get(0);

        assertFalse(convenio.diferentes());
    }

    @Test
    void incluiPacientesExclusivosEPacientesSemConvenio() {
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "SUS"},
                new String[]{"Bruno Lima", "RX TORAX", ""},
                new String[]{"Carla Souza", "MAMOGRAFIA", "DX"},
                new String[]{"Carla Souza", "USG", "SUS"});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "SUS"},
                new String[]{"Renata Cardoso", "TC", "UNIMED"},
                new String[]{"Diego Alves", "RX", ""});

        List<ConvenioPaciente> convenios = ConvenioPaciente.comparar(
                new ComparadorNomes(0.88, true).comparar(primeiro, segundo));

        assertEquals(List.of("Ana Paula", "Bruno Lima", "Carla Souza",
                        "Diego Alves", "Renata Cardoso"),
                convenios.stream().map(ConvenioPaciente::nome).toList());

        ConvenioPaciente bruno = buscar(convenios, "Bruno Lima");
        assertTrue(bruno.diferentes());
        assertEquals("RX TORAX", bruno.exames1Texto());
        assertEquals("—", bruno.convenios1Texto());
        assertEquals("—", bruno.exames2Texto());
        assertEquals("—", bruno.convenios2Texto());

        ConvenioPaciente carla = buscar(convenios, "Carla Souza");
        assertTrue(carla.diferentes());
        assertEquals("MAMOGRAFIA; USG", carla.exames1Texto());
        assertEquals("DX; SUS", carla.convenios1Texto());
        assertEquals("—", carla.exames2Texto());
        assertEquals("—", carla.convenios2Texto());

        ConvenioPaciente diego = buscar(convenios, "Diego Alves");
        assertTrue(diego.diferentes());
        assertEquals("—", diego.exames1Texto());
        assertEquals("—", diego.convenios1Texto());
        assertEquals("RX", diego.exames2Texto());
        assertEquals("—", diego.convenios2Texto());

        ConvenioPaciente renata = buscar(convenios, "Renata Cardoso");
        assertTrue(renata.diferentes());
        assertEquals("—", renata.exames1Texto());
        assertEquals("—", renata.convenios1Texto());
        assertEquals("TC", renata.exames2Texto());
        assertEquals("UNIMED", renata.convenios2Texto());
    }

    private static ConvenioPaciente buscar(List<ConvenioPaciente> convenios, String nome) {
        return convenios.stream()
                .filter(item -> nome.equals(item.nome()))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void naoGeraLinhasQuandoUmDosArquivosNaoTemConvenios() {
        FonteNomes primeiro = fonte("a.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", ""});
        FonteNomes segundo = fonte("b.csv",
                new String[]{"Ana Paula", "HEMOGRAMA", "SUS"});

        ResultadoComparacao resultado = new ComparadorNomes(0.88, true)
                .comparar(primeiro, segundo);

        assertFalse(resultado.conveniosComparaveis());
        assertTrue(ConvenioPaciente.comparar(resultado).isEmpty());
    }

    private static FonteNomes fonte(String arquivo, String[]... dados) {
        Path caminho = Path.of(arquivo);
        List<RegistroNome> registros = new ArrayList<>();
        int linha = 2;
        for (String[] dado : dados) {
            registros.add(new RegistroNome(dado[0], NormalizadorNome.normalizar(dado[0]),
                    linha++, dado[1], dado[2], ""));
        }
        return new FonteNomes(caminho, TipoArquivo.CSV, null, "", "coluna 1", registros);
    }
}
