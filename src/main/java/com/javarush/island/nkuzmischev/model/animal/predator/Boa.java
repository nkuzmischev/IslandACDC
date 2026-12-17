package com.javarush.island.nkuzmischev.model.animal.predator;

import com.javarush.island.nkuzmischev.model.animal.Animal;
import com.javarush.island.nkuzmischev.model.animal.Predator;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Duck;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Mouse;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Rabbit;

import java.util.Map;

public class Boa extends Predator {
    private static final Map<Class<? extends Animal>, Integer> PREY = Map.of(
            Fox.class, 15,
            Rabbit.class, 20,
            Mouse.class, 40,
            Duck.class, 10
    );

    public Boa() {
        super(15, 30, 1, 3, "Удав", "S", "🐍");
    }

    @Override
    protected Map<Class<? extends Animal>, Integer> preyChances() {
        return PREY;
    }

    @Override
    public Animal spawn() {
        return new Boa();
    }
}
