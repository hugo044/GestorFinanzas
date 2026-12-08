package com.financetracker;

import javafx.application.Application;

/** Punto de entrada separado de {@link App}: la clase principal no puede extender Application sin módulos. */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        Application.launch(App.class, args);
    }
}
