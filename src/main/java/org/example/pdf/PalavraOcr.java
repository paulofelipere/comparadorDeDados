package org.example.pdf;

/**
 * Palavra reconhecida por OCR, com sua posição na imagem.
 */
public record PalavraOcr(String texto, int x, int y, int largura, int altura) {

    public int centroY() {
        return y + altura / 2;
    }

    public int centroX() {
        return x + largura / 2;
    }
}
