package com.javarush.island.nkuzmischev.model.animal.predator;

import com.javarush.island.nkuzmischev.model.animal.Animal;
import com.javarush.island.nkuzmischev.model.animal.Predator;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Duck;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Mouse;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Rabbit;

import java.util.Map;

public class Eagle extends Predator {
    private static final Map<Class<? extends Animal>, Integer> PREY = Map.of(
            Fox.class, 10,
            Rabbit.class, 90,
            Mouse.class, 90,
            Duck.class, 80
    );

    public Eagle() {
        super(6, 20, 3, 1, "Орел", "E", "🦅");
    }

    @Override
    protected Map<Class<? extends Animal>, Integer> preyChances() {
        return PREY;
    }

    @Override
    public Animal spawn() {
        return new Eagle();
    }
}
