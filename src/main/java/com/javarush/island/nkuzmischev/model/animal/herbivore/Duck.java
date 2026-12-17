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
    public void eat() {
        eatAnimals(PREY);
        super.eat();
    }

    @Override
    public Animal spawn() {
        return new Duck();
    }
}
