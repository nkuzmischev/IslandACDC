package com.javarush.island.nkuzmischev.island;

import com.javarush.island.nkuzmischev.model.animal.Animal;
import com.javarush.island.nkuzmischev.model.plant.Plant;

import java.util.ArrayList;
import java.util.List;

public class Location {
    private final Island island;
    private final int x;
    private final int y;
    private final int id;
    private final List<Animal> animals = new ArrayList<>();
    private int plants;
    private int elevation;

    Location(Island island, int x, int y, int width) {
        this.island = island;
        this.x = x;
        this.y = y;
        this.id = x + y * width;
    }

    public synchronized boolean tryAdd(Animal animal) {
        if (animal == null || !animal.isAlive()) {
            return false;
        }
        if (countOf(animal.getClass()) >= animal.getMaxPerCell()) {
            return false;
        }
        animals.add(animal);
        animal.setLocation(this);
        return true;
    }

    public synchronized void remove(Animal animal) {
        animals.remove(animal);
        if (animal.getLocation() == this) {
            animal.setLocation(null);
        }
    }

    public synchronized void clear() {
        for (Animal animal : animals) {
            if (animal.getLocation() == this) {
                animal.setLocation(null);
            }
        }
        animals.clear();
        plants = 0;
    }

    public void transfer(Animal animal, Location destination) {
        if (destination == null || destination == this) {
            return;
        }
        Location first = id < destination.id ? this : destination;
        Location second = first == this ? destination : this;
        synchronized (first) {
            synchronized (second) {
                if (!animal.isAlive() || animal.getLocation() != this) {
                    return;
                }
                if (destination.countOf(animal.getClass()) >= animal.getMaxPerCell()) {
                    return;
                }
                animals.remove(animal);
                destination.animals.add(animal);
                animal.setLocation(destination);
            }
        }
    }

    public synchronized List<Animal> snapshot() {
        return new ArrayList<>(animals);
    }

    public synchronized int count(Class<?> type) {
        return countOf(type);
    }

    public int getElevation() {
        return elevation;
    }

    void setElevation(int elevation) {
        this.elevation = Math.max(0, Math.min(100, elevation));
    }

    public synchronized int getPlants() {
        return plants;
    }

    public synchronized void setPlants(int plants) {
        this.plants = Math.max(0, Math.min(Plant.MAX_PER_CELL, plants));
    }

    public synchronized int consumePlants(int amount) {
        if (amount <= 0 || plants <= 0) {
            return 0;
        }
        int eaten = Math.min(plants, amount);
        plants -= eaten;
        return eaten;
    }

    public synchronized void growPlants(int amount) {
        if (amount <= 0) {
            return;
        }
        plants = Math.min(Plant.MAX_PER_CELL, plants + amount);
    }

    public Island getIsland() {
        return island;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    private int countOf(Class<?> type) {
        int count = 0;
        for (Animal animal : animals) {
            if (animal.isAlive() && animal.getClass() == type) {
                count++;
            }
        }
        return count;
    }
}
