(function() {
    if (window.__aymScriptInitialized) return;
    window.__aymScriptInitialized = true;

    const STYLE_ID = 'aym-custom-css';

    // جلوگیری از توقف پخش و تشخیص پس‌زمینه توسط صفحه
    try {
        Object.defineProperty(document, 'hidden', { get: () => false, configurable: true });
        Object.defineProperty(document, 'visibilityState', { get: () => 'visible', configurable: true });
        Object.defineProperty(document, 'webkitHidden', { get: () => false, configurable: true });
        Object.defineProperty(document, 'webkitVisibilityState', { get: () => 'visible', configurable: true });
    } catch (_) {}

    const blockEvent = (e) => {
        try { e.stopImmediatePropagation(); } catch (_) {}
    };
    ['visibilitychange', 'webkitvisibilitychange', 'pagehide'].forEach(evt => {
        window.addEventListener(evt, blockEvent, true);
        document.addEventListener(evt, blockEvent, true);
    });

    const customCSS = `
        body, ytmusic-app, ytmusic-app-layout {
            background-color: #000000 !important;
        }
        ::-webkit-scrollbar {
            display: none !important;
        }

        /* === ۱. سیاه کردن کامل تامنیل آهنگ‌ها، لیست‌ها و نوار پخش === */
        .image-wrapper.ytmusic-two-row-item-renderer,
        ytmusic-thumbnail-renderer,
        ytmusic-thumbnail-renderer.ytmusic-two-row-item-renderer,
        ytmusic-responsive-list-item-renderer ytmusic-thumbnail-renderer,
        ytmusic-player-queue-item ytmusic-thumbnail-renderer,
        ytmusic-player-bar .thumbnail-image-wrapper,
        ytmusic-player #song-image,
        yt-img-shadow#image,
        yt-img-shadow {
            background: #000000 !important;
            background-color: #000000 !important;
        }

        ytmusic-thumbnail-renderer img,
        yt-img-shadow img,
        ytmusic-player-bar .thumbnail-image-wrapper img,
        ytmusic-player #song-image img {
            opacity: 0 !important;
            visibility: hidden !important;
        }

        /* حفظ دکمه پخش و منوی سه‌نقطه روی تامنیل سیاه */
        ytmusic-item-thumbnail-overlay-renderer.thumbnail-overlay {
            background: transparent !important;
        }

        ytmusic-item-thumbnail-overlay-renderer #play-button,
        ytmusic-item-thumbnail-overlay-renderer ytmusic-menu-renderer.menu {
            opacity: 1 !important;
            visibility: visible !important;
        }

        /* === ۲. سیاه کردن کامل تبلیغات ویدیویی هنگام پخش === */
        #movie_player.ad-showing,
        #movie_player.ad-interrupting,
        .player-wrapper:has(#movie_player.ad-showing),
        .player-wrapper:has(#movie_player.ad-interrupting) {
            background-color: #000000 !important;
        }

        #movie_player.ad-showing .html5-video-container,
        #movie_player.ad-interrupting .html5-video-container,
        #movie_player.ad-showing video.html5-main-video,
        #movie_player.ad-interrupting video.html5-main-video {
            opacity: 0 !important;
            visibility: hidden !important;
        }

        /* پنهان کردن تصویر تامنیل، عنوان و گرادیان بالای ویدیوی تبلیغ */
        #movie_player.ad-showing .ytp-cued-thumbnail-overlay-image,
        #movie_player.ad-interrupting .ytp-cued-thumbnail-overlay-image,
        #movie_player.ad-showing .ytp-chrome-top,
        #movie_player.ad-interrupting .ytp-chrome-top,
        #movie_player.ad-showing .ytp-gradient-top,
        #movie_player.ad-interrupting .ytp-gradient-top {
            opacity: 0 !important;
            visibility: hidden !important;
            pointer-events: none !important;
        }

        /* پنهان کردن برچسب‌ها و دکمه‌های تبلیغاتی با حفظ محفظه Skip Ad */
        .video-ads.ytp-ad-module .ytp-ad-player-overlay-flyout-cta,
        .video-ads.ytp-ad-module .ytp-ad-visit-advertiser-button,
        .video-ads.ytp-ad-module .ytp-ad-info-hover-text-button,
        .video-ads.ytp-ad-module .ytp-ad-simple-ad-badge,
        .video-ads.ytp-ad-module .ytp-ad-duration-remaining,
        .video-ads.ytp-ad-module .ytp-ad-player-overlay-instream-user-sentiment,
        .video-ads.ytp-ad-module .ytp-ad-player-overlay-ad-disclosure-banner,
        .video-ads.ytp-ad-module .ytp-ad-player-overlay-progress-bar {
            opacity: 0 !important;
            pointer-events: none !important;
        }

        /* === ۳. حذف بنرها و پروموهای تبلیغاتی داخل صفحه === */
        ytmusic-mealbar-promo-renderer,
        ytd-in-feed-ad-layout-renderer {
            display: none !important;
        }
    `;

    function ensureStyleInjected() {
        try {
            const target = document.head || document.documentElement;
            if (!target) return;
            let styleEl = document.getElementById(STYLE_ID);
            if (!styleEl) {
                styleEl = document.createElement('style');
                styleEl.id = STYLE_ID;
                styleEl.textContent = customCSS;
                target.appendChild(styleEl);
            } else if (styleEl.textContent !== customCSS) {
                styleEl.textContent = customCSS;
            }
        } catch (_) {}
    }

    function blackoutThumbnails() {
        try {
            const shadows = document.querySelectorAll('yt-img-shadow, ytmusic-thumbnail-renderer');
            for (let i = 0; i < shadows.length; i++) {
                shadows[i].style.setProperty('background-color', '#000000', 'important');
                shadows[i].style.setProperty('background', '#000000', 'important');
            }
            const imgs = document.querySelectorAll('ytmusic-thumbnail-renderer img, yt-img-shadow img, ytmusic-player-bar img, ytmusic-player #song-image img');
            for (let i = 0; i < imgs.length; i++) {
                imgs[i].style.setProperty('opacity', '0', 'important');
                imgs[i].style.setProperty('visibility', 'hidden', 'important');
            }
        } catch (_) {}
    }

    function querySelectorDeep(selector, root = document) {
        try {
            const direct = root.querySelector(selector);
            if (direct) return direct;
            const all = root.querySelectorAll('*');
            for (let i = 0; i < all.length; i++) {
                if (all[i].shadowRoot) {
                    const found = querySelectorDeep(selector, all[i].shadowRoot);
                    if (found) return found;
                }
            }
        } catch (_) {}
        return null;
    }

    function dispatchKeyCombo(key, shiftKey = true) {
        try {
            const opts = {
                key: key,
                code: 'Key' + key.toUpperCase(),
                shiftKey: shiftKey,
                bubbles: true,
                cancelable: true
            };
            document.dispatchEvent(new KeyboardEvent('keydown', opts));
            document.dispatchEvent(new KeyboardEvent('keyup', opts));
        } catch (_) {}
    }

    window.__aymControl = {
        play: function() {
            try {
                const v = document.querySelector('video');
                if (v && v.paused) {
                    const p = v.play();
                    if (p && typeof p.catch === 'function') p.catch(() => {});
                } else {
                    const playBtn = querySelectorDeep('#play-pause-button[aria-label*="Play"], #play-pause-button[aria-label*="پخش"], .play-pause-button');
                    if (playBtn) playBtn.click();
                }
                setTimeout(syncPlaybackState, 150);
            } catch (_) {}
        },
        pause: function() {
            try {
                const v = document.querySelector('video');
                if (v && !v.paused) {
                    v.pause();
                } else {
                    const pauseBtn = querySelectorDeep('#play-pause-button[aria-label*="Pause"], #play-pause-button[aria-label*="مکث"], .play-pause-button');
                    if (pauseBtn) pauseBtn.click();
                }
                setTimeout(syncPlaybackState, 150);
            } catch (_) {}
        },
        toggle: function() {
            try {
                const v = document.querySelector('video');
                if (v) {
                    if (v.paused) {
                        const p = v.play();
                        if (p && typeof p.catch === 'function') p.catch(() => {});
                    } else {
                        v.pause();
                    }
                }
                setTimeout(syncPlaybackState, 150);
            } catch (_) {}
        },
        next: function() {
            try {
                const selectors = [
                    'ytmusic-player-bar .next-button',
                    '.next-button',
                    'tp-yt-paper-icon-button.next-button',
                    'yt-icon-button.next-button',
                    '[aria-label="Next song"]',
                    '[aria-label="Next"]',
                    '[aria-label="آهنگ بعدی"]',
                    '[aria-label="بعدی"]'
                ];
                for (const sel of selectors) {
                    const btn = querySelectorDeep(sel);
                    if (btn && !btn.disabled) {
                        btn.click();
                        setTimeout(syncPlaybackState, 400);
                        return;
                    }
                }
                dispatchKeyCombo('n', true);
                setTimeout(syncPlaybackState, 400);
            } catch (_) {}
        },
        previous: function() {
            try {
                const v = document.querySelector('video');
                if (v && v.currentTime > 4) {
                    v.currentTime = 0;
                    setTimeout(syncPlaybackState, 150);
                    return;
                }
                const selectors = [
                    'ytmusic-player-bar .previous-button',
                    '.previous-button',
                    'tp-yt-paper-icon-button.previous-button',
                    'yt-icon-button.previous-button',
                    '[aria-label="Previous song"]',
                    '[aria-label="Previous"]',
                    '[aria-label="آهنگ قبلی"]',
                    '[aria-label="قبلی"]'
                ];
                for (const sel of selectors) {
                    const btn = querySelectorDeep(sel);
                    if (btn && !btn.disabled) {
                        btn.click();
                        setTimeout(syncPlaybackState, 400);
                        return;
                    }
                }
                dispatchKeyCombo('p', true);
                setTimeout(syncPlaybackState, 400);
            } catch (_) {}
        },
        seekTo: function(ms) {
            try {
                const v = document.querySelector('video');
                const num = Number(ms);
                if (v && Number.isFinite(num)) {
                    v.currentTime = Math.max(0, num / 1000);
                    setTimeout(syncPlaybackState, 150);
                }
            } catch (_) {}
        }
    };

    let lastSignature = '';
    function syncPlaybackState() {
        try {
            const v = document.querySelector('video');
            if (!v) return;

            let title = '';
            let artist = '';
            let artwork = '';

            if ('mediaSession' in navigator && navigator.mediaSession.metadata) {
                const m = navigator.mediaSession.metadata;
                title = m.title || '';
                artist = m.artist || '';
                if (m.artwork && m.artwork.length > 0) {
                    artwork = m.artwork[m.artwork.length - 1].src || '';
                }
            }

            if (!title) {
                const el = document.querySelector('ytmusic-player-bar .title, .title.ytmusic-player-bar');
                if (el) title = el.innerText.trim();
            }
            if (!artist) {
                const el = document.querySelector('ytmusic-player-bar .byline, .byline.ytmusic-player-bar');
                if (el) artist = el.innerText.split('•')[0].trim();
            }

            const isPlaying = !v.paused && !v.ended && v.readyState > 2;
            const rawDuration = v.duration;
            const duration = (typeof rawDuration === 'number' && Number.isFinite(rawDuration) && rawDuration > 0)
                ? Math.floor(rawDuration * 1000)
                : 0;
            const rawPosition = v.currentTime;
            const position = (typeof rawPosition === 'number' && Number.isFinite(rawPosition) && rawPosition >= 0)
                ? Math.floor(rawPosition * 1000)
                : 0;

            const sig = `${title}|${artist}|${artwork}|${isPlaying}|${duration}|${Math.floor(position / 2000)}`;
            if (sig !== lastSignature) {
                lastSignature = sig;
                if (window.AndroidBridge && window.AndroidBridge.onPlaybackStateChanged) {
                    window.AndroidBridge.onPlaybackStateChanged(JSON.stringify({
                        title: title || 'AYT Music',
                        artist: artist || 'YouTube Music',
                        artwork: artwork,
                        isPlaying: isPlaying,
                        duration: duration,
                        position: position
                    }));
                }
            }
        } catch (_) {}
    }

    function hookVideoEvents() {
        try {
            const v = document.querySelector('video');
            if (v && !v.dataset.aymHooked) {
                v.dataset.aymHooked = 'true';
                ['play', 'pause', 'ended', 'loadedmetadata', 'seeked', 'durationchange'].forEach(ev => {
                    v.addEventListener(ev, syncPlaybackState);
                });
            }
        } catch (_) {}
    }

    function runAllHooks() {
        ensureStyleInjected();
        blackoutThumbnails();
        hookVideoEvents();
        syncPlaybackState();
    }

    runAllHooks();

    window.addEventListener('yt-navigate-finish', runAllHooks, true);
    window.addEventListener('yt-page-data-updated', runAllHooks, true);

    let timer = null;
    const observer = new MutationObserver(() => {
        if (timer) return;
        timer = setTimeout(() => {
            timer = null;
            runAllHooks();
        }, 250);
    });

    observer.observe(document.documentElement, { childList: true, subtree: true });
    setInterval(runAllHooks, 1500);
})();
