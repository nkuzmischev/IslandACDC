package com.javarush.island.nkuzmischev.model.animal.herbivore;

import com.javarush.island.nkuzmischev.model.animal.Animal;
import com.javarush.island.nkuzmischev.model.animal.Herbivore;

public class Rabbit extends Herbivore {
    public Rabbit() {
        super(2, 150, 2, 0.45, "Кролик", "R", "🐇");
    }

    @Override
    public Animal spawn() {
        return new Rabbit();
    }
}
