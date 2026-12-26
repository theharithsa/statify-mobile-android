package com.statify.app;

/** Colour pairs, cloud palette and shape parameters in the order used by universe.frag. */
final class SpaceScene {
    final String name;
    final int kind;
    final float[] values;

    private SpaceScene(String name, int kind, float... values) {
        this.name = name;
        this.kind = kind;
        this.values = values;
    }

    static SpaceScene forKey(String key) {
        switch (key == null ? "" : key) {
            case "sun": return new SpaceScene("sun", 1,
                    1f, 0.66f, 0.2f, 0.72f, 0.12f, 0.01f, 0.3f, 0.22f, 0.1f, 0.62f, 0.21f, 0.08f,
                    0.35f, 0f, 0f, 0f);
            case "blue-star": return new SpaceScene("blue-star", 1,
                    0.5f, 0.76f, 1f, 0.03f, 0.16f, 0.8f, 0.1f, 0.42f, 0.75f, 0.16f, 0.16f, 0.52f,
                    0.12f, 0f, 0f, 0f);
            case "red-star": return new SpaceScene("red-star", 1,
                    1f, 0.42f, 0.18f, 0.42f, 0.03f, 0.01f, 0.42f, 0.14f, 0.1f, 0.55f, 0.08f, 0.07f,
                    0.55f, 0f, 0f, 0f);
            case "mercury": return new SpaceScene("mercury", 2,
                    0.62f, 0.56f, 0.5f, 0.27f, 0.24f, 0.22f, 0.28f, 0.28f, 0.3f, 0.5f, 0.3f, 0.18f,
                    1f, 0f, 0f, 0f);
            case "venus": return new SpaceScene("venus", 3,
                    0.98f, 0.86f, 0.6f, 0.74f, 0.5f, 0.24f, 0.42f, 0.33f, 0.14f, 0.6f, 0.28f, 0.09f,
                    7f, 9f, 0.6f, 0f);
            case "earth": return new SpaceScene("earth", 2,
                    0.55f, 0.75f, 1f, 0.02f, 0.12f, 0.34f, 0.05f, 0.4f, 0.52f, 0.08f, 0.24f, 0.5f,
                    0f, 0f, 0.9f, 1f);
            case "moon": return new SpaceScene("moon", 2,
                    0.8f, 0.78f, 0.74f, 0.32f, 0.31f, 0.32f, 0.2f, 0.3f, 0.42f, 0.26f, 0.24f, 0.32f,
                    1f, 0f, 0f, 0f);
            case "mars": return new SpaceScene("mars", 2,
                    0.86f, 0.44f, 0.22f, 0.4f, 0.16f, 0.08f, 0.38f, 0.2f, 0.14f, 0.66f, 0.2f, 0.06f,
                    0.16f, 1f, 0.35f, 0f);
            case "jupiter": return new SpaceScene("jupiter", 3,
                    0.96f, 0.86f, 0.7f, 0.6f, 0.34f, 0.19f, 0.36f, 0.28f, 0.2f, 0.62f, 0.25f, 0.1f,
                    21f, 7f, 0.7f, 0.25f);
            case "saturn": return new SpaceScene("saturn", 4,
                    0.96f, 0.83f, 0.6f, 0.72f, 0.53f, 0.32f, 0.28f, 0.3f, 0.28f, 0.58f, 0.32f, 0.12f,
                    0f, 0f, 0f, 0f);
            case "uranus": return new SpaceScene("uranus", 3,
                    0.7f, 0.93f, 0.95f, 0.42f, 0.74f, 0.8f, 0.1f, 0.5f, 0.56f, 0.08f, 0.3f, 0.44f,
                    4f, 2f, 0.6f, 0f);
            case "neptune": return new SpaceScene("neptune", 3,
                    0.36f, 0.6f, 0.98f, 0.08f, 0.2f, 0.62f, 0.06f, 0.34f, 0.7f, 0.1f, 0.14f, 0.5f,
                    8f, 5f, 0.6f, 0.7f);
            case "nebula": return new SpaceScene("nebula", 5,
                    0.05f, 0.43f, 0.55f, 0.62f, 0.21f, 0.08f, 0.05f, 0.43f, 0.55f, 0.62f, 0.21f, 0.08f,
                    0f, 0f, 0f, 0f);
            case "nebula-rose": return new SpaceScene("nebula-rose", 5,
                    0.75f, 0.2f, 0.34f, 0.16f, 0.22f, 0.56f, 0.82f, 0.24f, 0.36f, 0.14f, 0.24f, 0.58f,
                    1f, 0f, 0f, 0f);
            case "nebula-gold": return new SpaceScene("nebula-gold", 5,
                    0.8f, 0.52f, 0.18f, 0.08f, 0.36f, 0.44f, 0.86f, 0.52f, 0.16f, 0.07f, 0.36f, 0.46f,
                    1f, 0f, 0f, 0f);
            case "galaxy": return new SpaceScene("galaxy", 6,
                    0.48f, 0.66f, 1f, 1f, 0.8f, 0.52f, 0.16f, 0.28f, 0.58f, 0.34f, 0.2f, 0.44f,
                    0f, 0f, 0f, 0f);
            case "milky-way": return new SpaceScene("milky-way", 9,
                    0.95f, 0.84f, 0.7f, 0.34f, 0.34f, 0.5f, 0.22f, 0.24f, 0.36f, 0.34f, 0.24f, 0.2f,
                    0f, 0f, 0f, 0f);
            case "comet": return new SpaceScene("comet", 7,
                    0.92f, 0.88f, 0.76f, 0.24f, 0.58f, 1f, 0.1f, 0.4f, 0.56f, 0.16f, 0.2f, 0.46f,
                    0f, 0f, 0f, 0f);
            case "black-hole": return new SpaceScene("black-hole", 8,
                    1f, 0.86f, 0.62f, 0.92f, 0.34f, 0.08f, 0.3f, 0.14f, 0.08f, 0.5f, 0.14f, 0.05f,
                    0f, 0f, 0f, 0f);
            case "voyager": return new SpaceScene("voyager", 10,
                    0.8f, 0.85f, 1f, 0.3f, 0.3f, 0.4f, 0.1f, 0.32f, 0.46f, 0.3f, 0.2f, 0.38f,
                    0f, 0f, 0f, 0f);
            case "station": return new SpaceScene("station", 10,
                    0.8f, 0.85f, 1f, 0.3f, 0.3f, 0.4f, 0.08f, 0.4f, 0.58f, 0.52f, 0.26f, 0.1f,
                    0f, 0f, 0f, 0f);
            default: return forKey("nebula");
        }
    }

    static float seedOf(String id) {
        int x = 0x811c9dc5 ^ 36;
        for (int i = 0; i < id.length(); i++) x = (x ^ id.charAt(i)) * 16777619;
        x ^= x >>> 16;
        x *= 0x85ebca6b;
        x ^= x >>> 13;
        x *= 0xc2b2ae35;
        x ^= x >>> 16;
        return (Integer.toUnsignedLong(x) % 9973) / 9973f;
    }
}
