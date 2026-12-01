(() => {
  const slides = Array.from(document.querySelectorAll('.slide'));
  const total = slides.length;
  const counter = document.getElementById('counter');
  const progress = document.getElementById('progress');
  const live = document.getElementById('live');
  const overview = document.getElementById('overview');
  const help = document.getElementById('help');
  const overviewGrid = document.getElementById('overviewGrid');
  const prevButton = document.getElementById('prev');
  const nextButton = document.getElementById('next');
  const overviewButton = document.getElementById('overviewButton');
  const helpButton = document.getElementById('helpButton');
  let current = 0;
  let lastFocus = null;

  const pad = (value) => String(value).padStart(2, '0');

  function fit() {
    const scale = Math.min(window.innerWidth / 1280, window.innerHeight / 720);
    slides.forEach((slide) => slide.style.setProperty('--scale', String(scale)));
  }

  function setHash(index) {
    const nextHash = `#slide-${index + 1}`;
    if (window.location.hash !== nextHash) {
      history.replaceState(null, '', nextHash);
    }
  }

  function show(index, options = {}) {
    const next = Math.max(0, Math.min(index, total - 1));
    current = next;

    slides.forEach((slide, slideIndex) => {
      const active = slideIndex === current;
      slide.classList.toggle('is-active', active);
      slide.setAttribute('aria-hidden', active ? 'false' : 'true');
    });

    counter.textContent = `${pad(current + 1)} / ${pad(total)}`;
    progress.style.width = `${((current + 1) / total) * 100}%`;
    document.title = `${slides[current].dataset.title || 'DigitaCourse'} — DigitaCourse`;
    live.textContent = `Slide ${current + 1} de ${total}: ${slides[current].dataset.title || ''}`;

    if (options.hash !== false) {
      setHash(current);
    }

    document.querySelectorAll('.overview-item').forEach((item, itemIndex) => {
      item.classList.toggle('is-current', itemIndex === current);
    });
  }

  function openOverlay(element) {
    lastFocus = document.activeElement;
    element.classList.add('is-open');
    const closeButton = element.querySelector('[data-close]');
    if (closeButton) {
      closeButton.focus();
    }
  }

  function closeOverlay(element) {
    element.classList.remove('is-open');
    if (lastFocus && typeof lastFocus.focus === 'function') {
      lastFocus.focus();
    }
  }

  function closeAll() {
    [overview, help].forEach((element) => {
      if (element.classList.contains('is-open')) {
        closeOverlay(element);
      }
    });
  }

  function buildOverview() {
    slides.forEach((slide, index) => {
      const button = document.createElement('button');
      button.type = 'button';
      button.className = 'overview-item';
      button.innerHTML = `<span>${pad(index + 1)}</span><span>${slide.dataset.title || 'Slide'}</span>`;
      button.addEventListener('click', () => {
        show(index);
        closeOverlay(overview);
      });
      overviewGrid.appendChild(button);
    });
  }

  prevButton.addEventListener('click', () => show(current - 1));
  nextButton.addEventListener('click', () => show(current + 1));
  overviewButton.addEventListener('click', () => openOverlay(overview));
  helpButton.addEventListener('click', () => openOverlay(help));

  document.querySelectorAll('[data-close]').forEach((button) => {
    button.addEventListener('click', () => {
      const overlay = document.getElementById(button.dataset.close);
      if (overlay) {
        closeOverlay(overlay);
      }
    });
  });

  [overview, help].forEach((overlay) => {
    overlay.addEventListener('click', (event) => {
      if (event.target === overlay) {
        closeOverlay(overlay);
      }
    });
  });

  document.addEventListener('keydown', (event) => {
    const tag = event.target.tagName;
    if (tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT') {
      return;
    }

    if (event.key === 'Escape') {
      closeAll();
      return;
    }

    if (overview.classList.contains('is-open') || help.classList.contains('is-open')) {
      return;
    }

    if (event.key === 'ArrowRight' || event.key === 'PageDown' || event.key === ' ') {
      event.preventDefault();
      show(current + 1);
      return;
    }

    if (event.key === 'ArrowLeft' || event.key === 'PageUp') {
      event.preventDefault();
      show(current - 1);
      return;
    }

    if (event.key === 'Home') {
      event.preventDefault();
      show(0);
      return;
    }

    if (event.key === 'End') {
      event.preventDefault();
      show(total - 1);
      return;
    }

    if (event.key === 'o' || event.key === 'O') {
      event.preventDefault();
      openOverlay(overview);
      return;
    }

    if (event.key === '?' || (event.key === '/' && event.shiftKey)) {
      event.preventDefault();
      openOverlay(help);
      return;
    }

    if (event.key === 'f' || event.key === 'F') {
      event.preventDefault();
      if (!document.fullscreenElement) {
        document.documentElement.requestFullscreen?.();
      } else {
        document.exitFullscreen?.();
      }
    }
  });

  let touchStartX = null;
  document.addEventListener(
    'touchstart',
    (event) => {
      touchStartX = event.changedTouches[0]?.clientX ?? null;
    },
    { passive: true },
  );

  document.addEventListener(
    'touchend',
    (event) => {
      if (touchStartX === null) return;
      const endX = event.changedTouches[0]?.clientX ?? touchStartX;
      const delta = endX - touchStartX;
      touchStartX = null;
      if (Math.abs(delta) < 45) return;
      show(current + (delta < 0 ? 1 : -1));
    },
    { passive: true },
  );

  window.addEventListener('resize', fit);
  window.addEventListener('orientationchange', fit);
  window.addEventListener('hashchange', () => {
    const match = window.location.hash.match(/^#slide-(\d+)$/);
    if (match) {
      show(Number(match[1]) - 1, { hash: false });
    }
  });

  slides.forEach((slide, index) => {
    const page = slide.querySelector('.page');
    if (page) {
      page.textContent = pad(index + 1);
    }
  });

  buildOverview();
  fit();
  const initialMatch = window.location.hash.match(/^#slide-(\d+)$/);
  show(initialMatch ? Number(initialMatch[1]) - 1 : 0, { hash: false });
  document.fonts?.ready.then(fit);
})();
