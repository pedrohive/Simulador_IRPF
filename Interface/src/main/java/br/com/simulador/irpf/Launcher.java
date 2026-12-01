package br.com.simulador.irpf;

import javafx.application.Application;

import java.util.Arrays;

/**
 * Ponto de entrada único: abre a interface em HTML por padrão
 * ou o modo terminal com --console.
 */
public class Launcher {
    public static void main(String[] args) {
        if (Arrays.asList(args).contains("--console")) {
            ConsoleApp.executar();
        } else {
            Application.launch(SimuladorWebApplication.class, args);
        }
    }
}
