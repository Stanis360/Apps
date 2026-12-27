#version 150

#moj_import <light.glsl>
#moj_import <fog.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;
uniform float PlaneY;

out float vertexDistance;
out vec4 vertexColor;
out vec3 light;
out float lamp;
out vec2 texCoord0;
out vec3 local;
out float depth;

void main() {
    vec4 view = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * view;
    vertexDistance = fog_distance(view.xyz, FogShape);
    vertexColor = Color;
    light = minecraft_sample_lightmap(Sampler2, UV2).rgb;
    lamp = float(UV2.x) / 240.0;
    texCoord0 = UV0;
    local = Position;
    // Abstand zur Spiegelfläche, darunter positiv.
    depth = PlaneY - Position.y;
}
