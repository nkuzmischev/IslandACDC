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
        System.out.println(CYAN + "День " + day + ". " + weatherTitle() + ". Остров " + island.getWidth() + "x" + island.getHeight()
                + ". Животных: " + animals + ". Растений: " + plants + "." + RESET);
        printLegend();
        for (Label label : labels) {
            int count = counts.getOrDefault(label.type, 0);
            System.out.printf("%s %s%s%s %-12s %6d%n", label.icon, foreground(label.symbol), label.symbol, RESET, label.name, count);
        }
        System.out.printf("%s %-12s %6d%n", "🌿", "Растения", plants);
        if (SimulationSettings.printMap) {
            printMap(island);
        }
        System.out.println();
        return animals;
    }

    private String weatherTitle() {
        return switch (SimulationSettings.weather) {
            case "drought" -> "Засуха";
            case "flood" -> "Наводнение";
            default -> "Ясно";
        };
    }

    private void printLegend() {
        System.out.print("На клетке: ");
        for (Label label : labels) {
            System.out.print(foreground(label.symbol) + label.symbol + RESET + " " + label.name + "  ");
        }
        System.out.println();
        System.out.println("Фон клетки — растения в этой точке: чем ярче зелёный, тем их больше. * — растения без животных.");
    }

    private void printMap(Island island) {
        StringBuilder map = new StringBuilder();
        map.append("   ");
        for (int x = 0; x < island.getWidth(); x++) {
            map.append(x % 10 == 0 ? Integer.toString(x / 10) : " ");
        }
        map.append(System.lineSeparator());
        map.append("   ");
        for (int x = 0; x < island.getWidth(); x++) {
            map.append(x % 10);
        }
        map.append(System.lineSeparator());
        for (int y = 0; y < island.getHeight(); y++) {
            map.append(String.format("%02d ", y));
            for (int x = 0; x < island.getWidth(); x++) {
                map.append(cellAt(island.get(x, y)));
            }
            map.append(RESET);
            map.append(System.lineSeparator());
        }
        System.out.print(map);
    }

    private String cellAt(Location location) {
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
        int plants = location.getPlants();
        String ground = plantBackground(plants);
        if (shown != null) {
            return ground + foreground(shown.getSymbol()) + shown.getSymbol();
        }
        if (plants > 0) {
            String sprout = plants >= 140 ? "\u001B[30m" : "\u001B[92m";
            return ground + sprout + "*";
        }
        return ground + " ";
    }

    private static String plantBackground(int plants) {
        if (plants <= 0) {
            return "\u001B[40m";
        }
        if (plants < 40) {
            return "\u001B[48;5;22m";
        }
        if (plants < 90) {
            return "\u001B[48;5;28m";
        }
        if (plants < 140) {
            return "\u001B[48;5;34m";
        }
        return "\u001B[48;5;46m";
    }

    private static String foreground(String symbol) {
        return switch (symbol) {
            case "W" -> "\u001B[97m";
            case "S" -> "\u001B[92m";
            case "F" -> "\u001B[38;5;208m";
            case "B" -> "\u001B[38;5;180m";
            case "E" -> "\u001B[93m";
            case "H" -> "\u001B[38;5;223m";
            case "N" -> "\u001B[38;5;215m";
            case "R" -> "\u001B[97m";
            case "M" -> "\u001B[96m";
            case "G" -> "\u001B[38;5;229m";
            case "V" -> "\u001B[37m";
            case "P" -> "\u001B[38;5;210m";
            case "Y" -> "\u001B[38;5;172m";
            case "D" -> "\u001B[36m";
            case "C" -> "\u001B[32m";
            default -> "\u001B[97m";
        };
    }

    private record Label(Class<?> type, String icon, String name, String symbol, boolean predator) {
    }
}
