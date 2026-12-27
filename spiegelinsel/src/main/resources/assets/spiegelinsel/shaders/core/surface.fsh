#version 150

uniform vec4 ColorModulator;
uniform float GameTime;

in vec2 spot;
in vec3 toEye;
in float radius;
in float open;

out vec4 fragColor;

const vec3 CYAN = vec3(0.42, 0.93, 1.0);
const vec3 LILAC = vec3(0.76, 0.6, 1.0);
const vec3 LIGHT = vec3(0.95, 1.0, 1.0);

// Feines Netz aus Licht, wie auf dem Grund eines Beckens.
float net(vec2 p, float t) {
    float sum = 0.0;
    for (int i = 0; i < 3; i++) {
        p += vec2(sin(p.y * 1.3 + t + float(i) * 1.9), cos(p.x * 1.2 - t * 0.8 + float(i) * 2.7)) * 0.55;
        sum += pow(1.0 - abs(sin(p.x + p.y * 0.6)), 7.0);
    }
    return sum / 3.0;
}

// Heller Kern mit weichem Schein. Aus der Ferne bleibt er mindestens ein Pixel breit.
float ring(float r, float at, float width, float pixel) {
    float d = abs(r - at);
    float line = 1.0 - smoothstep(width, width + max(pixel, 0.04), d);
    return line + 0.35 * exp(-d * d / (width * width * 22.0));
}

void main() {
    float r = length(spot);
    float seconds = GameTime * 1200.0;
    float pixel = fwidth(r) * 1.2;
    float n = r / radius;
    if (n > 1.35) {
        discard;
    }
    float grazing = pow(1.0 - abs(normalize(toEye).y), 3.0);
    float scale = 0.7 + radius / 30.0;
    float inside = 1.0 - smoothstep(0.97, 1.0, n);
    float web = net(spot * 0.75 / scale, seconds * 0.45);
    // Nach außen dünnt die Fläche aus, flach gesehen spiegelt sie stärker.
    float body = inside * (0.10 + 0.22 * grazing + 0.10 * n) + inside * web * (0.34 - 0.12 * n);
    float hue = 0.5 + 0.5 * sin(n * 5.0 - seconds * 0.35 + 0.8 * sin(atan(spot.y, spot.x) * 2.0 + seconds * 0.15));
    vec3 color = mix(CYAN, LILAC, hue);
    color = mix(color, LIGHT, web * 0.75);
    // Wellen laufen vom Kern nach außen.
    float waves = 0.0;
    for (int i = 0; i < 3; i++) {
        float f = fract(seconds / 9.0 + float(i) / 3.0);
        waves += ring(r, radius * f, (0.04 + 0.05 * f) * scale, pixel) * sin(f * 3.14159) * 0.55;
    }
    float rim = ring(r, radius, 0.13 * scale, pixel);
    rim += ring(r, radius * 0.88 + 0.25 * sin(seconds * 0.6), 0.05 * scale, pixel) * 0.6;
    // Der äußerste Ring besteht aus kurzen Strichen, die langsam wandern.
    float angle = atan(spot.y, spot.x) / 6.28318;
    float dash = smoothstep(0.42, 0.5, abs(fract(angle * 36.0 - seconds * 0.06) - 0.5) + 0.22);
    rim += ring(r, radius * 1.12, 0.07 * scale, pixel) * 0.65 * dash;
    float light = clamp(waves + rim, 0.0, 1.0);
    color = mix(color, LIGHT, light * 0.85);
    float alpha = clamp(body + light * 0.92, 0.0, 0.96) * open;
    if (alpha < 0.004) {
        discard;
    }
    fragColor = vec4(color, alpha) * ColorModulator;
}
