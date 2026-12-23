#version 150

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float Loose;

out vec4 vertexColor;
out vec2 texCoord0;
out float lamp;
out float away;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    // Fliegende Blöcke bringen keine fertige Schattierung mit.
    float shade = 0.72 + 0.28 * Normal.y - 0.08 * abs(Normal.x);
    vertexColor = vec4(Color.rgb * mix(1.0, shade, Loose), Color.a);
    texCoord0 = UV0;
    lamp = clamp(float(UV2.x) / 240.0, 0.0, 1.0);
    // Dunst zählt ab dem Riss, nicht ab dem Auge. So sieht die Ferne aus jeder Entfernung gleich aus.
    away = length(Position.xz * vec2(0.55, 1.0));
}
