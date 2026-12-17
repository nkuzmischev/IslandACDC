package com.javarush.island.nkuzmischev.model.animal.herbivore;

import com.javarush.island.nkuzmischev.model.animal.Animal;
import com.javarush.island.nkuzmischev.model.animal.Herbivore;

public class Buffalo extends Herbivore {
    public Buffalo() {
        super(700, 10, 3, 100, "Буйвол", "Y", "🐃");
    }

    @Override
    public Animal spawn() {
        return new Buffalo();
    }
}
