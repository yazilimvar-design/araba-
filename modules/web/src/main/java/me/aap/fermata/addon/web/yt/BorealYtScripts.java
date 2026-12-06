package me.aap.fermata.addon.web.yt;

import org.json.JSONArray;

import java.util.Locale;

/**
 * Page scripts of the Boreal YouTube screen. They rely on the HTML video element, on watch links
 * and, for subtitles, on the player's caption options; page styling is cosmetic only, so a YouTube
 * redesign degrades the look and not the playback.
 */
final class BorealYtScripts {
	private BorealYtScripts() {
	}

	/**
	 * Installs, once per document, the listeners that keep the chosen speed and hold a video just
	 * before its end when autoplay is off or the Boreal queue has a next video. Pausing before the
	 * end keeps YouTube's own autoplay from starting. Safe to run again with new settings.
	 */
	static String playback(boolean autoNext, boolean queued, float speed, String eventFunction,
			int endEvent) {
		return String.format(Locale.ROOT, """
				(function(autoNext, queued, rate) {
				  var s = window.__borealYt || (window.__borealYt = {rate: 1});
				  s.autoNext = autoNext;
				  s.queued = queued;
				  var rateChanged = s.rate !== rate;
				  s.rate = rate;
				  if (rateChanged) s.rated = '';
				  function videoId() {
				    if (location.pathname !== '/watch') return '';
				    return new URLSearchParams(location.search).get('v') || '';
				  }
				  function content(v) {
				    if (!v || v.tagName !== 'VIDEO' || !videoId()) return false;
				    if (document.querySelector('.ad-showing, .ad-interrupting')) return false;
				    var active = window.__fermataActiveVideo && window.__fermataActiveVideo();
				    return !active || active === v;
				  }
				  function live() {
				    try {
				      var p = document.querySelector('#movie_player');
				      return !!(p && p.getVideoData && p.getVideoData().isLive);
				    } catch (e) { return false; }
				  }
				  function margin(v) { return Math.max(0.8, 0.6 * (v.playbackRate || 1)); }
				  function applyRate(v) {
				    if (!content(v)) return;
				    var id = videoId();
				    if (s.rated === id) return;
				    s.rated = id;
				    if (s.rate === 1) return;
				    function set() {
				      if (videoId() === id && s.rated === id && content(v)) v.playbackRate = s.rate;
				    }
				    set();
				    setTimeout(set, 800);
				    setTimeout(set, 2500);
				  }
				  if (!s.hooked) {
				    s.hooked = true;
				    document.addEventListener('playing', function(e) { applyRate(e.target); }, true);
				    document.addEventListener('play', function(e) {
				      var v = e.target;
				      if (!content(v) || s.held !== videoId()) return;
				      s.held = '';
				      if (v.duration - v.currentTime <= margin(v) + 0.5) v.currentTime = 0;
				    }, true);
				    document.addEventListener('timeupdate', function(e) {
				      var v = e.target;
				      if (!content(v) || v.paused || v.loop || !isFinite(v.duration) || v.duration < 8) return;
				      var id = videoId();
				      var left = v.duration - v.currentTime;
				      if (left > margin(v) + 3) { s.armed = id; return; }
				      if ((s.autoNext && !s.queued) || s.armed !== id || left > margin(v) || live()) return;
				      s.armed = '';
				      s.held = id;
				      v.pause();
				      if (s.queued) {
				        s.queued = false;
				        s.held = '';
				        try { %4$s(%5$d, id); } catch (err) {}
				      }
				    }, true);
				  }
				  if (rateChanged) {
				    var current = (window.__fermataActiveVideo && window.__fermataActiveVideo()) ||
				        document.querySelector('video');
				    if (current && !current.paused) applyRate(current);
				  }
				})(%1$b, %2$b, %3$s);
				""", autoNext, queued, Float.toString(speed), eventFunction, endEvent);
	}

	/** Bigger touch targets and text on the mobile site, with a cedar green accent. */
	static final String CAR_STYLE = """
			(function() {
			  if (document.getElementById('boreal-yt-style')) return;
			  var style = document.createElement('style');
			  style.id = 'boreal-yt-style';
			  style.textContent =
			    'ytm-pivot-bar-item-renderer{min-height:60px!important}' +
			    'ytm-chip-cloud-chip-renderer .chip-container,ytm-chip-cloud-chip-renderer a,' +
			    'ytm-chip-cloud-chip-renderer button{min-height:44px!important;font-size:16px!important}' +
			    'ytm-mobile-topbar-renderer .icon-button,.mobile-topbar-header-content .icon-button' +
			    '{min-width:56px!important;min-height:48px!important}' +
			    '.media-item-headline,.compact-media-item-headline{font-size:18px!important;line-height:1.35!important}' +
			    'ytm-chip-cloud-chip-renderer.selected .chip-container,' +
			    'ytm-chip-cloud-chip-renderer[chip-style="STYLE_HOME_FILTER"].selected' +
			    '{background:#1F5C45!important;color:#fff!important}' +
			    '.ytProgressBarPlayedBar,.YtProgressBarLineProgressBarPlayed,.ytp-play-progress,' +
			    '.ytm-progress-bar-played{background:#2A9D6F!important}';
			  (document.head || document.documentElement).appendChild(style);
			})();
			""";

	/**
	 * The videos linked on the current page as an array of [id, title, thumbnail address] triples;
	 * the address is empty when the page shows none.
	 */
	static final String PAGE_VIDEOS = """
			(function() {
			  var seen = {}, out = [];
			  try {
			    var current = new URLSearchParams(location.search).get('v');
			    if (current) seen[current] = true;
			    var links = document.querySelectorAll('a[href*="/watch?"]');
			    for (var i = 0; i < links.length && out.length < 40; i++) {
			      var a = links[i], id = '';
			      try { id = new URL(a.href, location.href).searchParams.get('v') || ''; } catch (e) {}
			      if (!id || seen[id]) continue;
			      var box = a.closest('ytm-video-with-context-renderer, ytm-compact-video-renderer,' +
			          'ytm-media-item, ytm-rich-item-renderer, ytm-playlist-video-renderer,' +
			          'yt-lockup-view-model') || a;
			      var head = box.querySelector('h3, h4, .media-item-headline,' +
			          '.compact-media-item-headline, #video-title');
			      var title = (head && head.textContent) || a.getAttribute('title') ||
			          (box === a ? a.getAttribute('aria-label') : '') || '';
			      title = title.replace(/\\s+/g, ' ').trim();
			      if (!title) continue;
			      var img = box.querySelector('img'), thumb = '';
			      if (img) thumb = img.currentSrc || img.src || '';
			      if (thumb.indexOf('https://') !== 0) thumb = '';
			      seen[id] = true;
			      out.push([id, title, thumb]);
			    }
			  } catch (e) {}
			  return out;
			})();
			""";

	/**
	 * Asks the page to read thumbnails of the given [id, address] pairs through its own image
	 * loading and report each as "id data-address" (small JPEG), a few at a time. Pictures the
	 * page's security rules do not let a script read are simply not reported. An empty address
	 * means the standard thumbnail of the video.
	 */
	static String thumbnails(JSONArray pairs, String eventFunction, int event) {
		return String.format(Locale.ROOT, """
				(function(items) {
				  var next = 0, running = 0;
				  var ok = /^https:\\/\\/[a-z0-9.-]+\\.(ytimg|ggpht)\\.com\\//;
				  function pump() {
				    while (running < 3 && next < items.length) load(items[next++]);
				  }
				  function load(item) {
				    var id = item[0], src = item[1];
				    if (!ok.test(src)) src = 'https://i.ytimg.com/vi/' + id + '/mqdefault.jpg';
				    running++;
				    var done = false;
				    function finish() { if (!done) { done = true; running--; pump(); } }
				    var img = new Image();
				    img.crossOrigin = 'anonymous';
				    img.onload = function() {
				      try {
				        var c = document.createElement('canvas');
				        c.width = 160; c.height = 90;
				        c.getContext('2d').drawImage(img, 0, 0, 160, 90);
				        %1$s(%2$d, id + ' ' + c.toDataURL('image/jpeg', 0.6));
				      } catch (e) {}
				      finish();
				    };
				    img.onerror = finish;
				    setTimeout(finish, 6000);
				    img.src = src;
				  }
				  pump();
				})(%3$s);
				""", eventFunction, event, pairs.toString());
	}

	/**
	 * Installs, once per document, the report of the quality levels the player offers for each
	 * video ("videoId level,level,..."). The report can be requested again with
	 * {@code window.__borealQ.again()}.
	 */
	static String qualityReport(String eventFunction, int event) {
		return String.format(Locale.ROOT, """
				(function() {
				  var s = window.__borealQ || (window.__borealQ = {});
				  if (s.hooked) return;
				  s.hooked = true;
				  function videoId() {
				    if (location.pathname !== '/watch') return '';
				    return new URLSearchParams(location.search).get('v') || '';
				  }
				  function report(attempt, id) {
				    if (videoId() !== id) return;
				    var levels = [];
				    try {
				      var p = document.querySelector('#movie_player, .html5-video-player');
				      levels = (p && p.getAvailableQualityLevels && p.getAvailableQualityLevels()) || [];
				    } catch (e) {}
				    if (!levels.length) {
				      if (attempt < 6) setTimeout(function() { report(attempt + 1, id); }, 700);
				      return;
				    }
				    try { %1$s(%2$d, id + ' ' + levels.join(',')); } catch (e) {}
				  }
				  s.again = function() {
				    var id = videoId();
				    if (id) report(0, id);
				  };
				  document.addEventListener('playing', function(e) {
				    var v = e.target, id = videoId();
				    if (!v || v.tagName !== 'VIDEO' || !id || s.last === id) return;
				    if (document.querySelector('.ad-showing, .ad-interrupting')) return;
				    s.last = id;
				    setTimeout(function() { report(0, id); }, 500);
				  }, true);
				})();
				""", eventFunction, event);
	}

	/** Asks for a fresh quality report now (after the remembered choice changed). */
	static final String QUALITY_AGAIN =
			"(function(){try{if(window.__borealQ&&window.__borealQ.again)window.__borealQ.again();}" +
					"catch(e){}})();";

	/** "current|level,level,..." of the player; empty when the player offers nothing. */
	static final String QUALITY_OFFER = """
			(function() {
			  try {
			    var p = document.querySelector('#movie_player, .html5-video-player');
			    var levels = (p && p.getAvailableQualityLevels && p.getAvailableQualityLevels()) || [];
			    var current = (p && p.getPlaybackQuality && p.getPlaybackQuality()) || '';
			    return levels.length ? current + '|' + levels.join(',') : '';
			  } catch (e) { return ''; }
			})();
			""";

	/** Sets one quality level through the player; "auto" gives the choice back to YouTube. */
	static String setQualityLevel(String level) {
		if (BorealYtQuality.level(level) == null) throw new IllegalArgumentException("level");
		return "(function(l){try{var p=document.querySelector('#movie_player,.html5-video-player');" +
				"if(!p)return;if(p.setPlaybackQualityRange)p.setPlaybackQualityRange(l,l);" +
				"if(l!=='auto'&&p.setPlaybackQuality)p.setPlaybackQuality(l);}catch(e){}})('" +
				level + "');";
	}

	/**
	 * Tells which parts of the page Boreal relies on are still there, as
	 * "kind=watch,player=1,video=1,api=1" or "kind=list,links=12" (see BorealYtHealth).
	 */
	static final String SELF_CHECK = """
			(function() {
			  try {
			    if (location.pathname === '/watch') {
			      var p = document.querySelector('#movie_player, .html5-video-player');
			      var api = !!(p && typeof p.getAvailableQualityLevels === 'function' &&
			          typeof p.getOption === 'function');
			      return 'kind=watch,player=' + (p ? 1 : 0) + ',video=' +
			          (document.querySelector('video') ? 1 : 0) + ',api=' + (api ? 1 : 0);
			    }
			    if (location.pathname === '/' || location.pathname === '/results') {
			      return 'kind=list,links=' + document.querySelectorAll('a[href*="/watch?"]').length;
			    }
			    return 'kind=other';
			  } catch (e) { return 'kind=error'; }
			})();
			""";

	/** Asks the player to load its caption list; the list is readable a moment later. */
	static final String LOAD_CAPTIONS = """
			(function() {
			  var p = document.querySelector('#movie_player, .html5-video-player');
			  try { if (p && p.loadModule) p.loadModule('captions'); } catch (e) {}
			})();
			""";

	/** The caption tracks as an array of [language code, name, "1" when shown]. */
	static final String CAPTIONS = """
			(function() {
			  var p = document.querySelector('#movie_player, .html5-video-player');
			  var out = [];
			  try {
			    var list = (p && p.getOption && p.getOption('captions', 'tracklist')) || [];
			    var on = (p && p.getOption && p.getOption('captions', 'track')) || {};
			    for (var i = 0; i < list.length; i++) {
			      var t = list[i];
			      out.push([String(t.languageCode || ''),
			          String(t.displayName || t.languageName || t.languageCode || ''),
			          (on.languageCode === t.languageCode && !on.translationLanguage) ? '1' : '0']);
			    }
			  } catch (e) {}
			  return out;
			})();
			""";

	/**
	 * Shows the caption track of a language, optionally machine translated by YouTube, or hides
	 * captions when the language is null.
	 */
	static String setCaption(String language, String translateTo) {
		String track = "{}";
		if (BorealYtText.isLanguageCode(language)) {
			track = "{languageCode:'" + language + "'" +
					(BorealYtText.isLanguageCode(translateTo) ?
							",translationLanguage:{languageCode:'" + translateTo + "'}" : "") + "}";
		}
		return "(function(){var p=document.querySelector('#movie_player, .html5-video-player');" +
				"try{if(p&&p.loadModule)p.loadModule('captions');" +
				"if(p&&p.setOption)p.setOption('captions','track'," + track + ");}catch(e){}})();";
	}
}
