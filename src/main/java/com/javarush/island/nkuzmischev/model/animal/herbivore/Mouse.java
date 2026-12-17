package com.javarush.island.nkuzmischev.model.animal.herbivore;

import com.javarush.island.nkuzmischev.model.animal.Animal;
import com.javarush.island.nkuzmischev.model.animal.Herbivore;

import java.util.Map;

public class Mouse extends Herbivore {
    private static final Map<Class<? extends Animal>, Integer> PREY = Map.of(Caterpillar.class, 90);

    public Mouse() {
        super(0.05, 500, 1, 0.01, "Мышь", "M", "🐁");
    }

    @Override
    protected int chanceToEat(Class<? extends Animal> type) {
        return PREY.getOrDefault(type, 0);
    }

    @Override
    public void eat() {
        eatAnimals();
        eatPlants();
    }

    @Override
    public Animal spawn() {
        return new Mouse();
    }
}
