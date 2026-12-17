package com.javarush.island.nkuzmischev.model.animal;

public abstract class Herbivore extends Animal {
    protected Herbivore(double weight, int maxPerCell, int speed, double foodRequired,
                        String name, String symbol, String icon) {
        super(weight, maxPerCell, speed, foodRequired, name, symbol, icon);
    }

    @Override
    protected boolean eatsPlants() {
        return true;
    }

    @Override
    public void eat() {
        eatPlants();
    }
}
