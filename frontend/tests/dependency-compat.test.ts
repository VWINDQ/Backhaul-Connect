import { it, expect } from 'vitest';
import { createRequire } from 'node:module';
import { readFileSync } from 'node:fs';

it('patched Tailwind removes the vulnerable archive installer and preserves native scanner behavior', () => {
  const require = createRequire(import.meta.url);
  const fromOxide = createRequire(require.resolve('@tailwindcss/oxide'));
  const metadata = fromOxide('./package.json');
  expect(metadata.version).toBe('4.1.18');
  expect(metadata.dependencies?.tar).toBeUndefined();
  expect(metadata.scripts?.postinstall).toBeUndefined();
  const lock = JSON.parse(readFileSync('package-lock.json', 'utf8'));
  expect(Object.keys(lock.packages).some((path) => /(?:^|\/)node_modules\/tar$/.test(path))).toBe(false);
  // Exercise the replacement's real native API, not only package metadata/audit output.
  const { Scanner } = require('@tailwindcss/oxide');
  const scanner = new Scanner({ sources: [] });
  expect(scanner.scanFiles([{ content: '<div class="bg-red-500 p-4">ไทย</div>', extension: 'html' }]))
    .toEqual(expect.arrayContaining(['bg-red-500', 'p-4']));
});
