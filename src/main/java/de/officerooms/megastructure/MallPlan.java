package de.officerooms.megastructure;

/** Coordinates of the four quadrants of the mall: a runs away from the north-south concourse, b from the east-west one. */
final class MallPlan {

    private MallPlan() {
    }

    static int ux(int q, int a) {
        return (q & 1) == 0 ? Mall.C0 - 1 - a : Mall.C1 + 1 + a;
    }

    static int uz(int q, int b) {
        return (q & 2) == 0 ? Mall.C0 - 1 - b : Mall.C1 + 1 + b;
    }
}
