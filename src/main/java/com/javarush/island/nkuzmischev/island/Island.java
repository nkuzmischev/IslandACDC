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
