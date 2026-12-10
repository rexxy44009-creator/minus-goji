package com.example.gojimz.particle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * A small Molang interpreter, enough for the Bedrock particle files: arithmetic, comparisons, && ||,
 * ternary (with or without else), assignments, ';' sequences and the math.* functions they use.
 * Trigonometry works in degrees like Molang does.
 */
public final class Molang {
    public interface Expr {
        double eval(Ctx c);
    }

    /** Variable storage for one emitter or one particle. */
    public static final class Ctx {
        public double[] v;

        public Ctx(int size) {
            this.v = new double[Math.max(size, 8)];
        }

        public Ctx copy() {
            Ctx c = new Ctx(this.v.length);
            System.arraycopy(this.v, 0, c.v, 0, this.v.length);
            return c;
        }

        public double get(int i) {
            return i < this.v.length ? this.v[i] : 0.0D;
        }

        public void set(int i, double value) {
            if (i >= this.v.length) {
                this.v = Arrays.copyOf(this.v, Math.max(i + 1, this.v.length * 2));
            }
            this.v[i] = value;
        }
    }

    private static final Map<String, Integer> VARS = new HashMap<>();
    private static final Map<String, Expr> CACHE = new HashMap<>();

    public static final int PARTICLE_AGE = var("particle_age");
    public static final int PARTICLE_LIFETIME = var("particle_lifetime");
    public static final int[] PARTICLE_RANDOM = {var("particle_random_1"), var("particle_random_2"),
            var("particle_random_3"), var("particle_random_4")};
    public static final int EMITTER_AGE = var("emitter_age");
    public static final int EMITTER_LIFETIME = var("emitter_lifetime");
    public static final int[] EMITTER_RANDOM = {var("emitter_random_1"), var("emitter_random_2"),
            var("emitter_random_3"), var("emitter_random_4")};

    private Molang() {}

    public static int size() {
        return VARS.size();
    }

    private static String normalize(String raw) {
        String s = raw.toLowerCase();
        if (s.startsWith("variable.")) {
            return s.substring(9);
        }
        if (s.startsWith("v.")) {
            return s.substring(2);
        }
        if (s.startsWith("temp.")) {
            return "t." + s.substring(5);
        }
        if (s.startsWith("query.")) {
            return "q." + s.substring(6);
        }
        return s;
    }

    public static int var(String raw) {
        String key = normalize(raw);
        Integer idx = VARS.get(key);
        if (idx == null) {
            idx = VARS.size();
            VARS.put(key, idx);
        }
        return idx;
    }

    public static Expr constant(double value) {
        return c -> value;
    }

    public static Expr compile(String src) {
        Expr cached = CACHE.get(src);
        if (cached == null) {
            cached = new Parser(src).parse();
            CACHE.put(src, cached);
        }
        return cached;
    }

    private static double rnd() {
        return ThreadLocalRandom.current().nextDouble();
    }

    private static double function(String name, double[] a) {
        double a0 = a.length > 0 ? a[0] : 0.0D;
        double a1 = a.length > 1 ? a[1] : 0.0D;
        double a2 = a.length > 2 ? a[2] : 0.0D;
        switch (name) {
            case "math.random":
                return a0 + rnd() * (a1 - a0);
            case "math.clamp":
                return Math.max(a1, Math.min(a2, a0));
            case "math.pow":
                return Math.pow(a0, a1);
            case "math.lerp":
                return a0 + (a1 - a0) * a2;
            case "math.sin":
                return Math.sin(Math.toRadians(a0));
            case "math.cos":
                return Math.cos(Math.toRadians(a0));
            case "math.exp":
                return Math.exp(a0);
            case "math.sqrt":
                return a0 < 0 ? 0.0D : Math.sqrt(a0);
            case "math.max":
                return Math.max(a0, a1);
            case "math.min":
                return Math.min(a0, a1);
            case "math.floor":
                return Math.floor(a0);
            case "math.ceil":
                return Math.ceil(a0);
            case "math.round":
                return Math.round(a0);
            case "math.trunc":
                return a0 < 0 ? Math.ceil(a0) : Math.floor(a0);
            case "math.abs":
                return Math.abs(a0);
            case "math.mod":
                return a1 == 0.0D ? 0.0D : a0 % a1;
            case "math.atan2":
                return Math.toDegrees(Math.atan2(a0, a1));
            case "math.random_integer":
                return Math.floor(a0 + rnd() * (a1 - a0 + 1));
            default:
                return 0.0D;
        }
    }

    private static final class Parser {
        private final String s;
        private int i;

        Parser(String s) {
            this.s = s;
        }

        Expr parse() {
            List<Expr> statements = new ArrayList<>();
            skip();
            while (i < s.length()) {
                statements.add(statement());
                skip();
                if (i < s.length() && s.charAt(i) == ';') {
                    i++;
                    skip();
                } else {
                    break;
                }
            }
            if (statements.isEmpty()) {
                return c -> 0.0D;
            }
            if (statements.size() == 1) {
                return statements.get(0);
            }
            Expr[] all = statements.toArray(new Expr[0]);
            return c -> {
                double r = 0.0D;
                for (Expr e : all) {
                    r = e.eval(c);
                }
                return r;
            };
        }

        private void skip() {
            while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
                i++;
            }
        }

        private boolean peek(char ch) {
            return i < s.length() && s.charAt(i) == ch;
        }

        private boolean peek2(String two) {
            return s.startsWith(two, i);
        }

        private String ident() {
            if (i >= s.length() || !(Character.isLetter(s.charAt(i)) || s.charAt(i) == '_')) {
                return null;
            }
            int start = i;
            while (i < s.length() && (Character.isLetterOrDigit(s.charAt(i)) || s.charAt(i) == '_' || s.charAt(i) == '.')) {
                i++;
            }
            return s.substring(start, i);
        }

        private Expr statement() {
            if (s.startsWith("return", i) && (i + 6 >= s.length() || !Character.isLetterOrDigit(s.charAt(i + 6)))) {
                i += 6;
                skip();
            }
            int save = i;
            String id = ident();
            if (id != null) {
                skip();
                if (peek('=') && !peek2("==")) {
                    i++;
                    Expr rhs = ternary();
                    int idx = var(id);
                    return c -> {
                        double value = rhs.eval(c);
                        c.set(idx, value);
                        return value;
                    };
                }
            }
            i = save;
            return ternary();
        }

        private Expr ternary() {
            Expr cond = or();
            skip();
            if (peek('?')) {
                i++;
                Expr a = ternary();
                skip();
                Expr b = null;
                if (peek(':')) {
                    i++;
                    b = ternary();
                }
                final Expr elseExpr = b;
                return c -> cond.eval(c) != 0.0D ? a.eval(c) : (elseExpr == null ? 0.0D : elseExpr.eval(c));
            }
            return cond;
        }

        private Expr or() {
            Expr left = and();
            skip();
            while (peek2("||")) {
                i += 2;
                Expr l = left;
                Expr r = and();
                left = c -> (l.eval(c) != 0.0D || r.eval(c) != 0.0D) ? 1.0D : 0.0D;
                skip();
            }
            return left;
        }

        private Expr and() {
            Expr left = cmp();
            skip();
            while (peek2("&&")) {
                i += 2;
                Expr l = left;
                Expr r = cmp();
                left = c -> (l.eval(c) != 0.0D && r.eval(c) != 0.0D) ? 1.0D : 0.0D;
                skip();
            }
            return left;
        }

        private Expr cmp() {
            Expr left = add();
            skip();
            String op = null;
            if (peek2("==") || peek2("!=") || peek2("<=") || peek2(">=")) {
                op = s.substring(i, i + 2);
                i += 2;
            } else if (peek('<') || peek('>')) {
                op = String.valueOf(s.charAt(i));
                i++;
            }
            if (op == null) {
                return left;
            }
            Expr l = left;
            Expr r = add();
            switch (op) {
                case "==":
                    return c -> l.eval(c) == r.eval(c) ? 1.0D : 0.0D;
                case "!=":
                    return c -> l.eval(c) != r.eval(c) ? 1.0D : 0.0D;
                case "<=":
                    return c -> l.eval(c) <= r.eval(c) ? 1.0D : 0.0D;
                case ">=":
                    return c -> l.eval(c) >= r.eval(c) ? 1.0D : 0.0D;
                case "<":
                    return c -> l.eval(c) < r.eval(c) ? 1.0D : 0.0D;
                default:
                    return c -> l.eval(c) > r.eval(c) ? 1.0D : 0.0D;
            }
        }

        private Expr add() {
            Expr left = mul();
            skip();
            while (peek('+') || peek('-')) {
                char op = s.charAt(i++);
                Expr l = left;
                Expr r = mul();
                left = op == '+' ? c -> l.eval(c) + r.eval(c) : c -> l.eval(c) - r.eval(c);
                skip();
            }
            return left;
        }

        private Expr mul() {
            Expr left = unary();
            skip();
            while (peek('*') || peek('/')) {
                char op = s.charAt(i++);
                Expr l = left;
                Expr r = unary();
                if (op == '*') {
                    left = c -> l.eval(c) * r.eval(c);
                } else {
                    left = c -> {
                        double d = r.eval(c);
                        return d == 0.0D ? 0.0D : l.eval(c) / d;
                    };
                }
                skip();
            }
            return left;
        }

        private Expr unary() {
            skip();
            if (peek('-')) {
                i++;
                Expr e = unary();
                return c -> -e.eval(c);
            }
            if (peek('+')) {
                i++;
                return unary();
            }
            if (peek('!')) {
                i++;
                Expr e = unary();
                return c -> e.eval(c) == 0.0D ? 1.0D : 0.0D;
            }
            return primary();
        }

        private Expr primary() {
            skip();
            if (peek('(')) {
                i++;
                Expr e = ternary();
                skip();
                if (peek(')')) {
                    i++;
                }
                return e;
            }
            if (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) {
                int start = i;
                while (i < s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i) == '.')) {
                    i++;
                }
                double value;
                try {
                    value = Double.parseDouble(s.substring(start, i));
                } catch (NumberFormatException ex) {
                    value = 0.0D;
                }
                return constant(value);
            }
            String id = ident();
            if (id == null) {
                i = s.length();   // unparseable rest: give up
                return c -> 0.0D;
            }
            String lower = id.toLowerCase();
            skip();
            if (peek('(')) {
                i++;
                List<Expr> args = new ArrayList<>();
                skip();
                while (i < s.length() && !peek(')')) {
                    args.add(ternary());
                    skip();
                    if (peek(',')) {
                        i++;
                        skip();
                    } else {
                        break;
                    }
                }
                if (peek(')')) {
                    i++;
                }
                Expr[] arr = args.toArray(new Expr[0]);
                return c -> {
                    double[] values = new double[arr.length];
                    for (int k = 0; k < arr.length; k++) {
                        values[k] = arr[k].eval(c);
                    }
                    return function(lower, values);
                };
            }
            if (lower.equals("math.pi")) {
                return constant(Math.PI);
            }
            if (lower.startsWith("q.") || lower.startsWith("query.")) {
                return c -> 0.0D;
            }
            int idx = var(id);
            return c -> c.get(idx);
        }
    }
}
