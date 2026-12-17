package com.javarush.island.nkuzmischev.model.animal.herbivore;

import com.javarush.island.nkuzmischev.model.animal.Animal;
import com.javarush.island.nkuzmischev.model.animal.Herbivore;

public class Goat extends Herbivore {
    public Goat() {
        super(60, 140, 3, 10, "Коза", "G", "🐐");
    }

    @Override
    public Animal spawn() {
        return new Goat();
    }
}
