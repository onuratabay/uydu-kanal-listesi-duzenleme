import { test } from 'node:test';
import assert from 'node:assert/strict';
import type { Channel } from '../shared/types.ts';
import { compareRows, deletionCompleted, deletionCountMatches, mergeScrambled } from './executor.ts';
import { parseScreen } from './uiDump.ts';

const ch = (id: number, number: number, name: string): Channel => ({ id, number, name, numberSource: 'exact' });

// TV'de görülen durum: 69 boş, 70'i iki kanal kullanıyor
const channels = [ch(4504, 68, 'DOST TV'), ch(4507, 70, 'DT61420UHD REPLACEMENT'), ch(4508, 70, 'DT9502R'), ch(4509, 71, 'DT9505R')];

test('silme onayında kanal sayısı tam olarak eşleşmeli', () => {
  assert.equal(deletionCountMatches('1 kanal silinsin mi?', 1), true);
  assert.equal(deletionCountMatches('10 kanal silinsin mi?', 1), false);
  assert.equal(deletionCountMatches('21 kanal silinsin mi?', 1), false);
  assert.equal(deletionCountMatches('12 channels will be deleted', 12), true);
  assert.equal(deletionCountMatches(null, 1), false);
  assert.equal(deletionCountMatches('1 / 10 kanal', 1), false);
});

test('silme yalnızca sıfır seçimli silme ekranına dönünce doğrulanır', () => {
  const screen = parseScreen('<hierarchy/>');
  assert.equal(deletionCompleted(screen), false);
  assert.equal(deletionCompleted({ ...screen, kind: 'message', deleteCount: 0 }), false);
  assert.equal(deletionCompleted({ ...screen, kind: 'delete', deleteCount: 2 }), false);
  assert.equal(deletionCompleted({ ...screen, kind: 'delete', deleteCount: null }), false);
  assert.equal(deletionCompleted({ ...screen, kind: 'delete', deleteCount: 0 }), true);
  assert.equal(deletionCompleted({ ...screen, kind: 'delete', deleteCount: 0, rows: [{
    number: '1', name: 'Test', bounds: [0, 0, 10, 10], focused: true,
    moveIcon: false, scrambled: false, checked: true,
  }] }), false);
});

test('aynı numaralı iki kanal ekran karşılaştırmasında fark sayılmaz', () => {
  const rows = channels.map((c) => ({ number: String(c.number), name: c.name, scrambled: false }));
  assert.deepEqual(compareRows(rows, channels), []);
  assert.equal(compareRows(rows.slice(0, 2), channels).length, 2);
});

test('şifreli bilgisi aynı numaralı kanallara adlarıyla işlenir', () => {
  const rows = [
    { number: '70', name: 'DT61420UHD REPLACEMENT', scrambled: false },
    { number: '70', name: 'DT9502R', scrambled: true },
  ];
  const { channels: out, matched } = mergeScrambled(channels, rows);
  assert.equal(matched, 2);
  assert.equal(out.find((c) => c.id === 4508)!.scrambled, true);
  assert.equal(out.find((c) => c.id === 4507)!.scrambled, false);
});
