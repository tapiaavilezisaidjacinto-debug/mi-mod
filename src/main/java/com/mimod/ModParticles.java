package com.mimod;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModParticles {
    private ModParticles() {}

    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, KatanaMod.MODID);

    public static final RegistryObject<SimpleParticleType> RIBBON = register("ribbon");
    public static final RegistryObject<SimpleParticleType> VORTEX = register("vortex");
    public static final RegistryObject<SimpleParticleType> FLARE = register("flare");
    public static final RegistryObject<SimpleParticleType> SPARK = register("spark");
    public static final RegistryObject<SimpleParticleType> FLAME = register("flame");
    public static final RegistryObject<SimpleParticleType> SMOKE = register("smoke");
    public static final RegistryObject<SimpleParticleType> EMBER = register("ember");
    public static final RegistryObject<SimpleParticleType> SHOCK = register("shock");
    public static final RegistryObject<SimpleParticleType> CRACK = register("crack");

    private static RegistryObject<SimpleParticleType> register(String name) {
        return PARTICLES.register(name, () -> new SimpleParticleType(true));
    }
}
