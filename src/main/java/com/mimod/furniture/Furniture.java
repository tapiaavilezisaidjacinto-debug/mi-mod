package com.mimod.furniture;

/** Los muebles que se pueden poner en el mundo o en el barco. */
public enum Furniture {
    // nombre, medio ancho, medio fondo, alto (tamano en el barco), casillas, malla
    CHEST("ship_chest", 1.15, 0.42, 0.9, 54, "chest"),
    WORKBENCH("ship_workbench", 1.1, 0.6, 1.12, 18, "table"),
    OVEN("ship_oven", 0.95, 0.75, 1.85, 0, "oven"),
    FISHER("ship_fishing", 0.6, 0.6, 1.4, 0, "barrel");

    public final String id;
    public final double halfX, halfZ, height;
    public final int slots;
    public final String mesh;

    Furniture(String id, double halfX, double halfZ, double height, int slots, String mesh) {
        this.id = id;
        this.halfX = halfX;
        this.halfZ = halfZ;
        this.height = height;
        this.slots = slots;
        this.mesh = mesh;
    }
}
