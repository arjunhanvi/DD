/* TEST ONLY, never loaded by the app: paste into the page's console to answer Data API calls with made-up
 * videos, so lists, focus and errors can be checked without a key. window.fakeFail = 'quota' | 'offline'. */
window.fakeCalls = [];
(function () {
  function FakeXHR() {}
  FakeXHR.prototype.open = function (m, u) { this.u = u; };
  FakeXHR.prototype.send = function () {
    var x = this, u = new URL(x.u), p = u.searchParams, kind = u.pathname.split('/').pop();
    window.fakeCalls.push(kind + ' ' + (p.get('q') || p.get('videoCategoryId') || p.get('playlistId') || p.get('chart') || 'ids'));
    setTimeout(function () {
      if (window.fakeFail === 'offline') { x.onerror(); return; }
      if (window.fakeFail === 'quota') { x.status = 403; x.responseText = JSON.stringify({error: {errors: [{reason: 'quotaExceeded'}]}}); x.onload(); return; }
      var ids = (p.get('id') || '').split(','), items = [];
      for (var i = 0; i < (p.get('id') ? ids.length : 25); i++) {
        var id = p.get('id') ? ids[i] : ('TEST' + (p.get('q') || p.get('videoCategoryId') || 'pop').replace(/\W/g, '') + 'xxxxxxx').slice(0, 9) + (10 + i);
        items.push({id: kind === 'search' ? {videoId: id} : id, status: {embeddable: true},
          snippet: {title: 'Test video ' + i + ' &amp; <b>long title</b> that needs two lines on a card', channelTitle: 'Test channel', channelId: 'UCtest',
            publishedAt: '2026-12-20T00:00:00Z', thumbnails: {medium: {url: 'https://i.ytimg.com/vi/aqz-KE-bpKQ/mqdefault.jpg?' + i}}},
          contentDetails: {duration: 'PT' + (i + 1) + 'M5S', videoId: id}, statistics: {viewCount: 1234567 * i}});
      }
      x.status = 200; x.responseText = JSON.stringify({items: items}); x.onload();
    }, 200);
  };
  window.XMLHttpRequest = FakeXHR;
  window.DDTUBE_CONFIG.apiKey = 'test';
})();
