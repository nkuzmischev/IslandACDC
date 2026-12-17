package com.javarush.island.nkuzmischev.model.animal;

import com.javarush.island.nkuzmischev.config.SimulationSettings;
import com.javarush.island.nkuzmischev.island.Direction;
import com.javarush.island.nkuzmischev.island.Location;
import com.javarush.island.nkuzmischev.model.plant.Plant;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

public abstract class Animal {
    private final double weight;
    private final int maxPerCell;
    private final int speed;
    private final double foodRequired;
    private final String name;
    private final String symbol;
    private final String icon;
    private static final AtomicInteger NEXT_ID = new AtomicInteger();
    private final int id = NEXT_ID.incrementAndGet();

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
        int chance = SimulationSettings.reproduceChancePercent;
        if (!eatsPlants() && foodScore(location) > 0) {
            chance = Math.max(chance, SimulationSettings.predatorReproduceChancePercent);
        }
        if (ThreadLocalRandom.current().nextInt(100) >= chance) {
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
        if (mustLeaveWater()) {
            climbOut();
            return;
        }
        if (eatsPlants()) {
            chooseNearbyFood();
            return;
        }
        if (isHungry()) {
            Location food = nearestFood();
            if (food != null) {
                stepToward(food);
            } else if (foodScore(location) == 0) {
                wander();
            }
            return;
        }
        if (isReadyToBreed() && location.count(getClass()) < 2) {
            Location mate = nearestMate();
            if (mate != null) {
                stepToward(mate);
                return;
            }
        }
        if (ThreadLocalRandom.current().nextInt(100) < 25) {
            wander();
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
            if (!alive || isFull()) {
                return;
            }
            if (prey == this || !prey.isAlive()) {
                continue;
            }
            int chance = chanceToCatch(prey);
            if (chance <= 0 || ThreadLocalRandom.current().nextInt(100) >= chance) {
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

    public int getId() {
        return id;
    }

    public boolean isAlive() {
        return alive;
    }

    public boolean swims() {
        return false;
    }

    public Location getLocation() {
        return location;
    }

    public void setLocation(Location location) {
        this.location = location;
    }

    private void chooseNearbyFood() {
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

    private Location nearestFood() {
        double here = foodScore(location);
        Location best = null;
        double bestScore = here;
        int bestDistance = Integer.MAX_VALUE;
        int radius = searchRadius();
        int x0 = location.getX();
        int y0 = location.getY();
        var island = location.getIsland();
        for (int dy = -radius; dy <= radius; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                int distance = Math.abs(dx) + Math.abs(dy);
                if (distance == 0 || distance > radius) {
                    continue;
                }
                int x = x0 + dx;
                int y = y0 + dy;
                if (x < 0 || y < 0 || x >= island.getWidth() || y >= island.getHeight()) {
                    continue;
                }
                Location cell = island.get(x, y);
                double score = foodScore(cell);
                if (score > bestScore || (best != null && score == bestScore && distance < bestDistance)) {
                    bestScore = score;
                    bestDistance = distance;
                    best = cell;
                }
            }
        }
        return best;
    }

    private int searchRadius() {
        int limit = SimulationSettings.foodSearchRadius;
        double loss = foodRequired * SimulationSettings.hungerFraction;
        if (loss <= 1e-9 || speed <= 0) {
            return limit;
        }
        int days = (int) Math.ceil(satiety / loss);
        if (days < 1) {
            days = 1;
        }
        return Math.min(limit, speed * days);
    }

    private Location nearestMate() {
        Location best = null;
        int bestDistance = Integer.MAX_VALUE;
        int radius = SimulationSettings.foodSearchRadius;
        int x0 = location.getX();
        int y0 = location.getY();
        var island = location.getIsland();
        Class<?> type = getClass();
        for (int dy = -radius; dy <= radius; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                int distance = Math.abs(dx) + Math.abs(dy);
                if (distance == 0 || distance > radius) {
                    continue;
                }
                int x = x0 + dx;
                int y = y0 + dy;
                if (x < 0 || y < 0 || x >= island.getWidth() || y >= island.getHeight()) {
                    continue;
                }
                Location cell = island.get(x, y);
                if (cell.count(type) > 0 && distance < bestDistance) {
                    bestDistance = distance;
                    best = cell;
                }
            }
        }
        return best;
    }

    private void stepToward(Location target) {
        Location cursor = walkToward(target);
        if (cursor != location) {
            destination = cursor;
        }
    }

    private Location walkToward(Location target) {
        Location cursor = location;
        int remaining = speed;
        while (remaining > 0 && cursor != target) {
            int dx = target.getX() - cursor.getX();
            int dy = target.getY() - cursor.getY();
            Direction direction;
            if (dx != 0 && Math.abs(dx) >= Math.abs(dy)) {
                direction = dx > 0 ? Direction.EAST : Direction.WEST;
            } else if (dy != 0) {
                direction = dy > 0 ? Direction.SOUTH : Direction.NORTH;
            } else {
                break;
            }
            Location next = cursor.getIsland().neighbor(cursor, direction);
            if (next == null || floodBlocks(cursor, next)) {
                break;
            }
            cursor = next;
            remaining--;
        }
        return cursor;
    }

    private void climbOut() {
        Location cursor = location;
        for (int step = 0; step < speed; step++) {
            Location next = highestNeighbor(cursor);
            if (next == null) {
                break;
            }
            cursor = next;
        }
        if (cursor != location) {
            destination = cursor;
        }
    }

    private Location highestNeighbor(Location from) {
        Location best = null;
        int bestElevation = from.getElevation();
        for (Direction direction : Direction.values()) {
            Location next = from.getIsland().neighbor(from, direction);
            if (next != null && next.getElevation() > bestElevation) {
                best = next;
                bestElevation = next.getElevation();
            }
        }
        return best;
    }

    private boolean mustLeaveWater() {
        return !swims()
                && "flood".equals(SimulationSettings.weather)
                && location.getElevation() < SimulationSettings.waterline;
    }

    private boolean floodBlocks(Location from, Location next) {
        if (swims() || !"flood".equals(SimulationSettings.weather)) {
            return false;
        }
        if (next.getElevation() >= SimulationSettings.waterline) {
            return false;
        }
        return next.getElevation() <= from.getElevation();
    }

    private void wander() {
        Direction direction = chooseDirection();
        int steps = ThreadLocalRandom.current().nextInt(speed) + 1;
        Location cursor = location;
        for (int step = 0; step < steps; step++) {
            Location next = cursor.getIsland().neighbor(cursor, direction);
            if (next == null || floodBlocks(cursor, next)) {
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
            int chance = chanceToEat(animal.getClass());
            if (animal != this && animal.isAlive() && chance > 0) {
                score += chance / 100.0 * Math.min(animal.getWeight(), foodRequired);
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
