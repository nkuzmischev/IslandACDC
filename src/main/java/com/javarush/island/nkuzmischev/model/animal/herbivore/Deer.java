package com.javarush.island.nkuzmischev.model.animal.herbivore;

import com.javarush.island.nkuzmischev.model.animal.Animal;
import com.javarush.island.nkuzmischev.model.animal.Herbivore;

public class Deer extends Herbivore {
    public Deer() {
        super(300, 20, 4, 50, "Олень", "N", "🦌");
    }

    @Override
    public Animal spawn() {
        return new Deer();
    }
}
