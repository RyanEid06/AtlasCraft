shader_type spatial;
render_mode unshaded, cull_disabled;

// NASA Earth Observatory, Blue Marble Next Generation, July 2004.
uniform sampler2D regional_albedo : source_color, filter_linear_mipmap, repeat_enable;

void fragment() {
    // Keep U continuous across the antimeridian. Texture wrapping supplies the seam.
    float texel_y = 0.5 / float(textureSize(regional_albedo, 0).y);
    vec2 coordinates = vec2(UV.x, clamp(UV.y, texel_y, 1.0 - texel_y));
    vec3 measured_color = texture(regional_albedo, coordinates).rgb;
    // Dry-land weight, multiplied by the palette's existing faded frame.
    float weight = clamp(UV2.x * UV2.y, 0.0, 1.0) * 0.74;
    ALBEDO = mix(COLOR.rgb, measured_color, weight);
}
