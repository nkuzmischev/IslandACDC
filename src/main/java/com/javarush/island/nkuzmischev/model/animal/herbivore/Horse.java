package com.javarush.island.nkuzmischev.model.animal.herbivore;

import com.javarush.island.nkuzmischev.model.animal.Animal;
import com.javarush.island.nkuzmischev.model.animal.Herbivore;

public class Horse extends Herbivore {
    public Horse() {
        super(400, 20, 4, 60, "Лошадь", "H", "🐎");
    }

    @Override
    public Animal spawn() {
        return new Horse();
    }
}
