import assert from "node:assert/strict";

// Both audits use Android's actual destination enum, including local-only terrain lessons.
export function readExpeditionDestinations(source) {
  const body = source.match(/enum class ExpeditionDestination\([^\n]+\)\s*\{([^}]+)}/)?.[1];
  assert.ok(body, "Missing Android destination enum");
  const entries = [...body.matchAll(/\b(\w+)\(\s*"([a-z-]+)"(?:\s*,\s*(?:true|false))?\s*\)/g)];
  assert.ok(entries.length, "No Android dispatcher keys parsed");
  const byKey = new Map(entries.map(([, destination, key]) => [key, destination]));
  assert.equal(byKey.size, entries.length, "Duplicate Android dispatcher key");
  return byKey;
}
