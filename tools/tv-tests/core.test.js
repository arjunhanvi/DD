// node --test "tools/tv-tests/*.test.js"
const test = require('node:test'), assert = require('node:assert'), fs = require('fs'), path = require('path');
const C = require('../../docs/tv/core.js');

test('times and counts', () => {
  assert.equal(C.seconds('PT1H2M3S'), 3723); assert.equal(C.seconds('PT45S'), 45); assert.equal(C.seconds('P0D'), 0);
  assert.equal(C.clock(3723), '1:02:03'); assert.equal(C.clock(65), '1:05');
  assert.equal(C.count(999), '999'); assert.equal(C.count(1290), '1.2K'); assert.equal(C.count(5011901), '5M'); assert.equal(C.count('x'), '');
  assert.equal(C.ago('2026-12-24T00:00:00Z', Date.parse('2026-12-26T01:00:00Z')), '2 days ago');
});
test('videos: search answers, list answers, blocked and broken items', () => {
  const s = {title: 'T', channelTitle: 'Ch', channelId: 'UC1', publishedAt: '2026-12-25T00:00:00Z', thumbnails: {medium: {url: 'u'}}};
  assert.equal(C.toVideo({id: {videoId: 'dQw4w9WgXcQ'}, snippet: s}, Date.parse('2026-12-26T00:00:00Z')).meta, 'Ch • 1 day ago');
  assert.equal(C.toVideo({id: 'dQw4w9WgXcQ', snippet: s, contentDetails: {duration: 'PT2M'}}, 0).length, 120);
  assert.equal(C.toVideo({id: 'dQw4w9WgXcQ', snippet: s, status: {embeddable: false}}, 0), null);
  assert.equal(C.toVideo({id: {channelId: 'UC1'}, snippet: s}, 0), null);
});
test('messages name the reason', () => {
  assert.match(C.apiMessage(403, {error: {errors: [{reason: 'quotaExceeded'}]}}), /limit/);
  assert.match(C.apiMessage(403, {error: {errors: [{reason: 'forbidden'}]}}), /key/);
  assert.match(C.apiMessage(0), /connection/); assert.match(C.playerMessage(150), /owner/); assert.match(C.playerMessage(153), /153/);
});
test('focus: rows, remembered places, edges and the keyboard grid', () => {
  const rows = [{n: 5}, {n: 0}, {n: 3}], m = {2: 2, 0: 4};
  assert.deepEqual(C.move(rows, {g: 0, i: 1}, 'right', m), {g: 0, i: 2});
  assert.equal(C.move(rows, {g: 0, i: 4}, 'right', m), null);
  assert.equal(C.move(rows, {g: 0, i: 0}, 'left', m), 'rail');
  assert.deepEqual(C.move(rows, {g: 0, i: 1}, 'down', m), {g: 2, i: 2});
  assert.equal(C.move(rows, {g: 2, i: 0}, 'down', m), null);
  const keys = [{n: 38, cols: 10}, {n: 4}];
  assert.deepEqual(C.move(keys, {g: 0, i: 3}, 'down', {}), {g: 0, i: 13});
  assert.deepEqual(C.move(keys, {g: 0, i: 29}, 'down', {}), {g: 0, i: 37});
  assert.deepEqual(C.move(keys, {g: 0, i: 35}, 'down', {}), {g: 1, i: 0});
  assert.equal(C.move(keys, {g: 0, i: 10}, 'left', {}), 'rail'); assert.equal(C.move(keys, {g: 0, i: 9}, 'right', {}), null);
});
test('only syntax that 2017 Samsung browsers know, and no key or secret in the files', () => {
  for (const f of ['core.js', 'app.js', 'config.js']) {
    const s = fs.readFileSync(path.join(__dirname, '../../docs/tv', f), 'utf8');
    const code = s.replace(/\/\*[\s\S]*?\*\/|\/\/.*$/gm, '');
    assert.doesNotMatch(code, /=>|\b(let|const|class|async|await)\s|`|\?\.|\?\?|\.\.\./, f);
    assert.doesNotMatch(s, /client_secret|GOCSPX/, f);
  }
});
