package me.aap.fermata.addon.web.yt;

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

	/** The videos linked on the current page as an array of [id, title] pairs. */
	static final String PAGE_VIDEOS = """
			(function() {
			  var seen = {}, out = [];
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
			    seen[id] = true;
			    out.push([id, title]);
			  }
			  return out;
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
