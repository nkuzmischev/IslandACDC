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

public class Wolf extends Predator {
    private static final Map<Class<? extends Animal>, Integer> PREY = Map.of(
            Horse.class, 10,
            Deer.class, 15,
            Rabbit.class, 60,
            Mouse.class, 80,
            Goat.class, 60,
            Sheep.class, 70,
            Boar.class, 15,
            Buffalo.class, 10,
            Duck.class, 40
    );

    public Wolf() {
        super(50, 30, 3, 8, "Волк", "W", "🐺");
    }

    @Override
    protected Map<Class<? extends Animal>, Integer> preyChances() {
        return PREY;
    }

    @Override
    public Animal spawn() {
        return new Wolf();
    }
}
