package com.javarush.island.nkuzmischev.model.animal.predator;

import com.javarush.island.nkuzmischev.model.animal.Animal;
import com.javarush.island.nkuzmischev.model.animal.Predator;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Boar;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Buffalo;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Deer;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Duck;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Goat;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Horse;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Mouse;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Rabbit;
import com.javarush.island.nkuzmischev.model.animal.herbivore.Sheep;

import java.util.Map;

public class Bear extends Predator {
    private static final Map<Class<? extends Animal>, Integer> PREY = Map.of(
            Boa.class, 80,
            Horse.class, 40,
            Deer.class, 80,
            Rabbit.class, 80,
            Mouse.class, 90,
            Goat.class, 70,
            Sheep.class, 70,
            Boar.class, 50,
            Buffalo.class, 20,
            Duck.class, 10
    );

    public Bear() {
        super(500, 5, 2, 80, "Медведь", "B", "🐻");
    }

    @Override
    protected Map<Class<? extends Animal>, Integer> preyChances() {
        return PREY;
    }

    @Override
    public Animal spawn() {
        return new Bear();
    }
}
