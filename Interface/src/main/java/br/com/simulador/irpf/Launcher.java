package br.com.simulador.irpf;

import javafx.application.Application;

import java.util.Arrays;

/**
 * Ponto de entrada único: abre a interface em HTML por padrão,
 * a interface JavaFX antiga com --classico ou o modo terminal com --console.
 */
public class Launcher {
    public static void main(String[] args) {
        if (Arrays.asList(args).contains("--console")) {
            ConsoleApp.executar();
        } else if (Arrays.asList(args).contains("--classico")) {
            Application.launch(SimuladorApplication.class, args);
        } else {
            Application.launch(SimuladorWebApplication.class, args);
        }
    }
}
