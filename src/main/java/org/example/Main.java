package org.example;

import org.example.gui.JanelaComparador;
import org.example.pdf.ConversorPdfCli;
import org.example.util.LimpezaTemporarios;

import java.awt.GraphicsEnvironment;
import java.util.Arrays;


public class Main {

    public static void main(String[] args) {
        LimpezaTemporarios.limpar();

        if (args.length > 0 && args[0].equals("--converter-pdf")) {
            System.exit(ConversorPdfCli.executar(Arrays.copyOfRange(args, 1, args.length),
                    System.out, System.err));
        }

        boolean abrirInterface = args.length == 0 || Arrays.asList(args).contains("--gui");

        if (abrirInterface) {
            if (GraphicsEnvironment.isHeadless()) {
                System.err.println("A interface gráfica não está disponível neste ambiente.");
                System.err.println("Use o modo console: java -jar leituracsv.jar <arquivo.csv> <arquivo.xlsx>");
                System.exit(2);
            }
            JanelaComparador.abrir(args);
            return;
        }

        int codigo = new Aplicacao(System.out, System.err).executar(args);
        System.exit(codigo);
    }
}
