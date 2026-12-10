package com.example.gojimz.particle;

import com.example.gojimz.GojiMZMod;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;

/** A Bedrock particle effect, parsed once and shared by all emitters that use it. */
public final class ParticleDef {
    public enum Shape { POINT, SPHERE, DISC, BOX }

    public record Curve(int var, String type, Molang.Expr input, Molang.Expr range, double[] nodes) {}

    public record TimelineEvent(double time, String event) {}

    public final String name;
    public String material = "particles_blend";
    public ResourceLocation texture;

    // emitter
    public double activeTime = 1.0D;
    public Molang.Expr instantCount;
    public Molang.Expr steadyRate;
    public Molang.Expr steadyMax;
    public boolean localPos;
    public boolean localRot;
    public Molang.Expr creation;
    public List<TimelineEvent> timeline = new ArrayList<>();
    public final Map<String, String> eventEffects = new HashMap<>();

    // shape
    public Shape shape = Shape.POINT;
    public Molang.Expr[] shapeOffset;
    public Molang.Expr radius;
    public Molang.Expr[] half;
    public Molang.Expr[] planeNormal;
    public boolean surfaceOnly;
    public String dirMode = "none";   // none | outwards | inwards | custom
    public Molang.Expr[] dir;

    // particle motion
    public Molang.Expr lifetime;
    public Molang.Expr speed;
    public Molang.Expr[] accel;
    public Molang.Expr drag;
    public Molang.Expr[] param;
    public Molang.Expr spinRot;
    public Molang.Expr spinRate;

    // appearance
    public Molang.Expr[] size;
    public String facing = "rotate_xyz";
    public boolean dirCustom;
    public double[] customDir = {0.0D, 0.0D, 1.0D};
    public double texW = 1.0D;
    public double texH = 1.0D;
    public boolean hasUv;
    public Molang.Expr[] uv;
    public Molang.Expr[] uvSize;
    public boolean flipbook;
    public double[] fbBase = {0, 0};
    public double[] fbSize = {1, 1};
    public double[] fbStep = {0, 0};
    public double fbFps = 1.0D;
    public double fbMax = 1.0D;
    public boolean fbStretch;
    public boolean fbLoop;
    public Molang.Expr[] rgba;
    public Molang.Expr interpolant;
    public double[] stops;
    public int[] colors;
    public boolean lit;
    public double[] kill;
    public boolean collision;
    public Molang.Expr collisionEnabled;
    public double collisionRadius = 0.1D;
    public double collisionDrag;
    public double collisionRestitution;
    public final Set<String> expireBlocks = new HashSet<>();
    public final List<Curve> curves = new ArrayList<>();

    private ParticleDef(String name) {
        this.name = name;
    }

    // ------------------------------------------------------------------------------------------

    private static Molang.Expr expr(JsonElement e) {
        if (e == null || e.isJsonNull()) {
            return Molang.constant(0.0D);
        }
        if (e.isJsonPrimitive()) {
            if (e.getAsJsonPrimitive().isNumber()) {
                return Molang.constant(e.getAsDouble());
            }
            if (e.getAsJsonPrimitive().isBoolean()) {
                return Molang.constant(e.getAsBoolean() ? 1.0D : 0.0D);
            }
            return Molang.compile(e.getAsString());
        }
        return Molang.constant(0.0D);
    }

    private static Molang.Expr[] exprs(JsonElement e, int n) {
        Molang.Expr[] out = new Molang.Expr[n];
        for (int k = 0; k < n; k++) {
            out[k] = (e != null && e.isJsonArray() && e.getAsJsonArray().size() > k) ? expr(e.getAsJsonArray().get(k)) : Molang.constant(0.0D);
        }
        return out;
    }

    private static double constantValue(JsonElement e, double fallback) {
        if (e == null) {
            return fallback;
        }
        return expr(e).eval(new Molang.Ctx(Molang.size() + 8));
    }

    private static int parseHex(String hex) {
        String h = hex.startsWith("#") ? hex.substring(1) : hex;
        long v = Long.parseLong(h, 16);
        if (h.length() <= 6) {
            return (int) (0xFF000000L | v);
        }
        return (int) v;   // #AARRGGBB
    }

    public static ParticleDef parse(String name, JsonObject root) {
        ParticleDef d = new ParticleDef(name);
        JsonObject desc = root.getAsJsonObject("description");
        JsonObject brp = desc.getAsJsonObject("basic_render_parameters");
        d.material = brp.get("material").getAsString();
        String tex = brp.get("texture").getAsString();
        d.texture = new ResourceLocation(GojiMZMod.MODID, "textures/particle/" + tex.substring(tex.lastIndexOf('/') + 1) + ".png");

        JsonObject c = root.getAsJsonObject("components");
        for (Map.Entry<String, JsonElement> entry : c.entrySet()) {
            String key = entry.getKey().replace("minecraft:", "");
            JsonElement val = entry.getValue();
            JsonObject o = val.isJsonObject() ? val.getAsJsonObject() : new JsonObject();
            switch (key) {
                case "emitter_initialization" -> {
                    if (o.has("creation_expression")) {
                        d.creation = expr(o.get("creation_expression"));
                    }
                }
                case "emitter_lifetime_once" -> d.activeTime = constantValue(o.get("active_time"), 1.0D);
                case "emitter_lifetime_events" -> {
                    if (o.has("timeline") && o.get("timeline").isJsonObject()) {
                        for (Map.Entry<String, JsonElement> t : o.getAsJsonObject("timeline").entrySet()) {
                            d.timeline.add(new TimelineEvent(Double.parseDouble(t.getKey()), t.getValue().getAsString()));
                        }
                        d.timeline.sort((a, b) -> Double.compare(a.time(), b.time()));
                    }
                }
                case "emitter_rate_instant" -> d.instantCount = expr(o.get("num_particles"));
                case "emitter_rate_steady" -> {
                    d.steadyRate = expr(o.get("spawn_rate"));
                    d.steadyMax = o.has("max_particles") ? expr(o.get("max_particles")) : Molang.constant(1000.0D);
                }
                case "emitter_local_space" -> {
                    d.localPos = o.has("position") && o.get("position").getAsBoolean();
                    d.localRot = o.has("rotation") && o.get("rotation").getAsBoolean();
                }
                case "emitter_shape_point" -> d.readShape(Shape.POINT, o);
                case "emitter_shape_sphere" -> d.readShape(Shape.SPHERE, o);
                case "emitter_shape_disc" -> d.readShape(Shape.DISC, o);
                case "emitter_shape_box" -> d.readShape(Shape.BOX, o);
                case "particle_lifetime_expression" -> d.lifetime = expr(o.get("max_lifetime"));
                case "particle_initial_speed" -> d.speed = expr(val);
                case "particle_motion_dynamic" -> {
                    if (o.has("linear_acceleration")) {
                        d.accel = exprs(o.get("linear_acceleration"), 3);
                    }
                    if (o.has("linear_drag_coefficient")) {
                        d.drag = expr(o.get("linear_drag_coefficient"));
                    }
                }
                case "particle_motion_parametric" -> {
                    if (o.has("relative_position")) {
                        d.param = exprs(o.get("relative_position"), 3);
                    }
                }
                case "particle_initial_spin" -> {
                    d.spinRot = o.has("rotation") ? expr(o.get("rotation")) : null;
                    d.spinRate = o.has("rotation_rate") ? expr(o.get("rotation_rate")) : null;
                }
                case "particle_appearance_billboard" -> d.readBillboard(o);
                case "particle_appearance_tinting" -> d.readTint(o);
                case "particle_appearance_lighting" -> d.lit = true;
                case "particle_kill_plane" -> {
                    if (val.isJsonArray() && val.getAsJsonArray().size() >= 4) {
                        JsonArray arr = val.getAsJsonArray();
                        d.kill = new double[] {arr.get(0).getAsDouble(), arr.get(1).getAsDouble(),
                                arr.get(2).getAsDouble(), arr.get(3).getAsDouble()};
                    }
                }
                case "particle_motion_collision" -> {
                    d.collision = true;
                    d.collisionEnabled = o.has("enabled") ? expr(o.get("enabled")) : null;
                    d.collisionRadius = o.has("collision_radius") ? o.get("collision_radius").getAsDouble() : 0.1D;
                    d.collisionDrag = o.has("collision_drag") ? o.get("collision_drag").getAsDouble() : 0.0D;
                    d.collisionRestitution = o.has("coefficient_of_restitution") ? o.get("coefficient_of_restitution").getAsDouble() : 0.0D;
                }
                case "particle_expire_if_in_blocks" -> {
                    if (val.isJsonArray()) {
                        for (JsonElement b : val.getAsJsonArray()) {
                            d.expireBlocks.add(b.getAsString());
                        }
                    }
                }
                default -> { }
            }
        }
        if (d.size == null) {
            d.size = new Molang.Expr[] {Molang.constant(1.0D), Molang.constant(1.0D)};
        }

        if (root.has("curves") && root.get("curves").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("curves").entrySet()) {
                JsonObject cv = e.getValue().getAsJsonObject();
                List<Double> nodes = new ArrayList<>();
                if (cv.has("nodes") && cv.get("nodes").isJsonArray()) {
                    for (JsonElement n : cv.getAsJsonArray("nodes")) {
                        nodes.add(n.isJsonObject() ? n.getAsJsonObject().get("value").getAsDouble() : n.getAsDouble());
                    }
                }
                double[] arr = new double[nodes.size()];
                for (int k = 0; k < arr.length; k++) {
                    arr[k] = nodes.get(k);
                }
                d.curves.add(new Curve(Molang.var(e.getKey()), cv.has("type") ? cv.get("type").getAsString() : "linear",
                        expr(cv.get("input")), expr(cv.get("horizontal_range")), arr));
            }
        }
        if (root.has("events") && root.get("events").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("events").entrySet()) {
                JsonObject ev = e.getValue().getAsJsonObject();
                if (ev.has("particle_effect")) {
                    String effect = ev.getAsJsonObject("particle_effect").get("effect").getAsString();
                    d.eventEffects.put(e.getKey(), effect.substring(effect.indexOf(':') + 1));
                }
            }
        }
        return d;
    }

    private void readShape(Shape s, JsonObject o) {
        this.shape = s;
        this.shapeOffset = o.has("offset") ? exprs(o.get("offset"), 3) : null;
        if (o.has("radius")) {
            this.radius = expr(o.get("radius"));
        }
        if (o.has("half_dimensions")) {
            this.half = exprs(o.get("half_dimensions"), 3);
        }
        if (o.has("plane_normal")) {
            JsonElement pn = o.get("plane_normal");
            if (pn.isJsonArray()) {
                this.planeNormal = exprs(pn, 3);
            } else {
                String axis = pn.getAsString().toLowerCase();
                this.planeNormal = new Molang.Expr[] {Molang.constant(axis.equals("x") ? 1 : 0),
                        Molang.constant(axis.equals("y") ? 1 : 0), Molang.constant(axis.equals("z") ? 1 : 0)};
            }
        }
        this.surfaceOnly = o.has("surface_only") && o.get("surface_only").getAsBoolean();
        if (o.has("direction")) {
            JsonElement dd = o.get("direction");
            if (dd.isJsonArray()) {
                this.dirMode = "custom";
                this.dir = exprs(dd, 3);
            } else {
                this.dirMode = dd.getAsString().toLowerCase();
            }
        }
    }

    private void readBillboard(JsonObject o) {
        this.size = exprs(o.get("size"), 2);
        if (o.has("facing_camera_mode")) {
            this.facing = o.get("facing_camera_mode").getAsString();
        }
        if (o.has("direction") && o.get("direction").isJsonObject()) {
            JsonObject dir = o.getAsJsonObject("direction");
            if (dir.has("mode") && dir.get("mode").getAsString().equals("custom") && dir.has("custom_direction")) {
                this.dirCustom = true;
                JsonArray a = dir.getAsJsonArray("custom_direction");
                this.customDir = new double[] {a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()};
            }
        }
        if (o.has("uv") && o.get("uv").isJsonObject()) {
            JsonObject u = o.getAsJsonObject("uv");
            this.texW = u.has("texture_width") ? u.get("texture_width").getAsDouble() : 1.0D;
            this.texH = u.has("texture_height") ? u.get("texture_height").getAsDouble() : 1.0D;
            if (u.has("flipbook")) {
                JsonObject f = u.getAsJsonObject("flipbook");
                this.flipbook = true;
                this.hasUv = true;
                this.fbBase = pair(f.get("base_UV"));
                this.fbSize = pair(f.get("size_UV"));
                this.fbStep = pair(f.get("step_UV"));
                this.fbFps = f.has("frames_per_second") ? f.get("frames_per_second").getAsDouble() : 1.0D;
                this.fbMax = f.has("max_frame") ? f.get("max_frame").getAsDouble() : 1.0D;
                this.fbStretch = f.has("stretch_to_lifetime") && f.get("stretch_to_lifetime").getAsBoolean();
                this.fbLoop = f.has("loop") && f.get("loop").getAsBoolean();
            } else if (u.has("uv")) {
                this.hasUv = true;
                this.uv = exprs(u.get("uv"), 2);
                this.uvSize = exprs(u.get("uv_size"), 2);
            }
        }
    }

    private static double[] pair(JsonElement e) {
        if (e != null && e.isJsonArray() && e.getAsJsonArray().size() >= 2) {
            return new double[] {e.getAsJsonArray().get(0).getAsDouble(), e.getAsJsonArray().get(1).getAsDouble()};
        }
        return new double[] {0, 0};
    }

    private void readTint(JsonObject o) {
        if (!o.has("color")) {
            return;
        }
        JsonElement col = o.get("color");
        if (col.isJsonArray()) {
            this.rgba = exprs(col, 4);
        } else if (col.isJsonObject()) {
            JsonObject co = col.getAsJsonObject();
            this.interpolant = co.has("interpolant") ? expr(co.get("interpolant")) : Molang.constant(0.0D);
            JsonElement g = co.get("gradient");
            List<Double> stopList = new ArrayList<>();
            List<Integer> colorList = new ArrayList<>();
            if (g != null && g.isJsonObject()) {
                List<Map.Entry<String, JsonElement>> entries = new ArrayList<>(g.getAsJsonObject().entrySet());
                entries.sort((a, b) -> Double.compare(Double.parseDouble(a.getKey()), Double.parseDouble(b.getKey())));
                for (Map.Entry<String, JsonElement> e : entries) {
                    stopList.add(Double.parseDouble(e.getKey()));
                    colorList.add(parseHex(e.getValue().getAsString()));
                }
            } else if (g != null && g.isJsonArray()) {
                int n = g.getAsJsonArray().size();
                for (int k = 0; k < n; k++) {
                    stopList.add(n == 1 ? 0.0D : (double) k / (n - 1));
                    colorList.add(parseHex(g.getAsJsonArray().get(k).getAsString()));
                }
            }
            this.stops = new double[stopList.size()];
            this.colors = new int[colorList.size()];
            for (int k = 0; k < this.stops.length; k++) {
                this.stops[k] = stopList.get(k);
                this.colors[k] = colorList.get(k);
            }
        }
    }
}
