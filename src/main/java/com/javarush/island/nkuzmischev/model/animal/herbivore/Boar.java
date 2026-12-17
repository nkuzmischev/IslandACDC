package com.javarush.island.nkuzmischev.model.animal.herbivore;

import com.javarush.island.nkuzmischev.model.animal.Animal;
import com.javarush.island.nkuzmischev.model.animal.Herbivore;

import java.util.Map;

public class Boar extends Herbivore {
    private static final Map<Class<? extends Animal>, Integer> PREY = Map.of(
            Mouse.class, 50,
            Caterpillar.class, 90
    );

    public Boar() {
        super(400, 50, 2, 50, "Кабан", "P", "🐗");
    }

    @Override
    public void eat() {
        eatAnimals(PREY);
        eatPlants();
    }

    @Override
    public Animal spawn() {
        return new Boar();
    }
}
