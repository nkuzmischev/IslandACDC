package com.javarush.island.nkuzmischev.model.animal.herbivore;

import com.javarush.island.nkuzmischev.model.animal.Animal;
import com.javarush.island.nkuzmischev.model.animal.Herbivore;

import java.util.Map;

public class Duck extends Herbivore {
    private static final Map<Class<? extends Animal>, Integer> PREY = Map.of(Caterpillar.class, 90);

    public Duck() {
        super(1, 200, 4, 0.15, "Утка", "D", "🦆");
    }

    @Override
    protected int chanceToEat(Class<? extends Animal> type) {
        return PREY.getOrDefault(type, 0);
    }

    @Override
    public void eat() {
        eatAnimals();
        super.eat();
    }

    @Override
    public Animal spawn() {
        return new Duck();
    }

    @Override
    public boolean swims() {
        return true;
    }
}
