/* ==========================================================================
   Espresso English 5.9.0 — site behaviour (Amber Glass)
   Vanilla JS, no dependencies, no network calls. Readable without JS too.
   ========================================================================== */
(function () {
  "use strict";

  var doc = document;
  var root = doc.documentElement;
  var reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)");

  doc.addEventListener("click", function (e) {
    var link = e.target.closest("a[hreflang]");
    if (link) {
      try { localStorage.setItem("espresso-lang", link.getAttribute("hreflang")); } catch (err) {}
    }
  });

  /* ── Sticky nav + mobile drawer ─────────────────────────────────────── */
  var nav = doc.getElementById("nav");
  var toggle = doc.getElementById("nav-toggle");
  var links = doc.getElementById("nav-links");
  var scrim = doc.getElementById("nav-scrim");

  function onScroll() {
    if (nav) nav.classList.toggle("is-scrolled", window.scrollY > 12);
  }
  window.addEventListener("scroll", onScroll, { passive: true });
  onScroll();

  function closeMenu() {
    if (!links || !toggle) return;
    links.classList.remove("is-open");
    if (scrim) scrim.classList.remove("is-open");
    toggle.setAttribute("aria-expanded", "false");
    toggle.setAttribute("aria-label", "باز کردن منو");
  }
  function openMenu() {
    if (!links || !toggle) return;
    links.classList.add("is-open");
    if (scrim) scrim.classList.add("is-open");
    toggle.setAttribute("aria-expanded", "true");
    toggle.setAttribute("aria-label", "بستن منو");
  }
  if (toggle) {
    toggle.addEventListener("click", function () {
      if (links && links.classList.contains("is-open")) closeMenu();
      else openMenu();
    });
  }
  if (scrim) scrim.addEventListener("click", closeMenu);
  doc.addEventListener("keydown", function (e) {
    if (e.key === "Escape" && links && links.classList.contains("is-open")) {
      closeMenu();
      if (toggle) toggle.focus();
    }
  });

  /* ── Smooth anchor scroll + close drawer ────────────────────────────── */
  doc.addEventListener("click", function (e) {
    var a = e.target.closest('a[href^="#"]');
    if (!a) return;
    var hash = a.getAttribute("href");
    if (!hash || hash === "#") return;
    var target = doc.getElementById(hash.slice(1));
    if (!target) return;
    e.preventDefault();
    closeMenu();
    target.scrollIntoView({ behavior: reduceMotion.matches ? "auto" : "smooth", block: "start" });
    if (history && history.replaceState) history.replaceState(null, "", hash);
  });

  /* ── Scrollspy ──────────────────────────────────────────────────────── */
  var navAnchors = Array.prototype.slice.call(doc.querySelectorAll('.nav__link[href^="#"]'));
  var sections = navAnchors.map(function (a) { return doc.getElementById(a.getAttribute("href").slice(1)); }).filter(Boolean);
  if ("IntersectionObserver" in window && sections.length) {
    var spy = new IntersectionObserver(function (entries) {
      entries.forEach(function (en) {
        if (en.isIntersecting) {
          navAnchors.forEach(function (a) {
            a.classList.toggle("is-active", a.getAttribute("href") === "#" + en.target.id);
          });
        }
      });
    }, { rootMargin: "-25% 0px -65% 0px", threshold: 0 });
    sections.forEach(function (s) { spy.observe(s); });
  }

  /* ── Reveal on scroll ───────────────────────────────────────────────── */
  var revealEls = Array.prototype.slice.call(doc.querySelectorAll(".reveal"));
  if (reduceMotion.matches || !("IntersectionObserver" in window)) {
    revealEls.forEach(function (el) { el.classList.add("is-in"); });
  } else if (revealEls.length) {
    var ro = new IntersectionObserver(function (entries, obs) {
      entries.forEach(function (en) {
        if (en.isIntersecting) { en.target.classList.add("is-in"); obs.unobserve(en.target); }
      });
    }, { rootMargin: "0px 0px -8% 0px", threshold: 0.06 });
    revealEls.forEach(function (el) { ro.observe(el); });
  }

  /* ── Before / After interactive sliders ─────────────────────────────── */
  Array.prototype.slice.call(doc.querySelectorAll(".ba")).forEach(function (box) {
    var range = box.querySelector(".ba__range");
    if (!range) return;
    function update() { box.style.setProperty("--ba", range.value + "%"); }
    range.addEventListener("input", update);
    range.addEventListener("change", update);
    update();
  });

  /* ── Copy helper ────────────────────────────────────────────────────── */
  function copyText(text) {
    if (navigator.clipboard && navigator.clipboard.writeText && window.isSecureContext) {
      return navigator.clipboard.writeText(text);
    }
    return new Promise(function (resolve, reject) {
      var ta = doc.createElement("textarea");
      ta.value = text;
      ta.setAttribute("readonly", "");
      ta.style.position = "fixed";
      ta.style.opacity = "0";
      doc.body.appendChild(ta);
      ta.select();
      try { doc.execCommand("copy") ? resolve() : reject(); } catch (err) { reject(err); }
      doc.body.removeChild(ta);
    });
  }
  Array.prototype.slice.call(doc.querySelectorAll("[data-copy]")).forEach(function (btn) {
    btn.addEventListener("click", function () {
      var text = btn.getAttribute("data-copy");
      var status = doc.querySelector("[data-copy-status]");
      copyText(text).then(function () {
        var old = btn.getAttribute("data-label") || btn.textContent;
        btn.setAttribute("data-label", old);
        btn.textContent = btn.getAttribute("data-copied-label") || "کپی شد ✓";
        if (status) status.textContent = "لینک کپی شد.";
        window.setTimeout(function () { btn.textContent = btn.getAttribute("data-label"); }, 1900);
      }).catch(function () {
        var input = doc.getElementById("apk-link");
        if (input) { input.focus(); input.select(); }
      });
    });
  });

  /* ── Install modal ──────────────────────────────────────────────────── */
  var modal = doc.getElementById("install-modal");
  var lastFocused = null;

  function focusables(container) {
    return Array.prototype.slice.call(container.querySelectorAll('a[href], button:not([disabled]), input:not([disabled]), [tabindex]:not([tabindex="-1"])')).filter(function (el) {
      return el.offsetParent !== null || el === doc.activeElement;
    });
  }
  function openModal() {
    if (!modal) return;
    lastFocused = doc.activeElement;
    modal.classList.add("is-open");
    modal.setAttribute("aria-hidden", "false");
    doc.body.style.overflow = "hidden";
    var f = focusables(modal);
    if (f.length) f[0].focus();
  }
  function closeModal() {
    if (!modal || !modal.classList.contains("is-open")) return;
    modal.classList.remove("is-open");
    modal.setAttribute("aria-hidden", "true");
    doc.body.style.overflow = "";
    if (lastFocused && lastFocused.focus) lastFocused.focus();
  }
  doc.addEventListener("click", function (e) {
    if (e.target.closest("[data-open-install]")) { e.preventDefault(); openModal(); }
    if (e.target.closest("[data-close-modal]")) { e.preventDefault(); closeModal(); }
  });
  if (modal) {
    modal.addEventListener("click", function (e) { if (e.target === modal) closeModal(); });
  }
  doc.addEventListener("keydown", function (e) {
    if (!modal || !modal.classList.contains("is-open")) return;
    if (e.key === "Escape") { closeModal(); return; }
    if (e.key === "Tab") {
      var f = focusables(modal);
      if (!f.length) return;
      var first = f[0], last = f[f.length - 1];
      if (e.shiftKey && doc.activeElement === first) { e.preventDefault(); last.focus(); }
      else if (!e.shiftKey && doc.activeElement === last) { e.preventDefault(); first.focus(); }
    }
  });

  /* ── Multi-video coordination + hero muted preview ──────────────────── */
  var allVideos = Array.prototype.slice.call(doc.querySelectorAll("video"));
  allVideos.forEach(function (v) {
    v.addEventListener("play", function () {
      allVideos.forEach(function (other) { if (other !== v && !other.paused) other.pause(); });
    });
  });

  var heroVideo = doc.getElementById("hero-video");
  var heroToggle = doc.querySelector(".device__play-toggle");
  if (heroVideo && heroToggle) {
    function setHeroLabel() {
      heroToggle.textContent = heroVideo.paused ? heroToggle.getAttribute("data-play") : heroToggle.getAttribute("data-pause");
      heroToggle.setAttribute("aria-pressed", String(!heroVideo.paused));
    }
    heroToggle.addEventListener("click", function (e) {
      e.stopPropagation();
      if (heroVideo.paused) heroVideo.play().catch(function () {});
      else heroVideo.pause();
    });
    heroVideo.addEventListener("play", setHeroLabel);
    heroVideo.addEventListener("pause", setHeroLabel);
    if (reduceMotion.matches) {
      heroVideo.pause();
      heroVideo.removeAttribute("autoplay");
    }
    setHeroLabel();
  }

  /* ── Chapter buttons for the full tour film ─────────────────────────── */
  Array.prototype.slice.call(doc.querySelectorAll(".chapter[data-seek]")).forEach(function (btn) {
    btn.addEventListener("click", function () {
      var sel = btn.getAttribute("data-target") || "#full-tour-video";
      var vid = doc.querySelector(sel);
      if (!vid) return;
      var t = parseFloat(btn.getAttribute("data-seek")) || 0;
      function jump() { try { vid.currentTime = t; } catch (err) {} }
      if (vid.readyState >= 1) { jump(); vid.play().catch(function () {}); }
      else {
        vid.preload = "auto";
        vid.addEventListener("loadedmetadata", function once() { jump(); vid.play().catch(function () {}); }, { once: true });
        vid.load();
      }
    });
  });

  /* ── Landing image zoom lightbox ────────────────────────────────────── */
  var zoomTriggers = Array.prototype.slice.call(doc.querySelectorAll("[data-zoom]"));
  if (zoomTriggers.length) {
    var zb = doc.createElement("div");
    zb.className = "zoombox";
    zb.setAttribute("role", "dialog");
    zb.setAttribute("aria-modal", "true");
    zb.setAttribute("aria-label", "نمایش تصویر");
    zb.innerHTML = '<button type="button" aria-label="بستن">×</button><img alt="">';
    doc.body.appendChild(zb);
    var zbImg = zb.querySelector("img");
    var zbClose = zb.querySelector("button");
    function closeZb() { zb.classList.remove("is-open"); zbImg.removeAttribute("src"); }
    zoomTriggers.forEach(function (el) {
      el.setAttribute("tabindex", "0");
      el.setAttribute("role", "button");
      function open() {
        zbImg.src = el.getAttribute("src");
        zbImg.alt = el.getAttribute("alt") || "";
        zb.classList.add("is-open");
        zbClose.focus();
      }
      el.addEventListener("click", open);
      el.addEventListener("keydown", function (e) { if (e.key === "Enter" || e.key === " ") { e.preventDefault(); open(); } });
    });
    zbClose.addEventListener("click", closeZb);
    zb.addEventListener("click", function (e) { if (e.target === zb) closeZb(); });
    doc.addEventListener("keydown", function (e) { if (e.key === "Escape" && zb.classList.contains("is-open")) closeZb(); });
  }

  /* ── Gallery filter buttons (gallery.html) ─────────────────────────── */
  var filterBtns = Array.prototype.slice.call(doc.querySelectorAll(".filter-btn[data-filter]"));
  if (filterBtns.length) {
    var cards = Array.prototype.slice.call(doc.querySelectorAll("[data-cat]"));
    filterBtns.forEach(function (btn) {
      btn.addEventListener("click", function () {
        var f = btn.getAttribute("data-filter");
        filterBtns.forEach(function (b) { b.classList.toggle("is-active", b === btn); });
        cards.forEach(function (c) {
          var cats = (c.getAttribute("data-cat") || "").split(/\s+/);
          c.style.display = (f === "all" || cats.indexOf(f) !== -1) ? "" : "none";
        });
      });
    });
  }
})();
