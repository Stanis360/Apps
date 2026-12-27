#version 150

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;

out vec2 spot;
out vec3 toEye;
out float radius;
out float open;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    // Abstand zum Kern in Blöcken.
    spot = UV0;
    // Die Position zählt schon von der Kamera aus.
    toEye = Position;
    radius = Color.r * 255.0 * 0.5;
    open = Color.a;
}
