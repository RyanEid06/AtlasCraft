shader_type spatial;
render_mode unshaded, cull_disabled;

uniform bool motion = false;

void fragment() {
    // A small glint travels toward increasing centerline distance, not across land.
    float along = UV.y;
    float t = motion ? TIME : 0.0;
    float wave = pow(max(0.0, sin(along * 6.0 - t * 2.0 + UV.x * 3.0)), 7.0);
    ALBEDO = mix(COLOR.rgb, vec3(0.58, 0.86, 0.92), 0.22 * wave);
}
