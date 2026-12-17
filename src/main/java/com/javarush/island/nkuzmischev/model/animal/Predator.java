package com.javarush.island.nkuzmischev.model.animal;

import java.util.Map;

public abstract class Predator extends Animal {
    protected Predator(double weight, int maxPerCell, int speed, double foodRequired,
                       String name, String symbol, String icon) {
        super(weight, maxPerCell, speed, foodRequired, name, symbol, icon);
    }

    protected abstract Map<Class<? extends Animal>, Integer> preyChances();

    @Override
    public void eat() {
        eatAnimals(preyChances());
    }
}
