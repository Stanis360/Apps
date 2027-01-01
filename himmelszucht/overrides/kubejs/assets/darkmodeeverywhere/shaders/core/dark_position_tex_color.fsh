#version 150

// Eigene Fassung für Himmelszucht: Auch leicht bläuliche Grautöne werden dunkel, damit die Menüs von AE2 zum Rest passen.
// Kräftige Farben (Balken, Knöpfe, Symbole) bleiben, wie sie sind.

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform vec3 PerceptionScale;
uniform float DivideFactor;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    vec4 bild = texture(Sampler0, texCoord0) * vertexColor;
    if (bild.a == 0.0) {
        discard;
    }
    float hell = max(bild.r, max(bild.g, bild.b));
    float buntheit = hell - min(bild.r, min(bild.g, bild.b));
    float bunt = smoothstep(0.12, 0.40, buntheit);
    // Fast graue Flächen verlieren ihren Farbstich, sonst wirken sie abgedunkelt schmutzig.
    vec3 grau = mix(vec3(dot(bild.rgb, PerceptionScale)), bild.rgb, 0.5);
    // Dunklere Flächen noch etwas dunkler, damit man die Felder gut erkennt.
    grau *= mix(0.35, 1.1, dot(grau, PerceptionScale));
    bild.rgb = mix(grau / DivideFactor, bild.rgb, bunt);
    fragColor = bild * ColorModulator;
}
