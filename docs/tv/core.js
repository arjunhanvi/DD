/* Logic without a screen, so it can be tested with Node (tools/tv-tests). ES5: Samsung TVs from 2017 on. */
(function (root) {
  'use strict';
  var KEYS = {37: 'left', 38: 'up', 39: 'right', 40: 'down', 13: 'ok', 10009: 'back', 27: 'back', 8: 'back', 461: 'back',
    415: 'play', 19: 'pause', 10252: 'toggle', 179: 'toggle', 413: 'stop', 412: 'rewind', 417: 'forward'};

  function seconds(iso) { // PT1H2M3S
    var m = /^P(?:(\d+)D)?T?(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?$/.exec(iso || '');
    return m ? (+m[1] || 0) * 86400 + (+m[2] || 0) * 3600 + (+m[3] || 0) * 60 + (+m[4] || 0) : 0;
  }
  function two(n) { return (n < 10 ? '0' : '') + n; }
  function clock(s) {
    s = Math.max(0, Math.floor(s || 0));
    var h = Math.floor(s / 3600), m = Math.floor(s % 3600 / 60);
    return (h ? h + ':' + two(m) : m) + ':' + two(s % 60);
  }
  function count(n) { // 1234 -> 1.2K, cut like YouTube does
    n = +n;
    if (!(n >= 0)) { return ''; }
    var units = [[1e9, 'B'], [1e6, 'M'], [1e3, 'K']];
    for (var i = 0; i < units.length; i++) {
      if (n >= units[i][0]) {
        var x = n / units[i][0];
        return (x < 10 ? Math.floor(x * 10) / 10 : Math.floor(x)) + units[i][1];
      }
    }
    return String(n);
  }
  function ago(iso, now) {
    var d = (now - Date.parse(iso)) / 1000;
    if (!(d >= 0)) { return ''; }
    var u = [[31536000, 'year'], [2592000, 'month'], [604800, 'week'], [86400, 'day'], [3600, 'hour'], [60, 'minute']];
    for (var i = 0; i < u.length; i++) {
      var n = Math.floor(d / u[i][0]);
      if (n >= 1) { return n + ' ' + u[i][1] + (n > 1 ? 's' : '') + ' ago'; }
    }
    return 'just now';
  }
  /** The search result has no length or views; those come from a second, cheap request. */
  function toVideo(item, now) {
    var id = item.id && item.id.videoId || item.contentDetails && item.contentDetails.videoId || item.id;
    var s = item.snippet || {}, t = s.thumbnails || {}, live = s.liveBroadcastContent === 'live';
    if (typeof id !== 'string' || !/^[\w-]{11}$/.test(id)) { return null; }
    if (item.status && item.status.embeddable === false) { return null; } // could only end in an error
    var length = item.contentDetails && item.contentDetails.duration ? seconds(item.contentDetails.duration) : 0;
    var views = item.statistics && item.statistics.viewCount;
    return {id: id, title: s.title || '', channel: s.videoOwnerChannelTitle || s.channelTitle || '',
      channelId: s.videoOwnerChannelId || s.channelId || '', pic: (t.medium || t.high || t['default'] || {}).url || '',
      length: length, live: live,
      meta: [s.videoOwnerChannelTitle || s.channelTitle, views ? count(views) + ' views' : '', ago(s.publishedAt, now)]
        .filter(function (x) { return x; }).join(' • ')};
  }
  function apiMessage(status, body) {
    var reason = '';
    try { reason = body.error.errors[0].reason || ''; } catch (e) { /* no details */ }
    if (/quota|rateLimit/i.test(reason)) { return 'YouTube\'s daily limit for this app is used up. It resets at midnight, Pacific time.'; }
    if (status === 400 || status === 403) { return 'YouTube refused this app\'s key. The DDTube publisher has to check it.'; }
    if (!status) { return 'No connection to YouTube. Check the TV\'s network.'; }
    return 'YouTube answered with an error (' + status + ').';
  }
  function playerMessage(code) {
    switch (code) {
      case 100: return 'This video was removed or is private.';
      case 101: case 150: return 'This video cannot be played here: its owner allows it only on YouTube itself, or it no longer exists.';
      case 153: return 'YouTube did not accept this browser as a player (error 153).';
      case 5: return 'This TV\'s browser cannot play this video.';
      case 'timeout': return 'The video did not start. Check the TV\'s network.';
      default: return 'This video cannot be played (error ' + code + ').';
    }
  }
  /**
   * Where focus goes. groups: [{n: items in group, cols: 0 for a row or the columns of a grid}], in screen order.
   * at: {g, i}. memory[g]: the last item used in that group. Returns the new place, 'rail' or null.
   */
  function move(groups, at, dir, memory) {
    var here = groups[at.g], cols = here.cols || here.n;
    if (dir === 'left') { return at.i % cols === 0 ? 'rail' : {g: at.g, i: at.i - 1}; }
    if (dir === 'right') { return at.i % cols === cols - 1 || at.i === here.n - 1 ? null : {g: at.g, i: at.i + 1}; }
    if (here.cols) {
      var next = at.i + (dir === 'down' ? cols : -cols);
      if (next >= 0 && next < here.n) { return {g: at.g, i: next}; }
      if (dir === 'down' && Math.floor(at.i / cols) < Math.floor((here.n - 1) / cols)) { return {g: at.g, i: here.n - 1}; }
    }
    for (var g = at.g + (dir === 'down' ? 1 : -1); g >= 0 && g < groups.length; g += dir === 'down' ? 1 : -1) {
      if (groups[g].n) { return {g: g, i: Math.min(memory[g] || 0, groups[g].n - 1)}; }
    }
    return null;
  }
  root.DDCore = {KEYS: KEYS, seconds: seconds, clock: clock, count: count, ago: ago, toVideo: toVideo, apiMessage: apiMessage,
    playerMessage: playerMessage, move: move};
  if (typeof module !== 'undefined') { module.exports = root.DDCore; }
})(typeof window !== 'undefined' ? window : this);
