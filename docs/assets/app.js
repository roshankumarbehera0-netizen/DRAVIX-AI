// DRAVIX AI — interactions: reveal, terminal typing, counters, nav state
(function () {
  "use strict";

  /* ---------- scroll reveal (staggered) ---------- */
  const reveals = document.querySelectorAll(".reveal");
  if ("IntersectionObserver" in window && reveals.length) {
    const io = new IntersectionObserver(
      (entries) => {
        entries.forEach((e) => {
          if (e.isIntersecting) {
            e.target.classList.add("visible");
            io.unobserve(e.target);
          }
        });
      },
      { threshold: 0.1, rootMargin: "0px 0px -40px 0px" }
    );
    reveals.forEach((el) => io.observe(el));
  } else {
    reveals.forEach((el) => el.classList.add("visible"));
  }

  /* ---------- nav scroll state ---------- */
  const nav = document.querySelector("nav");
  if (nav) {
    const onScroll = () => nav.classList.toggle("scrolled", window.scrollY > 24);
    window.addEventListener("scroll", onScroll, { passive: true });
    onScroll();
  }

  /* ---------- animated terminal (hero) ---------- */
  const termBody = document.querySelector(".term-body");
  if (termBody) {
    const script = [
      { cls: "prompt", text: "$ dravix \"build a folder watcher that renames files by date\"" },
      { cls: "dim",   text: "▸ session started · dravix-lite · local engine" },
      { cls: "dim",   text: "▸ listening for context… scanning workspace" },
      { cls: "ai",    text: "Reading directory structure… 14 files indexed." },
      { cls: "ai",    text: "Writing watch_folder.py — watchdog + rename rules" },
      { cls: "ok",    text: "✓ created watch_folder.py" },
      { cls: "ok",    text: "✓ created rename_rules.json" },
      { cls: "ok",    text: "✓ test run passed — 3 files renamed correctly" },
      { cls: "dim",   text: "Done. Say \"run it\" to start watching." },
    ];

    let li = 0, ci = 0, out = [];

    function addLine(text, cls, instant) {
      const div = document.createElement("div");
      div.className = "t-line " + cls;
      div.innerHTML = text;
      termBody.appendChild(div);
      while (termBody.children.length > 40) termBody.removeChild(termBody.firstChild);
      termBody.scrollTop = termBody.scrollHeight;
    }

    function typeNext() {
      if (li >= script.length) {
        // loop: clear and restart after pause
        setTimeout(() => {
          termBody.innerHTML = "";
          li = 0; ci = 0;
          setTimeout(typeNext, 600);
        }, 6000);
        return;
      }
      const line = script[li];
      if (ci === 0) {
        // typing cursor line
        const cur = document.createElement("div");
        cur.className = "t-line cursor";
        cur.id = "typing-line";
        termBody.appendChild(cur);
        termBody.scrollTop = termBody.scrollHeight;
      }
      const cur = document.getElementById("typing-line");
      if (ci < line.text.length) {
        cur.innerHTML = line.text.slice(0, ++ci);
        const speed = line.cls === "prompt" ? 34 : 14;
        setTimeout(typeNext, speed + Math.random() * 30);
      } else {
        cur.className = "t-line " + line.cls;
        cur.removeAttribute("id");
        li++; ci = 0;
        const pause = line.cls === "prompt" ? 350 : line.cls === "ok" ? 260 : 520;
        setTimeout(typeNext, pause);
      }
    }

    // start when hero terminal scrolls into view
    const term = termBody.closest(".term");
    if ("IntersectionObserver" in window && term) {
      const tio = new IntersectionObserver((entries) => {
        entries.forEach((e) => {
          if (e.isIntersecting) { tio.disconnect(); setTimeout(typeNext, 700); }
        });
      }, { threshold: 0.3 });
      tio.observe(term);
    } else {
      setTimeout(typeNext, 800);
    }
  }

  /* ---------- animated counters ---------- */
  const counters = document.querySelectorAll("[data-count]");
  if (counters.length && "IntersectionObserver" in window) {
    const cio = new IntersectionObserver((entries) => {
      entries.forEach((e) => {
        if (!e.isIntersecting) return;
        cio.unobserve(e.target);
        const el = e.target;
        const target = parseFloat(el.dataset.count);
        const suffix = el.dataset.suffix || "";
        const dur = 1400;
        const t0 = performance.now();
        const tick = (t) => {
          const p = Math.min((t - t0) / dur, 1);
          const eased = 1 - Math.pow(1 - p, 3);
          el.textContent = Math.round(target * eased) + suffix;
          if (p < 1) requestAnimationFrame(tick);
        };
        requestAnimationFrame(tick);
      });
    }, { threshold: 0.6 });
    counters.forEach((el) => cio.observe(el));
  }
})();
