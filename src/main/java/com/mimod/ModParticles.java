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

    public static final RegistryObject<SimpleParticleType> SLASH = register("slash");
    public static final RegistryObject<SimpleParticleType> WAVE = register("wave");
    public static final RegistryObject<SimpleParticleType> RING = register("ring");
    public static final RegistryObject<SimpleParticleType> SPARK = register("spark");

    private static RegistryObject<SimpleParticleType> register(String name) {
        return PARTICLES.register(name, () -> new SimpleParticleType(true));
    }
}
