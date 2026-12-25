// The download page must recognise the TV, and never offer the Android file as a Samsung install.
const test = require('node:test'), assert = require('node:assert'), fs = require('fs'), path = require('path');
const page = fs.readFileSync(path.join(__dirname, '../../docs/index.html'), 'utf8');

function pick(userAgent) {
  let picked = 'asks';
  const el = (i) => ({focus() { picked = i.replace('p-', ''); }});
  function X() { this.open = this.send = () => {}; }
  new Function('navigator', 'document', 'XMLHttpRequest', page.match(/<script>([\s\S]*)<\/script>/)[1])({userAgent}, {getElementById: el}, X);
  return picked;
}
test('recognises the TV and asks everybody else', () => {
  assert.equal(pick('Mozilla/5.0 (SMART-TV; LINUX; Tizen 5.5) AppleWebKit/537.36 69.0.3497.106/5.5 TV Safari/537.36'), 'samsung');
  assert.equal(pick('Mozilla/5.0 (Linux; Android 11; Smart TV Build/RTT) AppleWebKit/537.36 Chrome/110 Safari/537.36'), 'android');
  assert.equal(pick('Mozilla/5.0 (Web0S; Linux/SmartTV) AppleWebKit/537.36 Chrome/79 Safari/537.36'), 'other');
  assert.equal(pick('Mozilla/5.0 (Linux; Android 14; Pixel 8) Chrome/120 Mobile Safari/537.36'), 'asks');
  assert.equal(pick('Mozilla/5.0 (Windows NT 10.0) Chrome/120'), 'asks');
});
test('the Samsung part has no install file and says it is not ready', () => {
  const samsung = page.match(/<section id="samsung">[\s\S]*?<\/section>/)[0];
  assert.doesNotMatch(samsung, /\.apk|\.wgt/); assert.match(samsung, /not ready to use/);
});
