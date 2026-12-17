package com.javarush.island.nkuzmischev.model.animal.herbivore;

import com.javarush.island.nkuzmischev.island.Location;
import com.javarush.island.nkuzmischev.model.animal.Animal;
import com.javarush.island.nkuzmischev.model.animal.Herbivore;

public class Caterpillar extends Herbivore {
    public Caterpillar() {
        super(0.01, 1000, 0, 0, "Гусеница", "C", "🐛");
    }

    @Override
    public void eat() {
        Location location = getLocation();
        if (!isAlive() || location == null) {
            return;
        }
        location.consumePlants(1);
    }

    @Override
    public Animal spawn() {
        return new Caterpillar();
    }
}
