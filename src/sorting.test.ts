import { test } from 'node:test';
import assert from 'node:assert/strict';
import { orderFromImport, parseImport } from './sorting.ts';
import type { Channel } from '../shared/types.ts';

const channels: Channel[] = [
  { id: 1, name: 'Alpha', number: 1, numberSource: 'exact' },
  { id: 2, name: 'Beta', number: 2, numberSource: 'exact' },
];

test('farklı TV veya ekran okumalarının çakışan kimlikleri yanlış kanala bağlanmaz', () => {
  const entries = parseImport(JSON.stringify({ order: [1, 2], channels: [{ id: 1, name: 'Beta' }, { id: 2, name: 'Alpha' }] }));
  assert.deepEqual(orderFromImport(entries, channels).order, [2, 1]);
});

test('aynı TV hedef sırası kimlik ve adla geri yüklenir', () => {
  const entries = parseImport(JSON.stringify({ order: [2, 1], channels }));
  assert.deepEqual(orderFromImport(entries, channels).order, [2, 1]);
});

test('yalnız kimlik içeren eski sıra dosyaları desteklenir', () => {
  assert.deepEqual(orderFromImport(parseImport('{"order":[2,1]}'), channels).order, [2, 1]);
});

test('Android CSV çıktısındaki tırnak, ayraç ve çok satırlı adlar korunur', () => {
  const entries = parseImport('\uFEFFsira;yeni_numara;kanal_adi;kanal_id;eski_numara;sifreli\r\n1;1;"News; ""World""\nHD";12;5;evet\r\n');
  assert.deepEqual(entries, [{ id: 12, name: 'News; "World"\nHD' }]);
});

test('boş veya kapanmamış CSV reddedilir', () => {
  assert.throws(() => parseImport('  '), /boş/);
  assert.throws(() => parseImport('name;id\n"Unclosed;1'), /tırnak/);
});
