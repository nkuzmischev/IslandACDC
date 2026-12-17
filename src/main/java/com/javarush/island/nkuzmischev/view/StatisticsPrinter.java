package com.javarush.island.nkuzmischev.view;

import com.javarush.island.nkuzmischev.config.SimulationSettings;
import com.javarush.island.nkuzmischev.island.Island;
import com.javarush.island.nkuzmischev.island.Location;
import com.javarush.island.nkuzmischev.model.animal.Animal;
import com.javarush.island.nkuzmischev.model.animal.Predator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StatisticsPrinter {
    private static final String CYAN = "\u001B[36m";
    private static final String RESET = "\u001B[0m";

    private final List<Label> labels = new ArrayList<>();

    public StatisticsPrinter() {
        for (SimulationSettings.Spawn spawn : SimulationSettings.spawns()) {
            Animal sample = spawn.factory().get();
            labels.add(new Label(sample.getClass(), sample.getIcon(), sample.getName(), sample.getSymbol(), sample instanceof Predator));
        }
    }

    public int print(Island island, int day) {
        Map<Class<?>, Integer> counts = new HashMap<>();
        int animals = 0;
        long plants = 0;
        for (int x = 0; x < island.getWidth(); x++) {
            for (int y = 0; y < island.getHeight(); y++) {
                Location location = island.get(x, y);
                plants += location.getPlants();
                for (Animal animal : location.snapshot()) {
                    if (!animal.isAlive()) {
                        continue;
                    }
                    counts.merge(animal.getClass(), 1, Integer::sum);
                    animals++;
                }
            }
        }

        System.out.print("\u001B[H\u001B[2J");
        System.out.flush();
        if (day == 0) {
            System.out.println("Остров " + island.getWidth() + "x" + island.getHeight()
                    + ". За день животные перемещаются, едят, голодают и размножаются, затем растут растения.");
            printLegend();
        }
        System.out.println(CYAN + "День " + day + ". Животных: " + animals + ". Растений: " + plants + "." + RESET);
        for (Label label : labels) {
            int count = counts.getOrDefault(label.type, 0);
            System.out.printf("%s %-12s %6d%n", label.icon, label.name, count);
        }
        System.out.printf("%s %-12s %6d%n", "🌿", "Растения", plants);
        if (SimulationSettings.printMap) {
            printMap(island);
        }
        System.out.println();
        return animals;
    }

    private void printLegend() {
        StringBuilder legend = new StringBuilder("Карта: ");
        for (Label label : labels) {
            legend.append(label.symbol).append(' ').append(label.name).append(", ");
        }
        legend.append(". растения");
        System.out.println(legend);
    }

    private void printMap(Island island) {
        StringBuilder map = new StringBuilder();
        for (int y = 0; y < island.getHeight(); y++) {
            map.append(String.format("%02d ", y));
            for (int x = 0; x < island.getWidth(); x++) {
                map.append(symbolAt(island.get(x, y)));
            }
            map.append(System.lineSeparator());
        }
        System.out.print(map);
    }

    private String symbolAt(Location location) {
        Map<Class<?>, Integer> counts = new HashMap<>();
        Map<Class<?>, Animal> sample = new HashMap<>();
        for (Animal animal : location.snapshot()) {
            if (!animal.isAlive()) {
                continue;
            }
            counts.merge(animal.getClass(), 1, Integer::sum);
            sample.putIfAbsent(animal.getClass(), animal);
        }
        Animal shown = null;
        int shownCount = -1;
        boolean shownPredator = false;
        for (Label label : labels) {
            Integer count = counts.get(label.type);
            if (count == null) {
                continue;
            }
            boolean predator = label.predator;
            if (shown == null
                    || (predator && !shownPredator)
                    || (predator == shownPredator && count > shownCount)) {
                shown = sample.get(label.type);
                shownCount = count;
                shownPredator = predator;
            }
        }
        if (shown != null) {
            return shown.getSymbol();
        }
        return location.getPlants() > 0 ? "." : " ";
    }

    private record Label(Class<?> type, String icon, String name, String symbol, boolean predator) {
    }
}
