package com.javarush.island.nkuzmischev.model.animal;

import com.javarush.island.nkuzmischev.config.SimulationSettings;
import com.javarush.island.nkuzmischev.island.Direction;
import com.javarush.island.nkuzmischev.island.Location;
import com.javarush.island.nkuzmischev.model.plant.Plant;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public abstract class Animal {
    private final double weight;
    private final int maxPerCell;
    private final int speed;
    private final double foodRequired;
    private final String name;
    private final String symbol;
    private final String icon;

    private double satiety;
    private boolean alive = true;
    private Location location;
    private Location destination;

    protected Animal(double weight, int maxPerCell, int speed, double foodRequired,
                     String name, String symbol, String icon) {
        this.weight = weight;
        this.maxPerCell = maxPerCell;
        this.speed = speed;
        this.foodRequired = foodRequired;
        this.name = name;
        this.symbol = symbol;
        this.icon = icon;
        this.satiety = foodRequired * SimulationSettings.initialSatietyFraction;
    }

    public abstract void eat();

    public abstract Animal spawn();

    public boolean isReadyToBreed() {
        return alive && (foodRequired <= 0
                || satiety >= foodRequired * SimulationSettings.reproduceMinSatietyFraction);
    }

    public void reproduce() {
        if (!isReadyToBreed() || location == null) {
            return;
        }
        int mates = location.count(getClass());
        if (mates < 2) {
            return;
        }
        if (ThreadLocalRandom.current().nextInt(100) >= SimulationSettings.reproduceChancePercent) {
            return;
        }
        int room = maxPerCell - mates;
        int children = Math.min(SimulationSettings.offspringPerPair, room);
        for (int i = 0; i < children; i++) {
            if (!location.tryAdd(spawn())) {
                break;
            }
        }
    }

    public Direction chooseDirection() {
        Direction[] directions = Direction.values();
        return directions[ThreadLocalRandom.current().nextInt(directions.length)];
    }

    public void chooseMove() {
        destination = null;
        if (!alive || speed <= 0 || location == null) {
            return;
        }
        if (!isHungry()) {
            if (ThreadLocalRandom.current().nextInt(100) < 25) {
                wander();
            }
            return;
        }
        Direction bestDirection = null;
        int bestDistance = 0;
        double bestScore = foodScore(location);
        for (Direction direction : Direction.values()) {
            Location cursor = location;
            for (int step = 1; step <= speed; step++) {
                Location next = cursor.getIsland().neighbor(cursor, direction);
                if (next == null) {
                    break;
                }
                cursor = next;
                double score = foodScore(next);
                if (score > bestScore) {
                    bestScore = score;
                    bestDirection = direction;
                    bestDistance = step;
                }
            }
        }
        if (bestDirection == null) {
            wander();
            return;
        }
        Location cursor = location;
        for (int step = 0; step < bestDistance; step++) {
            Location next = cursor.getIsland().neighbor(cursor, bestDirection);
            if (next == null) {
                break;
            }
            cursor = next;
        }
        if (cursor != location) {
            destination = cursor;
        }
    }

    public void completeMove() {
        Location target = destination;
        destination = null;
        Location from = location;
        if (target == null || target == from || !alive || from == null) {
            return;
        }
        from.transfer(this, target);
    }

    public void starve() {
        if (!alive || foodRequired <= 0) {
            return;
        }
        satiety -= foodRequired * SimulationSettings.hungerFraction;
        if (satiety <= 0) {
            die();
        }
    }

    public void die() {
        if (!alive) {
            return;
        }
        alive = false;
        Location current = location;
        if (current != null) {
            current.remove(this);
        }
    }

    protected void eatAnimals() {
        if (!alive || !isHungry() || location == null) {
            return;
        }
        List<Animal> neighbors = location.snapshot();
        Collections.shuffle(neighbors, ThreadLocalRandom.current());
        for (Animal prey : neighbors) {
            if (!alive || !isHungry()) {
                return;
            }
            if (prey == this || !prey.isAlive()) {
                continue;
            }
            int chance = chanceToCatch(prey);
            if (chance <= 0) {
                continue;
            }
            if (ThreadLocalRandom.current().nextInt(100) >= chance) {
                continue;
            }
            double gain = Math.min(foodRequired - satiety, prey.getWeight());
            prey.die();
            increaseSatiety(gain);
        }
    }

    protected boolean eatsPlants() {
        return false;
    }

    protected int chanceToEat(Class<? extends Animal> type) {
        return 0;
    }

    protected boolean isHungry() {
        return foodRequired > 0 && satiety < foodRequired * SimulationSettings.huntSatietyFraction;
    }

    protected void eatPlants() {
        if (!alive || isFull() || location == null || foodRequired <= 0) {
            return;
        }
        double missing = foodRequired - satiety;
        int needed = (int) Math.ceil(missing / Plant.WEIGHT);
        if (needed <= 0) {
            return;
        }
        int eaten = location.consumePlants(needed);
        increaseSatiety(eaten * Plant.WEIGHT);
    }

    protected void increaseSatiety(double amount) {
        if (foodRequired <= 0 || amount <= 0) {
            return;
        }
        satiety = Math.min(foodRequired, satiety + amount);
    }

    protected boolean isFull() {
        return foodRequired > 0 && satiety >= foodRequired - 1e-9;
    }

    public double getWeight() {
        return weight;
    }

    public int getMaxPerCell() {
        return maxPerCell;
    }

    public int getSpeed() {
        return speed;
    }

    public String getName() {
        return name;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getIcon() {
        return icon;
    }

    public boolean isAlive() {
        return alive;
    }

    public Location getLocation() {
        return location;
    }

    public void setLocation(Location location) {
        this.location = location;
    }

    private void wander() {
        Direction direction = chooseDirection();
        int steps = ThreadLocalRandom.current().nextInt(speed) + 1;
        Location cursor = location;
        for (int step = 0; step < steps; step++) {
            Location next = cursor.getIsland().neighbor(cursor, direction);
            if (next == null) {
                break;
            }
            cursor = next;
        }
        if (cursor != location) {
            destination = cursor;
        }
    }

    private double foodScore(Location cell) {
        double score = 0;
        if (eatsPlants()) {
            score += cell.getPlants();
        }
        for (Animal animal : cell.snapshot()) {
            if (animal != this && animal.isAlive() && chanceToEat(animal.getClass()) > 0) {
                score += chanceToEat(animal.getClass());
            }
        }
        return score;
    }

    private int chanceToCatch(Animal prey) {
        int chance = chanceToEat(prey.getClass());
        int preySpeed = prey.getSpeed();
        if (chance <= 0 || preySpeed <= speed) {
            return chance;
        }
        if (speed <= 0) {
            return 0;
        }
        return chance * speed / preySpeed;
    }
}
