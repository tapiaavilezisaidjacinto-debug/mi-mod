package com.mimod.furniture;

/** Los muebles que se pueden poner en el mundo o en el barco. */
public enum Furniture {
    // nombre, medio ancho, medio fondo, alto (tamano en el barco), casillas, malla
    CHEST("ship_chest", 1.15, 0.42, 0.9, 54, "chest"),
    WORKBENCH("ship_workbench", 1.1, 0.6, 1.12, 18, "table"),
    OVEN("ship_oven", 0.95, 0.75, 1.85, 0, "oven"),
    FISHER("ship_fishing", 0.6, 0.6, 1.4, 0, "barrel"),
    // lamparas: nombre, medio ancho, alto (en el barco), luz, si se puede colgar
    LAMP_CHOCHIN("lamp_chochin", 0.30, 1.02, 15, true),
    LAMP_HANGING_SQUARE("lamp_hanging_square", 0.25, 1.07, 15, true),
    LAMP_CAGE("lamp_cage", 0.33, 1.05, 15, true),
    LAMP_HEXAGONAL("lamp_hexagonal", 0.35, 1.02, 15, true),
    LAMP_SHOJI("lamp_shoji", 0.35, 1.25, 15, true),
    LAMP_FLARED("lamp_flared", 0.39, 1.82, 15, false),
    LAMP_PAGODA("lamp_pagoda", 0.38, 1.07, 15, true),
    LAMP_ANDON("lamp_andon", 0.31, 1.91, 15, false),
    LAMP_POST("lamp_post", 0.50, 2.06, 15, false),
    LAMP_TORO("lamp_toro", 0.40, 1.81, 15, false),
    LAMP_BANNER("lamp_banner", 0.43, 2.03, 9, false),
    LAMP_PLUM_CHOCHIN("lamp_plum_chochin", 0.28, 1.90, 15, false),
    LAMP_WAVE_ANDON("lamp_wave_andon", 0.29, 1.90, 15, false),
    LAMP_ORNATE("lamp_ornate", 0.40, 1.47, 15, false),
    LAMP_TRIPOD("lamp_tripod", 0.31, 1.68, 15, false),
    // al final: los barcos viejos guardan los muebles por posicion
    FLAG_TABLE("flag_table", 1.15, 0.62, 1.5, 0, "flag_table");

    public final String id;
    public final double halfX, halfZ, height;
    public final int slots;
    public final String mesh;
    public final boolean lamp, hangs;
    public final int light;

    Furniture(String id, double half, double height, int light, boolean hangs) {
        this.id = id;
        this.halfX = half;
        this.halfZ = half;
        this.height = height;
        this.slots = 0;
        this.mesh = id;
        this.lamp = true;
        this.light = light;
        this.hangs = hangs;
    }

    Furniture(String id, double halfX, double halfZ, double height, int slots, String mesh) {
        this.id = id;
        this.halfX = halfX;
        this.halfZ = halfZ;
        this.height = height;
        this.slots = slots;
        this.mesh = mesh;
        this.lamp = false;
        this.hangs = false;
        this.light = 0;
    }
}
