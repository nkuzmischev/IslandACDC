package com.javarush.island.nkuzmischev.island;

import com.javarush.island.nkuzmischev.config.SimulationSettings;
import com.javarush.island.nkuzmischev.model.animal.Animal;
import com.javarush.island.nkuzmischev.model.animal.Herbivore;
import com.javarush.island.nkuzmischev.model.plant.Plant;
import com.javarush.island.nkuzmischev.view.IslandFrames;
import com.javarush.island.nkuzmischev.view.SpaceBar;
import com.javarush.island.nkuzmischev.view.StatisticsPrinter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

public class Simulation {
    private final Island island;
    private final StatisticsPrinter statistics = new StatisticsPrinter();
    private final AtomicBoolean stopped = new AtomicBoolean();
    private final Object lock = new Object();
    private ExecutorService workers;
    private int day;
    private int shownDay;
    private String stopReason = "";

    private record Spot(int x, int y, String symbol) {
    }

    public Simulation() {
        SimulationSettings.check();
        this.island = new Island(SimulationSettings.islandWidth, SimulationSettings.islandHeight);
        applyWeather(0);
    }

    public void populate() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int x = 0; x < island.getWidth(); x++) {
            for (int y = 0; y < island.getHeight(); y++) {
                Location location = island.get(x, y);
                int plants = random.nextInt(SimulationSettings.initialPlantsMin, SimulationSettings.initialPlantsMax + 1);
                int elevation = location.getElevation();
                if (elevation > 80) {
                    plants /= 3;
                } else if (elevation < 14) {
                    plants /= 2;
                }
                location.setPlants(Math.min(Plant.MAX_PER_CELL, plants));
                for (SimulationSettings.Spawn spawn : SimulationSettings.spawns()) {
                    if (random.nextDouble() >= spawn.cellProbability()) {
                        continue;
                    }
                    int count = random.nextInt(spawn.minCount(), spawn.maxCount() + 1);
                    for (int i = 0; i < count; i++) {
                        if (!location.tryAdd(spawn.factory().get())) {
                            break;
                        }
                    }
                }
            }
        }
    }

    public void start() {
        AtomicInteger sequence = new AtomicInteger();
        workers = Executors.newFixedThreadPool(Math.max(1, Runtime.getRuntime().availableProcessors()),
                task -> new Thread(task, "island-worker-" + sequence.incrementAndGet()));
        try (SpaceBar keys = new SpaceBar()) {
            statistics.print(island, 0);
            day = 1;
            while (!stopped.get()) {
                System.out.println(keys.hint());
                System.out.flush();
                if (!keys.awaitSpace()) {
                    stop("Симуляция прервана.");
                    break;
                }
                if (!advanceDay()) {
                    break;
                }
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            stop("Симуляция прервана.");
        } finally {
            if (workers != null) {
                workers.shutdownNow();
            }
        }
    }

    private boolean advanceDay() {
        try {
            runDay(day);
            int animals = statistics.print(island, day);
            if (SimulationSettings.stopWhenNoAnimals && animals == 0) {
                stop("Все животные погибли. Симуляция остановлена.");
                return false;
            }
            if (day >= SimulationSettings.maxDays) {
                stop("Достигнут лимит дней: " + SimulationSettings.maxDays + ".");
                return false;
            }
            day++;
            return true;
        } catch (RuntimeException exception) {
            exception.printStackTrace();
            stop("Симуляция остановлена из-за ошибки.");
            return false;
        }
    }

    public void ensureWorkers() {
        synchronized (lock) {
            if (workers == null || workers.isShutdown()) {
                AtomicInteger sequence = new AtomicInteger();
                workers = Executors.newFixedThreadPool(Math.max(1, Runtime.getRuntime().availableProcessors()),
                        task -> new Thread(task, "island-worker-" + sequence.incrementAndGet()));
            }
        }
    }

    public String stateJson() {
        synchronized (lock) {
            return IslandFrames.json(island, shownDay, stopped.get(), stopReason, Map.of(), Map.of(), Map.of());
        }
    }

    public String stepJson() {
        synchronized (lock) {
            if (stopped.get() || shownDay >= SimulationSettings.maxDays) {
                if (shownDay >= SimulationSettings.maxDays) {
                    stop("Достигнут лимит дней: " + SimulationSettings.maxDays + ".");
                }
                return IslandFrames.json(island, shownDay, stopped.get(), stopReason, Map.of(), Map.of(), Map.of());
            }
            applyWeather(shownDay + 1);
            Map<Integer, Spot> start = indexAnimals();
            moveAll();
            Map<Integer, Spot> moved = indexAnimals();
            resolveDay();
            Map<Integer, Spot> end = indexAnimals();
            shownDay++;
            if (SimulationSettings.stopWhenNoAnimals && end.isEmpty()) {
                stop("Все животные погибли. Симуляция остановлена.");
            } else if (shownDay >= SimulationSettings.maxDays) {
                stop("Достигнут лимит дней: " + SimulationSettings.maxDays + ".");
            }
            return IslandFrames.json(island, shownDay, stopped.get(), stopReason,
                    movesBetween(start, moved), marks(moved, end, false), marks(moved, end, true));
        }
    }

    public String resetJson() {
        synchronized (lock) {
            for (int x = 0; x < island.getWidth(); x++) {
                for (int y = 0; y < island.getHeight(); y++) {
                    island.get(x, y).clear();
                }
            }
            stopped.set(false);
            stopReason = "";
            shownDay = 0;
            applyWeather(0);
            populate();
            return stateJson();
        }
    }

    private void runDay(int livingDay) {
        applyWeather(livingDay);
        moveAll();
        resolveDay();
    }

    private void applyWeather(int day) {
        int phase = Math.floorMod(day, 16);
        if (phase < 4) {
            SimulationSettings.weather = "calm";
            SimulationSettings.waterline = 16;
        } else if (phase < 9) {
            SimulationSettings.weather = "drought";
            SimulationSettings.waterline = 0;
        } else if (phase < 12) {
            SimulationSettings.weather = "calm";
            SimulationSettings.waterline = 16;
        } else {
            SimulationSettings.weather = "flood";
            SimulationSettings.waterline = 46;
        }
    }

    private void moveAll() {
        runPhase(location -> chooseMoves(location, true));
        applyMoves();
        runPhase(location -> chooseMoves(location, false));
        applyMoves();
    }

    private void resolveDay() {
        runPhase(this::drown);
        runPhase(this::feed);
        runPhase(this::starve);
        runPhase(this::breed);
        runPhase(this::growPlants);
    }

    private void drown(Location location) {
        if (!"flood".equals(SimulationSettings.weather) || location.getElevation() >= SimulationSettings.waterline) {
            return;
        }
        for (Animal animal : location.snapshot()) {
            if (animal.isAlive() && !animal.swims()) {
                animal.die();
            }
        }
    }

    private Map<Integer, Spot> indexAnimals() {
        Map<Integer, Spot> spots = new HashMap<>();
        for (Animal animal : island.snapshotAnimals()) {
            Location location = animal.getLocation();
            if (!animal.isAlive() || location == null) {
                continue;
            }
            spots.put(animal.getId(), new Spot(location.getX(), location.getY(), animal.getSymbol()));
        }
        return spots;
    }

    private Map<IslandFrames.Move, Integer> movesBetween(Map<Integer, Spot> start, Map<Integer, Spot> moved) {
        Map<IslandFrames.Move, Integer> moves = new HashMap<>();
        for (Map.Entry<Integer, Spot> entry : moved.entrySet()) {
            Spot before = start.get(entry.getKey());
            Spot after = entry.getValue();
            if (before == null || (before.x() == after.x() && before.y() == after.y())) {
                continue;
            }
            moves.merge(new IslandFrames.Move(after.symbol(), before.x(), before.y(), after.x(), after.y()), 1, Integer::sum);
        }
        return moves;
    }

    private Map<IslandFrames.Mark, Integer> marks(Map<Integer, Spot> moved, Map<Integer, Spot> end, boolean births) {
        Map<IslandFrames.Mark, Integer> marks = new HashMap<>();
        Map<Integer, Spot> source = births ? end : moved;
        Map<Integer, Spot> other = births ? moved : end;
        for (Map.Entry<Integer, Spot> entry : source.entrySet()) {
            if (other.containsKey(entry.getKey())) {
                continue;
            }
            Spot spot = entry.getValue();
            marks.merge(new IslandFrames.Mark(spot.symbol(), spot.x(), spot.y()), 1, Integer::sum);
        }
        return marks;
    }

    private void runPhase(Consumer<Location> action) {
        int height = island.getHeight();
        int width = island.getWidth();
        List<Future<?>> futures = new ArrayList<>(height);
        for (int y = 0; y < height; y++) {
            int row = y;
            futures.add(workers.submit(() -> {
                for (int x = 0; x < width; x++) {
                    action.accept(island.get(x, row));
                }
            }));
        }
        for (Future<?> future : futures) {
            try {
                future.get();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Фаза симуляции прервана.", exception);
            } catch (ExecutionException exception) {
                Throwable cause = exception.getCause() == null ? exception : exception.getCause();
                throw new IllegalStateException("Фаза симуляции завершилась с ошибкой.", cause);
            }
        }
    }

    private void chooseMoves(Location location, boolean herbivores) {
        for (Animal animal : location.snapshot()) {
            if (animal.isAlive() && (animal instanceof Herbivore) == herbivores) {
                animal.chooseMove();
            }
        }
    }

    private void applyMoves() {
        List<Animal> animals = island.snapshotAnimals();
        Collections.shuffle(animals, ThreadLocalRandom.current());
        for (Animal animal : animals) {
            animal.completeMove();
        }
    }

    private void feed(Location location) {
        List<Animal> animals = location.snapshot();
        Collections.shuffle(animals, ThreadLocalRandom.current());
        for (Animal animal : animals) {
            if (animal.isAlive()) {
                animal.eat();
            }
        }
    }

    private void starve(Location location) {
        for (Animal animal : location.snapshot()) {
            if (animal.isAlive()) {
                animal.starve();
            }
        }
    }

    private void breed(Location location) {
        List<Animal> present = location.snapshot();
        Set<Class<?>> bred = new HashSet<>();
        for (Animal animal : present) {
            if (animal.isReadyToBreed() && bred.add(animal.getClass())) {
                animal.reproduce();
            }
        }
    }

    private void growPlants(Location location) {
        int elevation = location.getElevation();
        if ("drought".equals(SimulationSettings.weather)) {
            int loss = elevation >= 55 ? 36 : elevation >= 28 ? 22 : 8;
            location.setPlants(location.getPlants() - loss);
            if (elevation < 28) {
                location.growPlants(8);
            }
            return;
        }
        if ("flood".equals(SimulationSettings.weather) && elevation < SimulationSettings.waterline) {
            location.setPlants(location.getPlants() / 3);
            return;
        }
        double fertility = elevation < 16 || elevation > 80 ? 0.4 : 1;
        location.growPlants((int) (SimulationSettings.plantGrowthPerTick * fertility));
    }

    private void stop(String reason) {
        if (!stopped.compareAndSet(false, true)) {
            return;
        }
        stopReason = reason;
        System.out.println(reason);
    }
}
