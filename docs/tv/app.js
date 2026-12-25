/* DDTube for Samsung TV: screens, focus and the player. ES5 on purpose; see core.js. */
(function () {
  'use strict';
  var C = window.DDCore, CONFIG = window.DDTUBE_CONFIG || {};
  var API = 'https://www.googleapis.com/youtube/v3/';
  var $ = function (id) { return document.getElementById(id); };
  var view = $('view'), rail = $('rail');

  // ------------------------------------------------------------------ small helpers
  function el(tag, cls, text) {
    var e = document.createElement(tag);
    if (cls) { e.className = cls; }
    if (text !== undefined) { e.textContent = text; } // text from YouTube is never markup
    return e;
  }
  function clear(node) { while (node.firstChild) { node.removeChild(node.firstChild); } }
  function each(list, fn) { Array.prototype.forEach.call(list, fn); }
  function decode(s) { // the search answer has &#39; and the like in titles
    var t = document.createElement('textarea');
    t.innerHTML = String(s).replace(/</g, '&lt;');
    return t.value;
  }

  // ------------------------------------------------------------------ what this TV remembers
  var store = {
    get: function (k) { try { return JSON.parse(localStorage.getItem('dd.' + k)) || []; } catch (e) { return []; } },
    set: function (k, v) { try { localStorage.setItem('dd.' + k, JSON.stringify(v)); } catch (e) { /* storage full or off */ } },
    front: function (k, item, max) {
      this.set(k, [item].concat(this.get(k).filter(function (x) { return x.id !== item.id; })).slice(0, max));
    },
    drop: function (k, id) { this.set(k, this.get(k).filter(function (x) { return x.id !== id; })); },
    has: function (k, id) { return this.get(k).some(function (x) { return x.id === id; }); }
  };

  // ------------------------------------------------------------------ YouTube Data API
  var cache = {}, running = {};
  /** Answers are kept for 10 minutes and equal requests share one: the daily limit is small. */
  function api(path, params, done) {
    var url = API + path + '?' + Object.keys(params).sort().map(function (k) {
      return k + '=' + encodeURIComponent(params[k]);
    }).join('&');
    var old = cache[url];
    if (old && Date.now() - old.at < 600000) { done(null, old.data); return; }
    if (running[url]) { running[url].push(done); return; }
    running[url] = [done];
    var x = new XMLHttpRequest(), finished = false;
    function finish(error, data) {
      if (finished) { return; }
      finished = true;
      var waiting = running[url];
      delete running[url];
      waiting.forEach(function (fn) { fn(error, data); });
    }
    x.open('GET', url + '&key=' + encodeURIComponent(CONFIG.apiKey));
    x.timeout = 15000;
    x.onload = function () {
      var body = null;
      try { body = JSON.parse(x.responseText); } catch (e) { /* not JSON */ }
      if (x.status === 200 && body) { cache[url] = {at: Date.now(), data: body}; finish(null, body); }
      else { finish(C.apiMessage(x.status, body)); }
    };
    x.onerror = x.ontimeout = function () { finish(C.apiMessage(0)); };
    x.send();
  }
  function videos(items) {
    var now = Date.now();
    return (items || []).map(function (i) { return C.toVideo(i, now); }).filter(function (v) { return v; });
  }
  function details(list, done) { // lengths, views and whether the owner allows playing here
    if (!list.length) { done(null, []); return; }
    api('videos', {part: 'snippet,contentDetails,statistics,status', maxResults: 50, id: list.map(function (v) { return v.id; }).join(',')},
      function (e, d) { done(null, e ? list : videos(d.items)); });
  }
  function region() { return ((navigator.language || '').split('-')[1] || 'IN').toUpperCase(); }
  var source = {
    popular: function (category, done) {
      var p = {part: 'snippet,contentDetails,statistics,status', chart: 'mostPopular', regionCode: region(), maxResults: 25};
      if (category) { p.videoCategoryId = category; }
      api('videos', p, function (e, d) { done(e, e ? null : videos(d.items)); });
    },
    search: function (q, shorts, done) {
      var p = {part: 'snippet', type: 'video', videoEmbeddable: 'true', maxResults: 25, regionCode: region(), q: q};
      if (shorts) { p.videoDuration = 'short'; }
      api('search', p, function (e, d) {
        if (e) { done(e); return; }
        details(videos(d.items), done);
      });
    },
    uploads: function (channelId, done) { // UC... is the channel, UU... the list of its uploads
      api('playlistItems', {part: 'snippet,contentDetails', maxResults: 15, playlistId: channelId.replace(/^UC/, 'UU')},
        function (e, d) { if (e) { done(e); return; } details(videos(d.items), done); });
    }
  };

  // ------------------------------------------------------------------ focus
  var memory = {};
  function groups(within) {
    var list = [];
    each(within.querySelectorAll('[data-group]'), function (g) {
      var items = Array.prototype.slice.call(g.querySelectorAll('button:not([disabled])'));
      if (items.length) { list.push({node: g, items: items, n: items.length, cols: +g.getAttribute('data-cols') || 0}); }
    });
    return list;
  }
  function focusAt(list, at) {
    var target = list[at.g] && list[at.g].items[at.i];
    if (target) { target.focus(); still(); }
    return !!target;
  }
  /** The browser scrolls a focused card into view by itself; the pages move by transform instead. */
  function still() { view.scrollTop = view.scrollLeft = 0; }
  function place(list, node) {
    for (var g = 0; g < list.length; g++) {
      var i = list[g].items.indexOf(node);
      if (i >= 0) { return {g: g, i: i}; }
    }
    return null;
  }
  function firstFocus() {
    var list = groups(view);
    if (!list.length) { return false; }
    return focusAt(list, {g: 0, i: 0});
  }
  function onFocus(e) {
    var node = e.target, open = rail.contains(node);
    rail.className = open ? 'open' : '';
    if (!view.contains(node)) { return; }
    still();
    var row = node.parentNode, scroll = $('scroll');
    if (/\brow\b/.test(row.className)) {
      row.shift = row.firstChild === node ? 0 : node.offsetLeft - row.firstChild.offsetLeft;
      row.style.transform = 'translateX(-' + row.shift + 'px)';
    }
    if (scroll) {
      var group = node, top = 0, wrap = node;
      while (group && group !== scroll && !/\bshelf\b/.test(group.className)) { group = group.parentNode; }
      if (group && group !== scroll) { wrap = group; }
      while (wrap && wrap !== scroll) { top += wrap.offsetTop; wrap = wrap.offsetParent; }
      scroll.shift = group === view.querySelector('.shelf') ? 0 : top;
      scroll.style.transform = 'translateY(-' + scroll.shift + 'px)';
      loadPictures();
    }
  }
  /**
   * Pictures are fetched when they are on the screen or about a card away, not all at once. The places are
   * those after the slide, not the moving ones, so a slow TV fetches the right pictures too.
   */
  function loadPictures() {
    var w = window.innerWidth, h = window.innerHeight, scroll = $('scroll');
    each(view.querySelectorAll('.row'), function (row) {
      var top = -(scroll && scroll.shift || 0), node = row;
      while (node && node !== scroll && node !== view) { top += node.offsetTop; node = node.offsetParent; }
      if (top > h * 1.2 || top + row.offsetHeight < -h * 0.4) { return; }
      each(row.querySelectorAll('[data-src]'), function (pic) {
        var card = pic.parentNode, left = card.offsetLeft - (row.shift || 0);
        if (left > w * 1.2 || left + card.offsetWidth < -w * 0.3) { return; }
        pic.style.backgroundImage = 'url("' + encodeURI(pic.getAttribute('data-src')) + '")';
        pic.removeAttribute('data-src');
      });
    });
  }

  // ------------------------------------------------------------------ building blocks
  function button(cls, text, act) {
    var b = el('button', cls, text);
    b.addEventListener('click', act);
    return b;
  }
  function card(v, shorts) {
    var b = button('card' + (shorts ? ' short' : ''), undefined, function () { go('watch/' + v.id); });
    var pic = el('span', 'pic');
    if (/^https:\/\/[\w.-]+\.(ytimg|ggpht|googleusercontent)\.com\//.test(v.pic)) { pic.setAttribute('data-src', v.pic); }
    if (v.live || v.length) { pic.appendChild(el('span', 'tag', v.live ? 'LIVE' : C.clock(v.length))); }
    b.appendChild(pic);
    b.appendChild(el('span', 'name', decode(v.title)));
    b.appendChild(el('span', 'meta', decode(v.meta || v.channel)));
    known[v.id] = v;
    return b;
  }
  var known = {};
  function shelf(title, list, shorts) {
    var s = el('div', 'shelf'), row = el('div', 'row');
    if (title) { s.appendChild(el('h2', '', title)); }
    row.setAttribute('data-group', 'row');
    list.forEach(function (v) { row.appendChild(card(v, shorts)); });
    s.appendChild(row);
    return s;
  }
  function page(title) {
    clear(view);
    memory = {};
    var s = el('div');
    if (title) { s.appendChild(el('h1', '', title)); }
    s.id = 'scroll';
    view.appendChild(s);
    return s;
  }
  function star() {
    var w = el('div', 'wait'), i = el('img', 'spin');
    i.src = '../assets/star.png'; i.alt = 'Loading';
    w.appendChild(i);
    return w;
  }
  function notice(into, lines, actions) {
    var n = el('div', 'notice');
    lines.forEach(function (l, i) { n.appendChild(el('p', i ? 'soft' : '', l)); });
    if (actions && actions.length) {
      var g = el('div');
      g.setAttribute('data-group', 'actions');
      actions.forEach(function (a) { g.appendChild(button('pill', a[0], a[1])); });
      n.appendChild(g);
    }
    into.appendChild(n);
  }
  var TEST = ['Play a test video', function () { go('watch/aqz-KE-bpKQ'); }]; // Big Buck Bunny, Blender Foundation
  function noKey(into) {
    notice(into, ['This development version cannot list videos yet.',
      'YouTube requires a key that belongs to the publisher of an app before it answers a search. DDTube\'s web app does not have one yet.',
      'You can play one test video to see whether this TV can show YouTube videos here. For everything else, use the YouTube app of your Samsung TV.'], [TEST]);
  }
  /** Fills a page from one or more lists; each shelf appears as soon as its answer is there. */
  function fill(into, wanted) {
    var token = pageToken, left = wanted.length, shown = 0, lastError = null, wait = star(), slots = [];
    into.appendChild(wait);
    wanted.forEach(function (w, i) {
      slots[i] = el('div');
      into.insertBefore(slots[i], wait);
      w.load(function (error, list) {
        if (token !== pageToken) { return; } // the viewer has moved on
        left--;
        lastError = error || lastError;
        if (list && list.length) {
          shown++;
          slots[i].appendChild(shelf(w.title, list, w.shorts));
          loadPictures();
          if (!document.activeElement || document.activeElement === document.body) { firstFocus(); }
        }
        if (!left) {
          into.removeChild(wait);
          if (!shown) {
            notice(into, [lastError || wanted[0].empty || 'Nothing here yet.'], lastError ? [['Try again', route]] : []);
            if (document.activeElement === document.body) { firstFocus() || focusRail(); }
          }
        }
      });
    });
  }
  function focusRail() { (rail.querySelector('.on') || rail.firstChild).focus(); }

  // ------------------------------------------------------------------ pages
  function local(key) { return function (done) { done(null, store.get(key)); }; }
  var query = '';
  var pages = {
    home: function () {
      var s = page('Home'), lists = [];
      if (store.get('history').length) { lists.push({title: 'Watched on this TV', load: local('history')}); }
      if (CONFIG.apiKey) {
        lists.push({title: 'Popular now', load: function (d) { source.popular('', d); }},
          {title: 'Popular music', load: function (d) { source.popular('10', d); }},
          {title: 'Popular in entertainment', load: function (d) { source.popular('24', d); }});
      }
      if (lists.length) { fill(s, lists); }
      if (!CONFIG.apiKey) { noKey(s); }
    },
    shorts: function () {
      var s = page('Shorts');
      if (!CONFIG.apiKey) { noKey(s); return; }
      fill(s, [{title: '', shorts: true, load: function (d) {
        source.search('#shorts', true, function (e, l) { d(e, l && l.filter(function (v) { return v.length && v.length <= 180; })); });
      }}]);
    },
    following: function () {
      var s = page('Following'), channels = store.get('channels');
      if (!channels.length) {
        notice(s, ['No channels yet.', 'Open a video, press DOWN and choose Follow. The list is kept on this TV only; it is not your YouTube subscription list.'], []);
        return;
      }
      if (!CONFIG.apiKey) { noKey(s); return; }
      fill(s, channels.slice(0, 12).map(function (c) {
        return {title: c.title, load: function (d) { source.uploads(c.id, d); }};
      }));
    },
    library: function () {
      var s = page('Library'), h = store.get('history'), l = store.get('later');
      if (!h.length && !l.length) {
        notice(s, ['Nothing saved yet.', 'Videos you watch or save appear here. They are kept on this TV only.'], []);
        return;
      }
      if (l.length) { s.appendChild(shelf('Watch later', l)); }
      if (h.length) {
        s.appendChild(shelf('History', h));
        var g = el('div', 'shelf');
        g.setAttribute('data-group', 'actions');
        g.appendChild(button('pill', 'Clear history', function () { store.set('history', []); route(); }));
        s.appendChild(g);
      }
      loadPictures();
    },
    search: function () {
      var s = page(''), top = el('div', 'shelf'), field = el('div'), results = el('div'), keys = el('div');
      field.id = 'field';
      top.appendChild(field);
      keys.setAttribute('data-group', 'keys');
      keys.setAttribute('data-cols', '10');
      function show() { field.textContent = query || 'Search YouTube'; field.className = query ? '' : 'empty'; }
      'ABCDEFGHIJKLMNOPQRSTUVWXYZ1234567890-\'&.'.split('').forEach(function (c) {
        keys.appendChild(button('key', c, function () { query = (query + c.toLowerCase()).slice(0, 80); show(); }));
      });
      Array.prototype.slice.call(keys.children).forEach(function (k, i) { if (i % 10 === 9) { keys.insertBefore(el('br'), k.nextSibling); } });
      top.appendChild(keys);
      var actions = el('div');
      actions.setAttribute('data-group', 'actions');
      actions.appendChild(button('pill', 'Search', run));
      actions.appendChild(button('pill', 'Space', function () { if (query) { query += ' '; } show(); }));
      actions.appendChild(button('pill', 'Delete', function () { query = query.slice(0, -1); show(); }));
      actions.appendChild(button('pill', 'Clear', function () { query = ''; show(); }));
      top.appendChild(actions);
      s.appendChild(top);
      s.appendChild(results);
      show();
      function run() {
        var q = query.trim();
        if (!q) { return; }
        clear(results);
        if (!CONFIG.apiKey) { noKey(results); return; }
        pageToken++; // an earlier search that is still running is ignored
        fill(results, [{title: 'Results for “' + q + '”', load: function (d) { source.search(q, false, d); }, empty: 'Nothing found for “' + q + '”.'}]);
      }
      if (query && CONFIG.apiKey) { run(); } // back from a video: the results are still in the cache
    },
    about: function () {
      var s = page('About');
      notice(s, ['DDTube for Samsung TV · ' + (CONFIG.stage || ''),
        'Videos play in YouTube\'s own player, so YouTube may show ads, and videos whose owner does not allow it do not play here.',
        'There is no sign-in. History, Watch later and followed channels stay in this browser.',
        'Unofficial. Not affiliated with Google, YouTube or Samsung.'],
        [TEST, ['Download page', function () { location.href = '../'; }]]);
    }
  };
  var ICONS = {
    search: '<circle cx="10" cy="10" r="6"/><path d="M15 15l6 6"/>',
    home: '<path d="M3 11l9-8 9 8v10h-6v-6H9v6H3z"/>',
    shorts: '<rect x="6" y="2" width="12" height="20" rx="3"/><path d="M10 9l5 3-5 3z"/>',
    following: '<path d="M4 6h16M6 2.500h12"/><rect x="2" y="10" width="20" height="12" rx="2"/><path d="M10 13l5 3-5 3z"/>',
    library: '<path d="M2 7v15h15"/><rect x="6" y="2" width="16" height="16" rx="2"/><path d="M12 7l5 3-5 3z"/>',
    about: '<circle cx="12" cy="12" r="9"/><path d="M12 11v6M12 7v.5"/>'
  };
  [['search', 'Search'], ['home', 'Home'], ['shorts', 'Shorts'], ['following', 'Following'], ['library', 'Library'], ['about', 'About']].forEach(function (r) {
    var b = button('', undefined, function () {
      if (location.hash === '#' + r[0]) { route(); firstFocus(); } else { go(r[0]); }
    });
    b.innerHTML = '<svg viewBox="0 0 24 24" aria-hidden="true">' + ICONS[r[0]] + '</svg>';
    b.appendChild(el('span', '', r[1]));
    b.setAttribute('data-page', r[0]);
    rail.appendChild(b);
  });

  // ------------------------------------------------------------------ addresses: the TV's own BACK works too
  var pageToken = 0, lastPage = '', lastFocus = null;
  function go(hash) { location.hash = '#' + hash; }
  function route() {
    var h = location.hash.slice(1) || 'home', watch = /^watch\/([\w-]{11})$/.exec(h);
    if (watch) { player.open(watch[1]); return; }
    var wasPlaying = player.close();
    if (!pages[h]) { h = 'home'; }
    if (wasPlaying && h === lastPage && lastFocus && document.body.contains(lastFocus)) { lastFocus.focus(); return; }
    lastPage = h;
    pageToken++;
    each(rail.children, function (b) { b.classList.toggle('on', b.getAttribute('data-page') === h); });
    if (document.activeElement && document.activeElement !== document.body) { document.activeElement.blur(); }
    rail.className = '';
    pages[h]();
    if (!view.contains(document.activeElement)) {
      if (!firstFocus() && !view.querySelector('.wait')) { focusRail(); }
    }
  }

  // ------------------------------------------------------------------ player: YouTube's embedded player
  var player = (function () {
    var box = $('player'), yt = null, ready = false, id = null, timer = 0, hide = 0, guard = 0, seekTo = -1, seekTimer = 0, loading = false;
    function state(name) { return yt && ready && yt.getPlayerState() === name; }
    function message(text, actions) {
      $('pstate').hidden = false;
      $('pstate').querySelector('.spin').style.display = actions ? 'none' : '';
      $('pmsg').textContent = text || '';
      clear($('pbuttons'));
      (actions || []).forEach(function (a) { $('pbuttons').appendChild(button('pill', a[0], a[1])); });
      if (actions) { $('pbuttons').firstChild.focus(); }
    }
    function fail(code) {
      clearTimeout(guard);
      stopPicture();
      message(C.playerMessage(code), [['Try again', function () { var v = id; id = null; open(v); }], ['Back', leave]]);
    }
    function stopPicture() { if (yt && ready) { try { yt.stopVideo(); } catch (e) { /* already gone */ } } }
    function library(done) {
      if (window.YT && window.YT.Player) { done(); return; }
      window.onYouTubeIframeAPIReady = done;
      if (loading) { return; }
      loading = true;
      var s = el('script');
      s.src = 'https://www.youtube.com/iframe_api';
      s.onerror = function () { loading = false; fail('timeout'); };
      document.head.appendChild(s);
    }
    function open(videoId) {
      if (id === videoId) { return; }
      if (!id && view.contains(document.activeElement)) { lastFocus = document.activeElement; }
      id = videoId;
      box.hidden = false;
      seekTo = -1;
      if (document.activeElement) { document.activeElement.blur(); }
      message('');
      info(false);
      var v = known[id] || {title: '', channel: ''};
      $('ptitle').textContent = decode(v.title);
      $('pchannel').textContent = decode(v.channel);
      clearTimeout(guard);
      guard = setTimeout(function () { fail('timeout'); }, 25000);
      library(function () {
        if (id !== videoId) { return; }
        if (yt && ready) { yt.loadVideoById(videoId); return; }
        if (yt) { return; } // still being made: onReady plays the latest choice
        yt = new window.YT.Player('yt', {
          videoId: videoId, width: '100%', height: '100%',
          playerVars: {autoplay: 1, controls: 1, rel: 0, playsinline: 1, origin: location.origin},
          events: {
            onReady: function () {
              ready = true;
              yt.getIframe().setAttribute('tabindex', '-1');
              if (id && yt.getVideoData().video_id !== id) { yt.loadVideoById(id); } else if (id) { yt.playVideo(); } else { stopPicture(); }
            },
            onStateChange: changed,
            onError: function (e) { if (id) { fail(e.data); } },
            onAutoplayBlocked: function () { clearTimeout(guard); message('Press OK to play.', [['Play', function () { yt.playVideo(); }]]); }
          }
        });
      });
    }
    function changed(e) {
      if (!id) { return; }
      var S = window.YT.PlayerState;
      if (e.data === S.PLAYING) {
        clearTimeout(guard);
        $('pstate').hidden = true;
        remember();
        info(true, 3000);
        clearInterval(timer);
        timer = setInterval(tick, 500);
      } else if (e.data === S.PAUSED) { info(true); } else if (e.data === S.ENDED) { leave(); }
      keepKeys();
    }
    /** Keys must reach DDTube, not YouTube's frame, and an open question keeps its highlighted button. */
    function keepKeys() {
      if (!id) { return; }
      window.focus();
      var asked = !$('pstate').hidden ? $('pbuttons') : $('pmenu');
      if (asked && asked.firstChild && !asked.contains(document.activeElement)) { asked.firstChild.focus(); }
    }
    function remember() {
      var d = yt.getVideoData() || {}, v = known[id] || {id: id, title: d.title || '', channel: d.author || '', meta: d.author || '',
        pic: 'https://i.ytimg.com/vi/' + id + '/mqdefault.jpg', length: Math.round(yt.getDuration()) || 0};
      known[id] = v;
      $('ptitle').textContent = decode(v.title);
      $('pchannel').textContent = decode(v.channel);
      store.front('history', v, 40);
    }
    function info(on, forMs) {
      clearTimeout(hide);
      box.classList.toggle('info', on);
      if (on) { tick(); }
      if (on && forMs) { hide = setTimeout(function () { if (!state(2) && !menuOpen()) { info(false); } }, forMs); }
    }
    function tick() {
      if (!yt || !ready || !yt.getDuration) { return; }
      var d = yt.getDuration() || 0, t = seekTo >= 0 ? seekTo : yt.getCurrentTime() || 0;
      $('fill').style.width = d ? Math.min(100, t / d * 100) + '%' : '0';
      $('ptime').textContent = C.clock(t) + ' / ' + C.clock(d);
    }
    function skip(by) { // several presses add up to one jump
      var d = yt.getDuration() || 0;
      if (!d) { return; }
      seekTo = Math.max(0, Math.min(d - 1, (seekTo >= 0 ? seekTo : yt.getCurrentTime()) + by));
      info(true, 3000);
      clearTimeout(seekTimer);
      seekTimer = setTimeout(function () { if (id) { yt.seekTo(seekTo, true); } seekTo = -1; }, 450);
    }
    function menuOpen() { return !!$('pmenu'); }
    function menu() {
      var v = known[id], m = el('div');
      if (!v) { return; }
      m.id = 'pmenu';
      m.setAttribute('data-group', 'pmenu');
      m.appendChild(button('pill', store.has('later', v.id) ? 'Remove from Watch later' : 'Watch later', function () {
        if (store.has('later', v.id)) { store.drop('later', v.id); } else { store.front('later', v, 100); }
        closeMenu();
      }));
      if (v.channelId) {
        m.appendChild(button('pill', store.has('channels', v.channelId) ? 'Stop following' : 'Follow ' + decode(v.channel), function () {
          if (store.has('channels', v.channelId)) { store.drop('channels', v.channelId); } else { store.front('channels', {id: v.channelId, title: decode(v.channel)}, 40); }
          closeMenu();
        }));
      }
      $('times').hidden = $('track').hidden = true;
      $('bar').appendChild(m);
      info(true);
      m.firstChild.focus();
    }
    function closeMenu() {
      if (menuOpen()) { $('pmenu').parentNode.removeChild($('pmenu')); }
      $('times').hidden = $('track').hidden = false;
      info(true, 3000);
    }
    function key(k) {
      var asking = !$('pstate').hidden;
      if (k === 'back') { if (menuOpen()) { closeMenu(); } else { leave(); } return; }
      if (asking || menuOpen()) {
        var list = groups(asking ? $('pstate') : $('bar')), at = place(list, document.activeElement);
        if (k === 'ok' && at) { document.activeElement.click(); return; }
        if (!at) { focusAt(list, {g: 0, i: 0}); return; }
        if (k === 'up' && menuOpen()) { closeMenu(); return; }
        var to = C.move(list, at, k, {});
        if (to && to !== 'rail') { focusAt(list, to); }
        return;
      }
      if (!yt || !ready) { return; }
      if (k === 'ok' || k === 'toggle') { if (state(1)) { yt.pauseVideo(); } else { yt.playVideo(); } }
      else if (k === 'play') { yt.playVideo(); } else if (k === 'pause') { yt.pauseVideo(); }
      else if (k === 'stop') { leave(); }
      else if (k === 'left' || k === 'rewind') { skip(-10); } else if (k === 'right' || k === 'forward') { skip(10); }
      else if (k === 'down' && box.classList.contains('info')) { menu(); } else { info(true, 3000); }
    }
    function leave() { if (cameFromHere) { history.back(); } else { location.replace('#home'); } }
    function close() {
      if (!id) { return false; }
      id = null;
      clearTimeout(guard); clearTimeout(hide); clearTimeout(seekTimer); clearInterval(timer);
      if (menuOpen()) { closeMenu(); clearTimeout(hide); }
      stopPicture();
      box.hidden = true;
      return true;
    }
    return {open: open, close: close, key: key, keepKeys: keepKeys, isOpen: function () { return !!id; }};
  })();
  var cameFromHere = false;
  window.addEventListener('hashchange', function () { cameFromHere = true; route(); });

  // ------------------------------------------------------------------ remote control
  document.addEventListener('focus', onFocus, true);
  document.addEventListener('keydown', function (e) {
    var k = C.KEYS[e.keyCode];
    if (!k) { return; }
    e.preventDefault();
    if (player.isOpen()) { player.key(k); return; }
    var node = document.activeElement, inRail = rail.contains(node);
    if (k === 'ok') { if (node && node.tagName === 'BUTTON' && !e.repeat) { node.click(); } return; }
    if (k === 'back') {
      if (!inRail) { focusRail(); } else if (lastPage !== 'home') { go('home'); } else { exit(); }
      return;
    }
    if (inRail) {
      if (k === 'right') { firstFocus(); return; }
      var next = k === 'down' ? node.nextSibling : k === 'up' ? node.previousSibling : null;
      if (next) { next.focus(); }
      return;
    }
    var list = groups(view), at = place(list, node);
    if (!at) { if (!firstFocus()) { focusRail(); } return; }
    memory[at.g] = at.i;
    var to = C.move(list, at, k, memory);
    if (to === 'rail') { focusRail(); } else if (to) { focusAt(list, to); }
  });
  function exit() { // only an installed Tizen app can close itself; a browser page cannot
    try { window.tizen.application.getCurrentApplication().exit(); } catch (e) { /* the browser's own BACK leaves */ }
  }
  window.addEventListener('blur', function () { if (player.isOpen()) { setTimeout(player.keepKeys, 0); } });

  $('stage').textContent = CONFIG.stage || '';
  route();
})();
