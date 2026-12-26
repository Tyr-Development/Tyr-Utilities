package io.github.heatwaveqc.tyr.utilities.client;

final class Zoom {
    private double magnification = 3;

    void scroll(double steps) {
        magnification = Math.clamp(magnification + steps, 2, 8);
    }

    float modify(float modifier) {
        return (float) (modifier / magnification);
    }
}
