package com.mimod.workshop;

/** Las piezas con las que se construye el barco y como se fabrica cada una. */
public enum ShipPart {
    HULL("part_hull_plank", 2, 64, "PPP", ".N."),
    DARK("part_dark_plank", 2, 60, "PPP", ".C."),
    DECK("part_deck_plank", 4, 40, "PPP", "PPP"),
    BOW("part_bow_plank", 2, 24, "LL.", ".N."),
    STERN("part_stern_plank", 2, 16, "PPP", ".L."),
    LATTICE("part_lattice", 1, 12, "SRS", "SPS"),
    ROOF("part_roof_plank", 2, 16, "PPP", "S.S"),
    POST("part_rail_post", 2, 60, "P..", "P.."),
    HANDRAIL("part_handrail", 3, 58, "PPP"),
    STEP("part_step", 1, 10, "PP.", "SS."),
    STRINGER("part_stringer", 1, 2, "L..", ".L.", "..L"),
    MAST("part_mast", 1, 3, ".L.", "ILI", ".L."),
    SAIL("part_sail", 1, 3, "TTT", "WWW", "WWW"),
    FLAG("part_flag", 1, 4, "SWW", "SRW", "S.."),
    WHEEL("part_wheel", 1, 1, ".S.", "SIS", ".S."),
    ANCHOR("part_anchor", 1, 1, ".I.", ".I.", "IBI");

    /** C carbon, P tablones, L troncos, N pepita, S palo, R tinte rojo, I hierro, B bloque, T hilo, W lana. */
    public final String id;
    public final int output, needed;
    public final String[] pattern;

    ShipPart(String id, int output, int needed, String... pattern) {
        this.id = id;
        this.output = output;
        this.needed = needed;
        this.pattern = pattern;
    }
}
