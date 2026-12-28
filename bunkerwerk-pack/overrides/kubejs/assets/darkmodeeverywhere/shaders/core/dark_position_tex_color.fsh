#version 150

// Dunkle Menüs für Bunkerwerk. DivideFactor ist hier die Stärke (0 = unverändert, 1 = ganz dunkel), siehe config/darkmodeeverywhereshaders.json.
uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float DivideFactor;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    vec4 farbe = texture(Sampler0, texCoord0) * vertexColor;
    if (farbe.a == 0.0) discard;
    // Fast graue Flächen (Fenster, Plätze, Rahmen) werden zu dunklem Stahl, farbige Teile (Balken, Symbole) bleiben, wie sie sind.
    float hell = max(farbe.r, max(farbe.g, farbe.b));
    float satt = (hell - min(farbe.r, min(farbe.g, farbe.b))) / max(hell, 0.25);
    float licht = dot(farbe.rgb, vec3(0.299, 0.587, 0.114));
    // Die Kurve drückt helle Flächen stark und lässt Plätze noch dunkler erscheinen als die Fläche um sie.
    vec3 stahl = vec3(0.94, 1.0, 1.05) * (0.012 + 0.25 * licht * licht);
    stahl = mix(farbe.rgb, stahl, DivideFactor);
    farbe.rgb = mix(stahl, farbe.rgb, smoothstep(0.16, 0.42, satt));
    fragColor = farbe * ColorModulator;
}
