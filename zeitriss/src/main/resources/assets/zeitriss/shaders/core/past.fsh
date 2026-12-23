#version 150

uniform sampler2D Sampler0;
uniform vec3 Haze;
uniform float HazeStart;
uniform float HazeEnd;
uniform vec3 SkyLight;
uniform vec3 Lamp;

in vec4 vertexColor;
in vec2 texCoord0;
in float lamp;
in float away;

out vec4 fragColor;

void main() {
    vec4 texel = texture(Sampler0, texCoord0);
    if (texel.a < 0.1) {
        discard;
    }
    vec3 light = max(SkyLight, Lamp * lamp * lamp * 1.25);
    light = mix(light, SkyLight + Lamp * lamp * 0.35, 0.4);
    vec3 color = texel.rgb * vertexColor.rgb * light * 1.15;
    float haze = clamp((away - HazeStart) / (HazeEnd - HazeStart), 0.0, 1.0);
    haze = haze * haze * (3.0 - 2.0 * haze) * (1.0 - 0.55 * lamp * lamp);
    fragColor = vec4(mix(color, Haze, haze * 0.94), texel.a);
}
