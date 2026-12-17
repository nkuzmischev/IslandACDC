package com.javarush.island.nkuzmischev.island;

import com.javarush.island.nkuzmischev.config.SimulationSettings;
import com.javarush.island.nkuzmischev.model.animal.Animal;
import com.javarush.island.nkuzmischev.model.animal.Herbivore;
import com.javarush.island.nkuzmischev.model.plant.Plant;
import com.javarush.island.nkuzmischev.view.SpaceBar;
import com.javarush.island.nkuzmischev.view.StatisticsPrinter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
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
    private ExecutorService workers;
    private int day;

    public Simulation() {
        SimulationSettings.check();
        this.island = new Island(SimulationSettings.islandWidth, SimulationSettings.islandHeight);
    }

    public void populate() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int x = 0; x < island.getWidth(); x++) {
            for (int y = 0; y < island.getHeight(); y++) {
                Location location = island.get(x, y);
                int plants = random.nextInt(SimulationSettings.initialPlantsMin, SimulationSettings.initialPlantsMax + 1);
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
            runDay();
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

    private void runDay() {
        runPhase(location -> chooseMoves(location, true));
        applyMoves();
        runPhase(location -> chooseMoves(location, false));
        applyMoves();
        runPhase(this::feed);
        runPhase(this::starve);
        runPhase(this::breed);
        runPhase(this::growPlants);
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
        location.growPlants(SimulationSettings.plantGrowthPerTick);
    }

    private void stop(String reason) {
        if (!stopped.compareAndSet(false, true)) {
            return;
        }
        System.out.println(reason);
    }
}
