package com.javarush.island.nkuzmischev.config;

import com.javarush.island.nkuzmischev.model.animal.Animal;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Boar;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Buffalo;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Caterpillar;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Deer;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Duck;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Goat;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Horse;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Mouse;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Rabbit;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Sheep;
import com.javarush.island.nkuzmischev.model.animal.predator.Bear;
import com.javarush.island.nkuzmischev.model.animal.predator.Boa;
import com.javarush.island.nkuzmischev.model.animal.predator.Eagle;
import com.javarush.island.nkuzmischev.model.animal.predator.Fox;
import com.javarush.island.nkuzmischev.model.animal.predator.Wolf;

import java.util.List;
import java.util.function.Supplier;

public final class SimulationSettings {
    public static int islandWidth = 100;
    public static int islandHeight = 20;
    public static int maxDays = 25;
    public static boolean stopWhenNoAnimals = true;
    public static boolean printMap = true;

    public static int offspringPerPair = 1;
    public static int reproduceChancePercent = 50;
    public static double reproduceMinSatietyFraction = 0.5;
    public static double hungerFraction = 0.35;
    public static double initialSatietyFraction = 0.6;
    public static double huntSatietyFraction = 0.75;
    public static int foodSearchRadius = 8;
    public static int predatorReproduceChancePercent = 90;

    public static int plantGrowthPerTick = 25;
    public static int initialPlantsMin = 80;
    public static int initialPlantsMax = 160;
    public static int waterline = 16;
    public static String weather = "calm";

    private SimulationSettings() {
    }

    public record Spawn(Supplier<Animal> factory, double cellProbability, int minCount, int maxCount) {
    }

    public static List<Spawn> spawns() {
        return List.of(
                new Spawn(Wolf::new, 0.04, 1, 1),
                new Spawn(Boa::new, 0.05, 1, 1),
                new Spawn(Fox::new, 0.08, 1, 2),
                new Spawn(Bear::new, 0.015, 1, 1),
                new Spawn(Eagle::new, 0.04, 1, 1),
                new Spawn(Horse::new, 0.05, 1, 1),
                new Spawn(Deer::new, 0.08, 1, 2),
                new Spawn(Rabbit::new, 0.45, 2, 4),
                new Spawn(Mouse::new, 0.55, 3, 6),
                new Spawn(Goat::new, 0.12, 1, 2),
                new Spawn(Sheep::new, 0.12, 1, 2),
                new Spawn(Boar::new, 0.05, 1, 1),
                new Spawn(Buffalo::new, 0.025, 1, 1),
                new Spawn(Duck::new, 0.30, 2, 4),
                new Spawn(Caterpillar::new, 0.70, 3, 8)
        );
    }

    public static void check() {
        if (islandWidth < 1 || islandHeight < 1) {
            throw new IllegalArgumentException("Размер острова должен быть положительным.");
        }
        if (maxDays < 1) {
            throw new IllegalArgumentException("Число дней должно быть хотя бы 1.");
        }
        if (offspringPerPair < 1) {
            throw new IllegalArgumentException("Число потомков должно быть не меньше 1.");
        }
        if (reproduceChancePercent < 0 || reproduceChancePercent > 100
                || predatorReproduceChancePercent < 0 || predatorReproduceChancePercent > 100) {
            throw new IllegalArgumentException("Шанс размножения должен быть от 0 до 100.");
        }
        if (foodSearchRadius < 1) {
            throw new IllegalArgumentException("Радиус поиска еды должен быть положительным.");
        }
        if (hungerFraction < 0 || hungerFraction > 1
                || initialSatietyFraction < 0 || initialSatietyFraction > 1
                || huntSatietyFraction < 0 || huntSatietyFraction > 1) {
            throw new IllegalArgumentException("Доли сытости и голода должны быть от 0 до 1.");
        }
        if (initialPlantsMin < 0 || initialPlantsMax < initialPlantsMin || plantGrowthPerTick < 0) {
            throw new IllegalArgumentException("Параметры растений заданы неверно.");
        }
        for (Spawn spawn : spawns()) {
            if (spawn.minCount() < 1 || spawn.maxCount() < spawn.minCount()) {
                throw new IllegalArgumentException("Некорректное начальное количество животных.");
            }
            if (spawn.cellProbability() < 0 || spawn.cellProbability() > 1) {
                throw new IllegalArgumentException("Вероятность появления вида должна быть от 0 до 1.");
            }
        }
    }
}
