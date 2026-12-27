#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform float Reveal;
uniform float Time;

in float vertexDistance;
in vec4 vertexColor;
in vec3 light;
in float lamp;
in vec2 texCoord0;
in vec3 local;
in float depth;

out vec4 fragColor;

const vec3 LUMA = vec3(0.299, 0.587, 0.114);

void main() {
    vec4 texel = texture(Sampler0, texCoord0);
    if (texel.a < 0.1) {
        discard;
    }
    // Das Bild wächst von der Spiegelfläche nach unten, mit ausgefranstem Rand.
    vec3 cell = floor(local * 2.0 + 0.01);
    float edge = Reveal - depth - 2.0 * fract(sin(dot(cell, vec3(12.99, 78.23, 37.72))) * 43758.55);
    if (edge < 0.0) {
        discard;
    }
    vec3 color = texel.rgb * vertexColor.rgb;
    float luma = dot(color, LUMA);
    // Jede Farbe wird zu ihrem Gegenteil, die Helligkeit bleibt.
    vec3 opposite = clamp(2.0 * luma - color, 0.0, 1.0);
    opposite = mix(vec3(dot(opposite, LUMA)), opposite, 1.6);
    vec3 violet = luma * vec3(0.86, 0.78, 1.65) + vec3(0.02, 0.01, 0.06);
    color = mix(opposite, violet, 0.38) * 1.42;
    // Nah an der Fläche rosig, in der Tiefe kühl. So bekommt auch eine eintönige Insel einen Verlauf.
    color *= mix(vec3(1.16, 0.96, 1.04), vec3(0.88, 1.02, 1.08), smoothstep(2.0, 34.0, depth));
    // Unter der echten Insel ist es dunkel, das Spiegelbild leuchtet darum von selbst, Lampen leuchten kräftig.
    vec3 lit = max(light * 1.08, vec3(0.74, 0.7, 0.9));
    color *= lit;
    color += smoothstep(0.86, 1.0, lamp) * luma * vec3(0.05, 0.55, 0.6);
    // Wellen laufen langsam über die Insel.
    float wave = sin(depth * 0.55 - Time * 0.05 + sin(local.x * 0.2 + Time * 0.02) + sin(local.z * 0.23)) * 0.5 + 0.5;
    // Die Spiegelfläche wirft ihr Licht auf das, was gleich darunter hängt.
    color += exp(-max(depth, 0.0) * 0.28) * (0.35 + luma) * vec3(0.12, 0.26, 0.3);
    color += pow(wave, 12.0) * vec3(0.05, 0.13, 0.16);
    color = mix(vec3(0.6, 1.0, 1.0), color, clamp(edge * 0.6, 0.0, 1.0));
    fragColor = linear_fog(vec4(clamp(color, 0.0, 1.0), 1.0) * ColorModulator, vertexDistance, FogStart, FogEnd, FogColor);
}
