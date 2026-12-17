package com.javarush.island.nkuzmischev;

import com.javarush.island.nkuzmischev.island.Simulation;
import com.javarush.island.nkuzmischev.view.IslandServer;

import java.awt.Desktop;
import java.io.PrintStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;

public class Main {
    public static void main(String[] args) throws Exception {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        Simulation simulation = new Simulation();
        simulation.populate();
        boolean console = false;
        for (String arg : args) {
            if ("console".equalsIgnoreCase(arg)) {
                console = true;
                break;
            }
        }
        if (console) {
            simulation.start();
            return;
        }
        simulation.ensureWorkers();
        IslandServer server = new IslandServer(simulation);
        server.start();
        URI uri = server.uri();
        System.out.println("Остров открыт: " + uri);
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(uri);
            }
        } catch (RuntimeException | java.io.IOException exception) {
            System.out.println("Откройте этот адрес в браузере.");
        }
        Thread.currentThread().join();
    }
}
