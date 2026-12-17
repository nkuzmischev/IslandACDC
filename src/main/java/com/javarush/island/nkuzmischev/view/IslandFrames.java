package com.javarush.island.nkuzmischev.view;

import com.javarush.island.nkuzmischev.config.SimulationSettings;
import com.javarush.island.nkuzmischev.island.Island;
import com.javarush.island.nkuzmischev.island.Location;
import com.javarush.island.nkuzmischev.model.animal.Animal;
import com.javarush.island.nkuzmischev.model.animal.Predator;
import com.javarush.island.nkuzmischev.model.plant.Plant;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class IslandFrames {
    private static final List<Kind> KINDS = kinds();

    private IslandFrames() {
    }

    public record Move(String symbol, int fromX, int fromY, int toX, int toY) {
    }

    public record Mark(String symbol, int x, int y) {
    }

    public static String json(Island island, int day, boolean stopped, String message,
                              Map<Move, Integer> moves, Map<Mark, Integer> born, Map<Mark, Integer> died) {
        int width = island.getWidth();
        int height = island.getHeight();
        int species = KINDS.size();
        int[][] census = new int[width * height][species];
        int[] totals = new int[species];
        int animals = 0;
        long plantTotal = 0;
        int[] plants = new int[width * height];
        int[] elevation = new int[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Location location = island.get(x, y);
                int index = x + y * width;
                plants[index] = location.getPlants();
                elevation[index] = location.getElevation();
                plantTotal += plants[index];
                for (Animal animal : location.snapshot()) {
                    if (!animal.isAlive()) {
                        continue;
                    }
                    int kind = kindIndex(animal.getSymbol());
                    if (kind < 0) {
                        continue;
                    }
                    census[index][kind]++;
                    totals[kind]++;
                    animals++;
                }
            }
        }

        StringBuilder json = new StringBuilder(width * height * 4);
        json.append('{');
        json.append("\"day\":").append(day);
        json.append(",\"maxDay\":").append(SimulationSettings.maxDays);
        json.append(",\"width\":").append(width);
        json.append(",\"height\":").append(height);
        json.append(",\"plantMax\":").append(Plant.MAX_PER_CELL);
        json.append(",\"animals\":").append(animals);
        json.append(",\"plantTotal\":").append(plantTotal);
        json.append(",\"stopped\":").append(stopped);
        json.append(",\"message\":").append(quote(message == null ? "" : message));
        json.append(",\"weather\":").append(quote(SimulationSettings.weather));
        json.append(",\"weatherName\":").append(quote(weatherTitle()));
        json.append(",\"waterline\":").append(SimulationSettings.waterline);
        json.append(",\"species\":[");
        for (int i = 0; i < species; i++) {
            Kind kind = KINDS.get(i);
            if (i > 0) {
                json.append(',');
            }
            json.append("{\"symbol\":").append(quote(kind.symbol));
            json.append(",\"name\":").append(quote(kind.name));
            json.append(",\"icon\":").append(quote(kind.icon));
            json.append(",\"predator\":").append(kind.predator);
            json.append(",\"count\":").append(totals[i]);
            json.append('}');
        }
        json.append("],\"plants\":[");
        for (int i = 0; i < plants.length; i++) {
            if (i > 0) {
                json.append(',');
            }
            json.append(plants[i]);
        }
        json.append("],\"elevation\":[");
        for (int i = 0; i < elevation.length; i++) {
            if (i > 0) {
                json.append(',');
            }
            json.append(elevation[i]);
        }
        json.append("],\"census\":[");
        for (int i = 0; i < census.length; i++) {
            if (i > 0) {
                json.append(',');
            }
            json.append(quote(compact(census[i])));
        }
        json.append("],\"moves\":");
        appendMoves(json, moves);
        json.append(",\"born\":");
        appendMarks(json, born);
        json.append(",\"died\":");
        appendMarks(json, died);
        json.append('}');
        return json.toString();
    }

    private static void appendMoves(StringBuilder json, Map<Move, Integer> moves) {
        json.append('[');
        boolean first = true;
        if (moves != null) {
            for (Map.Entry<Move, Integer> entry : moves.entrySet()) {
                if (!first) {
                    json.append(',');
                }
                first = false;
                Move move = entry.getKey();
                json.append("{\"symbol\":").append(quote(move.symbol));
                json.append(",\"fromX\":").append(move.fromX);
                json.append(",\"fromY\":").append(move.fromY);
                json.append(",\"toX\":").append(move.toX);
                json.append(",\"toY\":").append(move.toY);
                json.append(",\"n\":").append(entry.getValue());
                json.append('}');
            }
        }
        json.append(']');
    }

    private static void appendMarks(StringBuilder json, Map<Mark, Integer> marks) {
        json.append('[');
        boolean first = true;
        if (marks != null) {
            for (Map.Entry<Mark, Integer> entry : marks.entrySet()) {
                if (!first) {
                    json.append(',');
                }
                first = false;
                Mark mark = entry.getKey();
                json.append("{\"symbol\":").append(quote(mark.symbol));
                json.append(",\"x\":").append(mark.x);
                json.append(",\"y\":").append(mark.y);
                json.append(",\"n\":").append(entry.getValue());
                json.append('}');
            }
        }
        json.append(']');
    }

    private static String weatherTitle() {
        return switch (SimulationSettings.weather) {
            case "drought" -> "Засуха";
            case "flood" -> "Наводнение";
            default -> "Ясно";
        };
    }

    private static String compact(int[] counts) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] <= 0) {
                continue;
            }
            text.append(KINDS.get(i).symbol).append(counts[i]);
        }
        return text.toString();
    }

    private static int kindIndex(String symbol) {
        for (int i = 0; i < KINDS.size(); i++) {
            if (KINDS.get(i).symbol.equals(symbol)) {
                return i;
            }
        }
        return -1;
    }

    private static List<Kind> kinds() {
        List<Kind> list = new ArrayList<>();
        for (SimulationSettings.Spawn spawn : SimulationSettings.spawns()) {
            Animal sample = spawn.factory().get();
            list.add(new Kind(sample.getSymbol(), sample.getName(), sample.getIcon(), sample instanceof Predator));
        }
        return List.copyOf(list);
    }

    private static String quote(String value) {
        StringBuilder builder = new StringBuilder(value.length() + 2);
        builder.append('"');
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            switch (c) {
                case '"' -> builder.append("\\\"");
                case '\\' -> builder.append("\\\\");
                case '\n' -> builder.append("\\n");
                case '\r' -> builder.append("\\r");
                default -> {
                    if (c < 0x20) {
                        builder.append(String.format("\\u%04x", (int) c));
                    } else {
                        builder.append(c);
                    }
                }
            }
        }
        builder.append('"');
        return builder.toString();
    }

    private record Kind(String symbol, String name, String icon, boolean predator) {
    }
}
