package com.example.gojimz.particle;

import com.example.gojimz.GojiMZMod;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Loads Bedrock particle definitions from assets/gojidraw_mz/bedrock_particles/ on first use. */
public final class ParticleLibrary {
    private static final Map<String, ParticleDef> CACHE = new HashMap<>();
    private static final Map<String, Boolean> MISSING = new HashMap<>();

    private ParticleLibrary() {}

    public static void clear() {
        CACHE.clear();
        MISSING.clear();
    }

    public static ParticleDef get(String name) {
        ParticleDef def = CACHE.get(name);
        if (def != null) {
            return def;
        }
        if (MISSING.containsKey(name)) {
            return null;
        }
        try {
            ResourceLocation loc = new ResourceLocation(GojiMZMod.MODID, "bedrock_particles/" + name + ".json");
            Optional<Resource> res = Minecraft.getInstance().getResourceManager().getResource(loc);
            if (res.isEmpty()) {
                MISSING.put(name, Boolean.TRUE);
                return null;
            }
            try (Reader reader = res.get().openAsReader()) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                def = ParticleDef.parse(name, root);
                CACHE.put(name, def);
                return def;
            }
        } catch (Exception e) {
            MISSING.put(name, Boolean.TRUE);
            return null;
        }
    }
}
