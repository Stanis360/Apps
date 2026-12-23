#version 150

uniform sampler2D Sampler0;
uniform float Pass;
uniform vec2 Size;
uniform float Time;
uniform float Open;
uniform float Unrest;
uniform float Flash;
uniform float Cells;
uniform vec3 Tint;

in vec2 spot;

out vec4 fragColor;

float hash(vec3 p) {
    return fract(sin(dot(p, vec3(127.1, 311.7, 74.7))) * 43758.5453);
}

float noise(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i), hash(i + vec3(1, 0, 0)), f.x), mix(hash(i + vec3(0, 1, 0)), hash(i + vec3(1, 1, 0)), f.x), f.y),
            mix(mix(hash(i + vec3(0, 0, 1)), hash(i + vec3(1, 0, 1)), f.x), mix(hash(i + vec3(0, 1, 1)), hash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

float cloud(vec3 p) {
    return noise(p) * 0.6 + noise(p * 2.1 + 7.0) * 0.27 + noise(p * 4.3 + 19.0) * 0.13;
}

void main() {
    // Der Rand besteht aus Pixeln in Blockgröße, damit er zur Welt passt.
    vec2 cell = (floor(spot * Cells) + 0.5) / Cells;
    // Geschlossen ein schmaler Spalt, offen ein Kreis.
    vec2 shape = vec2(mix(0.035, 1.0, pow(Open, 1.3)), mix(0.55, 1.0, Open));
    vec2 q = cell / shape;
    float ring = length(q);
    vec2 around = q / max(ring, 0.001);
    float wild = 0.10 + 0.22 * Unrest;
    float edge = 1.0 + (cloud(vec3(around * 2.4, Time * (0.35 + 1.1 * Unrest))) - 0.55) * wild * 2.0;
    float d = ring / edge;

    vec3 hot = mix(Tint, vec3(1.0, 0.25, 0.12), smoothstep(0.6, 1.0, Unrest) * 0.75);
    vec3 bright = mix(hot, vec3(1.0), 0.72);

    if (Pass < 0.5) {
        if (d > 1.0) {
            discard;
        }
        float rim = smoothstep(0.62, 1.0, d);
        vec2 bend = around * rim * rim * 0.045 + (vec2(cloud(vec3(spot * 3.0, Time * 0.6)), cloud(vec3(spot * 3.0 + 9.0, Time * 0.6))) - 0.5) * (0.006 + 0.03 * Unrest * Unrest);
        vec2 at = gl_FragCoord.xy / Size + bend * vec2(Size.y / Size.x, 1.0);
        vec3 color = texture(Sampler0, clamp(at, 0.001, 0.999)).rgb;
        // Am Rand laufen die Farben auseinander.
        color.r = mix(color.r, texture(Sampler0, clamp(at + around * 0.006 * rim, 0.001, 0.999)).r, rim);
        color.b = mix(color.b, texture(Sampler0, clamp(at - around * 0.006 * rim, 0.001, 0.999)).b, rim);
        // Wirbel aus Licht am Rand
        float angle = atan(around.y, around.x);
        float swirl = cloud(vec3(around * 3.0 + d * 2.0, Time * 0.5 - d * 3.0));
        float veil = smoothstep(0.7, 1.0, d) * (0.45 + 0.75 * swirl);
        color = mix(color, hot * (0.7 + swirl), clamp(veil, 0.0, 0.92));
        // Risse im Bild, wenn es gefährlich wird
        float crack = abs(noise(vec3(cell * 4.5, floor(Time * 4.0) * 0.37)) - 0.5);
        float cracks = (1.0 - smoothstep(0.0, 0.035, crack)) * smoothstep(0.55, 1.0, Unrest);
        color = mix(color, bright, cracks * 0.8);
        color = mix(color, bright, smoothstep(0.93, 0.985, d));
        // Fast geschlossen ist alles nur Licht.
        color = mix(mix(bright, hot, smoothstep(0.1, 0.85, d + 0.35 * (swirl - 0.5))), color, smoothstep(0.05, 0.4, Open));
        fragColor = vec4(mix(color, vec3(1.0), Flash), 1.0);
    } else {
        // Leuchten um den Riss. Deckt etwas ab, damit es auch vor hellem Himmel farbig bleibt.
        float outside = max(ring - edge * 0.97, 0.0);
        float reach = 0.16 + 0.12 * Unrest + 0.5 * Flash;
        float glow = exp(-outside / reach * (0.6 + 0.6 * (1.0 - Open)) * mix(6.0, 1.0, smoothstep(0.0, 0.5, Open)));
        float wisps = cloud(vec3(around * 3.5, ring * 2.5 - Time * 0.9));
        glow *= 0.35 + 0.9 * wisps * wisps;
        glow *= 1.0 - smoothstep(1.35, 1.6, length(spot));
        if (d <= 1.0 && Pass < 1.5) {
            glow = 0.0;
        }
        vec3 light = hot * glow * (0.55 + 0.45 * Open) + bright * pow(glow, 3.0) * 0.4;
        fragColor = vec4(light, clamp(glow * 0.75, 0.0, 1.0));
    }
}
