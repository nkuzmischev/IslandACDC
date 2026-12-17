package com.javarush.island.nkuzmischev.model.animal.herbivore;

import com.javarush.island.nkuzmischev.model.animal.Animal;
import com.javarush.island.nkuzmischev.model.animal.Herbivore;

public class Sheep extends Herbivore {
    public Sheep() {
        super(70, 140, 3, 15, "Овца", "V", "🐑");
    }

    @Override
    public Animal spawn() {
        return new Sheep();
    }
}
