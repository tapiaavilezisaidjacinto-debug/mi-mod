package com.mimod.ship;

import com.mimod.furniture.Fishing;
import com.mimod.furniture.Furniture;
import com.mimod.furniture.Storage;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Un mueble colocado en la cubierta. */
public class ShipModule {
    /** Punta de la cana respecto al barril, mirando al frente. */
    public static final Vec3 ROD_TIP = new Vec3(0, 2.3, 2.4);

    public final int id;
    public final Furniture type;
    public float x, z;
    public int rot;                 // cuartos de vuelta
    public int level;               // 0 cubierta, 1 bodega, 2 apilado, 3 y 4 colgado
    public final Storage storage;
    public final Fishing fishing = new Fishing();
    public boolean lit;              // lamparas: prendida o apagada
    public int shownState, shownProgress;   // solo cliente

    public ShipModule(int id, Furniture type, float x, float z, int rot, int level) {
        this.level = level;
        this.id = id;
        this.type = type;
        this.x = x;
        this.z = z;
        this.rot = rot & 3;
        this.storage = new Storage(Math.max(1, type.slots));
    }

    public static double halfX(Furniture type, int rot) {
        return (rot & 1) == 0 ? type.halfX : type.halfZ;
    }

    public static double halfZ(Furniture type, int rot) {
        return (rot & 1) == 0 ? type.halfZ : type.halfX;
    }

    public static AABB box(Furniture type, double x, double z, int rot, int level) {
        double y = ShipLayout.base(level, x, z), hx = halfX(type, rot), hz = halfZ(type, rot);
        double top = y + (ShipLayout.hanging(level) ? 1.25 : type.height);
        return new AABB(x - hx, y, z - hz, x + hx, top, z + hz);
    }

    public AABB box() {
        return box(type, x, z, rot, level);
    }

    /** De coordenadas del mueble a coordenadas del barco. */
    public Vec3 toShip(Vec3 local) {
        return local.yRot(rot * (float) (Math.PI / 2)).add(x, ShipLayout.base(level, x, z), z);
    }

    public CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("id", id);
        tag.putString("type", type.name());
        tag.putFloat("x", x);
        tag.putFloat("z", z);
        tag.putInt("rot", rot);
        tag.putInt("lv", level);
        tag.putBoolean("on", lit);
        return tag;
    }

    public static ShipModule read(CompoundTag tag) {
        Furniture type = Furniture.CHEST;
        for (Furniture f : Furniture.values()) {
            if (f.name().equals(tag.getString("type"))) type = f;
        }
        ShipModule module = new ShipModule(tag.getInt("id"), type, tag.getFloat("x"), tag.getFloat("z"), tag.getInt("rot"),
                Math.max(0, Math.min(ShipLayout.HOLD_CEILING, tag.getInt("lv"))));
        module.lit = tag.getBoolean("on");
        return module;
    }
}
