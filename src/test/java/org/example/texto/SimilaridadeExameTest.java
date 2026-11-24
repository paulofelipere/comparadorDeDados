package org.example.texto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimilaridadeExameTest {

    @Test
    void expandeAbreviacoesConhecidas() {
        assertEquals(1.0, SimilaridadeExame.calcular("RX DE TORAX", "RADIOGRAFIA DE TORAX"));
        assertEquals(1.0, SimilaridadeExame.calcular(
                "USG ABDOMEN TOTAL", "ULTRASSONOGRAFIA DE ABDOMEN TOTAL"));
        assertEquals(1.0, SimilaridadeExame.calcular("TC DE CRANIO", "TOMOGRAFIA DE CRANIO"));
        assertEquals(1.0, SimilaridadeExame.calcular("ECG", "ELETROCARDIOGRAMA"));
    }

    @Test
    void aceitaQualificadorExtraQuandoOsDemaisTokensCoincidem() {
        assertTrue(SimilaridadeExame.saoSimilares(
                "RM DE JOELHO", "RESSONANCIA MAGNETICA DE JOELHO"));
        assertTrue(SimilaridadeExame.saoSimilares(
                "HEMOGRAMA COMPLETO 8H", "HEMOGRAMA COMPLETO"));
    }

    @Test
    void ignoraOrdemDasPalavrasEPalavrasDeLigacao() {
        assertEquals(1.0, SimilaridadeExame.calcular(
                "TORAX RADIOGRAFIA", "RADIOGRAFIA DE TORAX"));
        assertTrue(SimilaridadeExame.saoSimilares(
                "HEMOGRAMA COMPLETO", "COMPLETO DE HEMOGRAMA"));
    }

    @Test
    void toleraErrosDeDigitacaoEVariacaoDeGenero() {
        assertTrue(SimilaridadeExame.saoSimilares(
                "HEMOGRAMA COMPLETO", "HEMOGRAMA COMPLETA"));
        assertTrue(SimilaridadeExame.saoSimilares(
                "HEMOGRAMA COMPLETO", "HEMOGRAMA COMPLTO"));
        assertTrue(SimilaridadeExame.saoSimilares(
                "RADIOGRAFIAS DE TORAX", "RADIOGRAFIA DE TORAX"));
    }

    @Test
    void separaExamesComLocalDiferente() {
        assertFalse(SimilaridadeExame.saoSimilares(
                "RADIOGRAFIA DE TORAX", "RADIOGRAFIA DE COLUNA"));
        assertFalse(SimilaridadeExame.saoSimilares(
                "USG DE ABDOMEN TOTAL", "USG DE PELVE"));
    }

    @Test
    void separaExamesComContrasteDiferente() {
        assertFalse(SimilaridadeExame.saoSimilares(
                "TC DE TORAX", "TC DE TORAX COM CONTRASTE"));
        assertFalse(SimilaridadeExame.saoSimilares(
                "RESSONANCIA DE JOELHO", "RESSONANCIA DE JOELHO COM CONTRASTE"));
    }

    @Test
    void separaModalidadesDiferentesEPartesDoNomeCurto() {
        assertFalse(SimilaridadeExame.saoSimilares("RX", "RM"));
        assertFalse(SimilaridadeExame.saoSimilares(
                "TC DE TORAX", "RESSONANCIA DE TORAX"));
        assertFalse(SimilaridadeExame.saoSimilares("HEPATITE A", "HEPATITE B"));
    }

    @Test
    void reconheceGrafiasDiferentesDosSistemasReais() {
        assertEquals(1.0, SimilaridadeExame.calcular(
                "RADIOGRAFIA DE TORAX (PA E PERFIL)", "ToraxPerfil"));
        assertEquals(1.0, SimilaridadeExame.calcular(
                "RADIOGRAFIA DE COLUNA LOMBO-SACRA", "Col LombarAP"));
        assertEquals(1.0, SimilaridadeExame.calcular(
                "RADIOGRAFIA DE COLUNA LOMBO-SACRA", "Col LombosacraPerfil"));
        assertEquals(1.0, SimilaridadeExame.calcular(
                "RADIOGRAFIA DE ARTICULACAO TIBIO-TARSICA ESQUERDO (2 POSICOES)",
                "Tornozelo EPerfil"));
        assertEquals(1.0, SimilaridadeExame.calcular(
                "RADIOGRAFIA DE SELA TURSICA (PA + LATERAL + BRETTON)", "Sela TurcaPerfil"));
        assertEquals(1.0, SimilaridadeExame.calcular(
                "RADIOGRAFIA DE ARTICULACAO COXO-FEMORAL DIREITO", "Coxofemoral D"));
        assertEquals(1.0, SimilaridadeExame.calcular(
                "RADIOGRAFIA DE COLUNA CERVICAL (AP + LATERAL)", "Col CervicalAP"));
    }

    @Test
    void aceitaLadoAusenteEmUmDosArquivos() {
        assertTrue(SimilaridadeExame.saoSimilares(
                "RADIOGRAFIA DE ESCAPULA/OMBRO ( TRES POSICOES )", "Ombro DAP"));
        assertTrue(SimilaridadeExame.saoSimilares(
                "RADIOGRAFIA DE ESCAPULA/OMBRO ( TRES POSICOES )", "Ombro DScapula Y"));
        assertTrue(SimilaridadeExame.saoSimilares(
                "RADIOGRAFIA DE JOELHO (AP + LATERAL) (DIREITO)", "Joelho D 2p"));
        assertTrue(SimilaridadeExame.saoSimilares(
                "RADIOGRAFIA DE COLUNA CERVICAL / DINAMICA", "Cervical"));
        assertTrue(SimilaridadeExame.saoSimilares(
                "RADIOGRAFIA DE COLUNA LOMBO-SACRA (C/ OBLIQUAS)", "Lombar"));
    }

    @Test
    void separaExamesDiferentesDosSistemasReais() {
        assertFalse(SimilaridadeExame.saoSimilares(
                "RADIOGRAFIA DE TORAX (PA)", "Col ToracicaAP"));
        assertFalse(SimilaridadeExame.saoSimilares(
                "RADIOGRAFIA DE OSSOS DA FACE (MN + LATERAL + HIRTZ)", "Seios da FacePA"));
        assertFalse(SimilaridadeExame.saoSimilares(
                "RADIOGRAFIA DE JOELHO (AP + LATERAL) (ESQUERDO)", "Joelho DAP"));
        assertFalse(SimilaridadeExame.saoSimilares(
                "RADIOGRAFIA DE ARTICULACAO SACRO-ILIACA", "Quadril BilateralAP"));
    }

    @Test
    void aceitaGrafiasDeFemur() {
        assertEquals(1.0, SimilaridadeExame.calcular("FEMURAL", "FEMORAL"));
        assertEquals(1.0, SimilaridadeExame.calcular(
                "RADIOGRAFIA DE FEMURAL DIREITO", "Femoral DAP"));
        assertEquals(1.0, SimilaridadeExame.calcular(
                "RADIOGRAFIA DE FEMUR (ESQUERDO)", "Femoral EPerfil"));
        assertTrue(SimilaridadeExame.saoSimilares(
                "RADIOGRAFIA DE COXA (DIREITA)", "Femural DAP"));
    }

    @Test
    void usaOVocabularioExtraidoDoArquivoDeExames() {
        assertTrue(SimilaridadeExame.examesConhecidos().size() >= 90);
        assertTrue(SimilaridadeExame.examesConhecidos().stream()
                .anyMatch(exame -> exame.contains("quirodáctilo")));
        assertTrue(SimilaridadeExame.examesConhecidos().stream()
                .anyMatch(exame -> exame.contains("FRENECTOMIA")));

        assertTrue(SimilaridadeExame.saoSimilares("RX – Mão ou quirodáctilo", "Mao DAP"));
        assertTrue(SimilaridadeExame.saoSimilares("RX – Pé ou pododáctilo", "Pe EAP"));
        assertTrue(SimilaridadeExame.saoSimilares("RX – Adenoides ou cavum", "CAVUM"));
        assertTrue(SimilaridadeExame.saoSimilares("RX – Omoplata ou escápula", "Ombro DAP"));
        assertTrue(SimilaridadeExame.saoSimilares(
                "RX – Articulação tibiotársica (tornozelo)", "Tornozelo EPerfil"));
        assertTrue(SimilaridadeExame.saoSimilares(
                "RX – Articulações sacroilíacas", "RADIOGRAFIA DE ARTICULACAO SACRO-ILIACA"));
        assertTrue(SimilaridadeExame.saoSimilares(
                "RX – Coluna dorso-lombar para escoliose", "Col LombarAP"));
    }

    @Test
    void usaProcedimentosDeOutrasEspecialidades() {
        assertTrue(SimilaridadeExame.saoSimilares(
                "ECG (ELETROCARDIOGRAMA)", "ELETROCARDIOGRAMA DE REPOUSO"));
        assertTrue(SimilaridadeExame.saoSimilares(
                "ELETOCADIOGRAMA", "ELETROCARDIOGRAMA"));
        assertTrue(SimilaridadeExame.saoSimilares(
                "ULTRASSOM DE ABDOMEN TOTAL", "ULTRASSONOGRAFIA DE ABDOME TOTAL"));
        assertTrue(SimilaridadeExame.saoSimilares(
                "TRATAMENTO DE CANAL", "ENDODONTIA"));
        assertTrue(SimilaridadeExame.saoSimilares(
                "EXAME DE BIOIMPEDANCIA", "BIOIMPEDANCIA"));
        assertTrue(SimilaridadeExame.saoSimilares(
                "RX ODONTOLOGICO", "RADIOGRAFIA ODONTOLOGICA"));
        assertTrue(SimilaridadeExame.saoSimilares(
                "AVALIACAO NEUROPSICOLOGICA", "NEUROPSICOLOGICA"));
    }

    @Test
    void separaExamesComHorarioDiferente() {
        assertFalse(SimilaridadeExame.saoSimilares("HEMOGRAMA 8H", "HEMOGRAMA 12H"));
    }
}
