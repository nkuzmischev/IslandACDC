package com.javarush.island.nkuzmischev.model.animal.predator;

import com.javarush.island.nkuzmischev.model.animal.Animal;
import com.javarush.island.nkuzmischev.model.animal.Predator;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Caterpillar;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Duck;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Mouse;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Rabbit;

import java.util.Map;

public class Fox extends Predator {
    private static final Map<Class<? extends Animal>, Integer> PREY = Map.of(
            Rabbit.class, 70,
            Mouse.class, 90,
            Duck.class, 60,
            Caterpillar.class, 40
    );

    public Fox() {
        super(8, 30, 2, 2, "Лиса", "F", "🦊");
    }

    @Override
    protected Map<Class<? extends Animal>, Integer> preyChances() {
        return PREY;
    }

    @Override
    public Animal spawn() {
        return new Fox();
    }
}
