package com.javarush.island.nkuzmischev.island;

import com.javarush.island.nkuzmischev.model.animal.Animal;

import java.util.ArrayList;
import java.util.List;

public class Island {
    private final int width;
    private final int height;
    private final Location[][] locations;

    public Island(int width, int height) {
        this.width = width;
        this.height = height;
        this.locations = new Location[width][height];
            for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                locations[x][y] = new Location(this, x, y, width);
            }
        }
        sculpt();
    }

    private void sculpt() {
        double maxX = Math.max(1, width - 1);
        double maxY = Math.max(1, height - 1);
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                double nx = x / maxX;
                double ny = y / maxY;
                double edge = Math.min(Math.min(nx, 1 - nx), Math.min(ny, 1 - ny));
                double shore = Math.min(1, edge * 5.5);
                double hills = wave(x * 0.31) * 0.5
                        + wave(y * 0.47 + x * 0.08) * 0.3
                        + wave((x + y * 1.7) * 0.12) * 0.2;
                int elevation = (int) Math.round(4 + shore * (20 + hills * 76));
                locations[x][y].setElevation(elevation);
            }
        }
    }

    private static double wave(double value) {
        return Math.sin(value) * 0.5 + 0.5;
    }

    public Location get(int x, int y) {
        return locations[x][y];
    }

    public Location neighbor(Location from, Direction direction) {
        int x = from.getX() + direction.dx;
        int y = from.getY() + direction.dy;
        if (x < 0 || y < 0 || x >= width || y >= height) {
            return null;
        }
        return locations[x][y];
    }

    public List<Animal> snapshotAnimals() {
        List<Animal> animals = new ArrayList<>();
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                animals.addAll(locations[x][y].snapshot());
            }
        }
        return animals;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }
}
