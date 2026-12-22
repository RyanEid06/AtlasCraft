shader_type spatial;
render_mode unshaded, cull_disabled;

uniform bool motion = false;

void fragment() {
    // A small glint follows the traced centerline; it does not encode hydrological direction.
    float along = UV.y;
    float t = motion ? TIME : 0.0;
    float wave = pow(max(0.0, sin(along * 6.0 - t * 2.0 + UV.x * 3.0)), 7.0);
    float bank = smoothstep(0.66, 1.0, abs(2.0 * UV.x - 1.0));
    vec3 water = mix(COLOR.rgb, vec3(0.68, 0.92, 0.98), 0.30 * wave);
    ALBEDO = mix(water, vec3(0.025, 0.18, 0.26), 0.70 * bank);
}
