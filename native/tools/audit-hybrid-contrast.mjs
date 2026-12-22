import assert from 'node:assert/strict';
import { readdirSync, readFileSync } from 'node:fs';

const theme = readFileSync(new URL('../app/src/main/java/com/ryaneid/atlascraft/nativev2/ui/AtlasTheme.kt', import.meta.url), 'utf8');
const constants = Object.fromEntries([...theme.matchAll(/val (hybrid\w+) = Color\(0xFF([0-9A-Fa-f]{6})\)/g)]
  .map(([, key, value]) => [key, value]));
const roles = [
  ['onPrimary', 'primary'], ['onPrimaryContainer', 'primaryContainer'], ['onSecondary', 'secondary'],
  ['onSecondaryContainer', 'secondaryContainer'], ['onTertiary', 'tertiary'],
  ['onTertiaryContainer', 'tertiaryContainer'], ['onBackground', 'background'], ['onSurface', 'surface'],
  ['onSurfaceVariant', 'primaryContainer'], ['onSurfaceVariant', 'surfaceVariant'], ['onSurfaceVariant', 'surface'], ['onError', 'error'],
  ['onErrorContainer', 'errorContainer'], ['primary', 'background'], ['primary', 'surface'],
  ['primary', 'surfaceVariant'], ['secondary', 'background'],
];

function resolve(raw) {
  if (raw === 'Color.White') return 'FFFFFF';
  return raw.match(/^Color\(0xFF([0-9a-f]{6})\)$/i)?.[1] ?? constants[raw];
}

function luminance(rgb) {
  assert.match(rgb, /^[0-9a-f]{6}$/i);
  const channels = rgb.match(/.{2}/g).map(x => parseInt(x, 16) / 255)
    .map(x => x <= 0.04045 ? x / 12.92 : ((x + 0.055) / 1.055) ** 2.4);
  return 0.2126 * channels[0] + 0.7152 * channels[1] + 0.0722 * channels[2];
}

function contrast(foreground, background) {
  const levels = [luminance(foreground), luminance(background)].sort((a, b) => b - a);
  return (levels[0] + 0.05) / (levels[1] + 0.05);
}

const records = [];
function check(label, foreground, background) {
  const ratio = contrast(foreground, background);
  records.push({ label, ratio });
  assert.ok(ratio >= 4.5, `${label}: ${ratio.toFixed(2)}:1 is below 4.5:1`);
}

const tints = [...theme.matchAll(/-> 0xFF([0-9a-f]{6}) to 0xFF([0-9a-f]{6})/gi)];
assert.equal(tints.length, 8);
for (const [index, kind] of ['light', 'dark'].entries()) {
  const body = theme.match(new RegExp(`${kind}ColorScheme\\(([\\s\\S]*?)\\n\\)`))?.[1] ?? '';
  const palette = Object.fromEntries([...body.matchAll(/(\w+) = (Color\.White|Color\(0x[0-9a-f]+\)|hybrid\w+)/gi)]
    .map(([, key, value]) => [key, resolve(value)]));
  for (const [fg, bg] of roles) check(`${kind} ${fg} on ${bg}`, palette[fg], palette[bg]);
  for (const [tile, row] of tints.entries()) {
    check(`${kind} title on topic tint ${tile + 1}`, palette.onSurface, row[index + 1]);
    check(`${kind} body on topic tint ${tile + 1}`, palette.onSurfaceVariant, row[index + 1]);
  }
}
const roomRoot = new URL('../app/src/main/java/com/ryaneid/atlascraft/nativev2/ui/rooms/', import.meta.url);
const controls = readFileSync(new URL('RoomControls.kt', roomRoot), 'utf8');
const opacity = Number(controls.match(/\.size\(104\.dp\)\.alpha\((\.[0-9]+)f\)/)?.[1]);
assert.ok(opacity > 0 && opacity < 1, 'Shared illustration opacity is audited');
function blend(base, art) {
  return base.match(/.{2}/g).map((hex, i) => Math.round(parseInt(hex, 16) * (1 - opacity)
    + parseInt(art.slice(i * 2, i * 2 + 2), 16) * opacity).toString(16).padStart(2, '0')).join('');
}
const roomFiles = readdirSync(roomRoot, { recursive: true }).filter(path => /Room\.kt$/.test(path));
assert.ok(roomFiles.length >= 2, 'Subject themes missing from audit');
for (const path of roomFiles) {
  const room = readFileSync(new URL(path.replaceAll('\\', '/'), roomRoot), 'utf8');
  const artName = room.match(/R\.drawable\.(art_\w+)/)?.[1];
  assert.ok(artName, 'Missing artwork for ' + path);
  const artwork = readFileSync(new URL('../app/src/main/res/drawable/' + artName + '.xml', import.meta.url), 'utf8');
  const artTints = [...artwork.matchAll(/(?:fillColor|strokeColor)="#([0-9a-f]{6})"/gi)].map(row => row[1]);
  assert.ok(artTints.length > 0, 'Missing solid illustration colors for ' + path);
  const palettes = [...room.matchAll(/(?:dark|light)\s*=\s*RoomColors\(([\s\S]*?)\n\s*\)/g)];
  assert.equal(palettes.length, 2, 'Missing light/dark tokens for ' + path);
  for (const [index, [, body]] of palettes.entries()) {
    const color = {};
    for (const [, role, background, ink] of body.matchAll(/(\w+) = tone\(0xFF([0-9a-f]{6}), 0xFF([0-9a-f]{6})\)/gi)) {
      color[role] = background;
      color['on' + role.charAt(0).toUpperCase() + role.slice(1)] = ink;
    }
    assert.equal(Object.keys(color).length, 14, 'Incomplete palette: ' + path);
    for (const [fg, bg] of roles) if (color[fg] && color[bg]) check(path + ' ' + index + ' ' + fg + ' on ' + bg, color[fg], color[bg]);
    for (const ink of artTints) {
      check(path + ' ' + index + ' hero text over ' + ink, color.onPrimaryContainer, blend(color.primaryContainer, ink));
    }
  }
}
const minimum = records.reduce((lower, next) => Math.min(lower, next.ratio), Number.POSITIVE_INFINITY);
console.log(`PASS: ${records.length} defined foreground/background pairs, minimum ${minimum.toFixed(2)}:1. Token verification, not an on-device accessibility audit.`);
