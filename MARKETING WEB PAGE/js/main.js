/**
 * ZENVORA MARKETING WEBSITE — MAIN CONTROLLER
 * Architecture: Lenis Smooth Scroll, GSAP ScrollTrigger Integration,
 * Top Progress Bar, Custom Magnetic Cursor, Sticky Smart Header,
 * Mobile Drawer, Theme Switcher, and Fast Skippable Loader.
 */

// Global Configuration
export const ZENVORA_CONFIG = {
  appName: 'Zenvora — AI Document Management',
  appPackage: 'com.xpeartz.zenvora',
  playStoreUrl: 'https://play.google.com/store/apps/details?id=com.xpeartz.zenvora',
  supportEmail: 'help@xpeartz.com',
  companyName: 'Xpeartz',
  version: '1.0.3'
};

document.addEventListener('DOMContentLoaded', () => {
  initTheme();
  initLoader();
  initLenis();
  initScrollProgress();
  initSmartHeader();
  initMobileDrawer();
  initCustomCursor();
  initDownloadModal();
});

/* --------------------------------------------------------------------------
   1. THEME CONTROLLER (LIGHT / DARK)
   -------------------------------------------------------------------------- */
function initTheme() {
  const toggleBtn = document.getElementById('themeToggleBtn');
  const storedTheme = localStorage.getItem('zenvora_theme');
  const prefersDark = window.matchMedia('(prefers-color-scheme: dark)').matches;

  const currentTheme = storedTheme || (prefersDark ? 'dark' : 'light');
  document.documentElement.setAttribute('data-theme', currentTheme);

  if (toggleBtn) {
    toggleBtn.addEventListener('click', () => {
      const active = document.documentElement.getAttribute('data-theme');
      const nextTheme = active === 'dark' ? 'light' : 'dark';
      document.documentElement.setAttribute('data-theme', nextTheme);
      localStorage.setItem('zenvora_theme', nextTheme);
    });
  }
}

/* --------------------------------------------------------------------------
   2. LOADER CONTROLLER (MAX 1.2S, SKIPPABLE, FIRST VISIT ONLY)
   -------------------------------------------------------------------------- */
function initLoader() {
  const loader = document.getElementById('siteLoader');
  const skipBtn = document.getElementById('loaderSkipBtn');
  if (!loader) return;

  const hasVisited = sessionStorage.getItem('zenvora_visited');
  const prefersReduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  // Immediate dismiss if visited before or reduced motion enabled
  if (hasVisited || prefersReduced) {
    loader.classList.add('loader-hidden');
    loader.style.display = 'none';
    return;
  }

  function dismissLoader() {
    if (loader.classList.contains('loader-hidden')) return;
    loader.classList.add('loader-hidden');
    sessionStorage.setItem('zenvora_visited', 'true');
    setTimeout(() => {
      loader.style.display = 'none';
    }, 450);
  }

  // Auto-dismiss within 1.1s (under the 1.2s requirement)
  const timer = setTimeout(dismissLoader, 1100);

  // Allow clicking anywhere or skip button
  if (skipBtn) {
    skipBtn.addEventListener('click', (e) => {
      e.stopPropagation();
      clearTimeout(timer);
      dismissLoader();
    });
  }

  loader.addEventListener('click', () => {
    clearTimeout(timer);
    dismissLoader();
  });

  window.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') {
      clearTimeout(timer);
      dismissLoader();
    }
  }, { once: true });
}

/* --------------------------------------------------------------------------
   3. LENIS SMOOTH SCROLL INTEGRATION
   -------------------------------------------------------------------------- */
let lenisInstance = null;

function initLenis() {
  // Respect user preference for reduced motion
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
    return;
  }

  // Check if Lenis is available globally or via module
  const LenisClass = window.Lenis;
  if (typeof LenisClass !== 'function') {
    return;
  }

  lenisInstance = new LenisClass({
    duration: 1.1,
    easing: (t) => Math.min(1, 1.001 - Math.pow(2, -10 * t)),
    smoothWheel: true,
    wheelMultiplier: 1,
    touchMultiplier: 1.5,
    infinite: false
  });

  // Sync with GSAP ScrollTrigger if present
  if (window.gsap && window.ScrollTrigger) {
    lenisInstance.on('scroll', window.ScrollTrigger.update);
    window.gsap.ticker.add((time) => {
      lenisInstance.raf(time * 1000);
    });
    window.gsap.ticker.lagSmoothing(0);
  } else {
    function raf(time) {
      lenisInstance.raf(time);
      requestAnimationFrame(raf);
    }
    requestAnimationFrame(raf);
  }

  // Internal anchor smooth scroll support
  document.querySelectorAll('a[href^="#"]').forEach((anchor) => {
    anchor.addEventListener('click', (e) => {
      const targetId = anchor.getAttribute('href');
      if (targetId === '#' || targetId === '') return;
      const targetEl = document.querySelector(targetId);
      if (targetEl && lenisInstance) {
        e.preventDefault();
        lenisInstance.scrollTo(targetEl, { offset: -70 });
      }
    });
  });
}

/* --------------------------------------------------------------------------
   4. TOP SCROLL PROGRESS BAR
   -------------------------------------------------------------------------- */
function initScrollProgress() {
  const progressBar = document.getElementById('scrollProgressBar');
  if (!progressBar) return;

  function updateProgress() {
    const scrollY = window.scrollY || window.pageYOffset;
    const docHeight = document.documentElement.scrollHeight - window.innerHeight;
    const progress = docHeight > 0 ? (scrollY / docHeight) * 100 : 0;
    progressBar.style.width = `${progress}%`;
  }

  window.addEventListener('scroll', updateProgress, { passive: true });
  updateProgress();
}

/* --------------------------------------------------------------------------
   5. STICKY SMART HEADER (SHRINK, GLASS BLUR, HIDE ON DOWN, SHOW ON UP)
   -------------------------------------------------------------------------- */
function initSmartHeader() {
  const header = document.getElementById('siteHeader');
  if (!header) return;

  let lastScrollY = window.scrollY;
  const scrollThreshold = 60;

  function onScroll() {
    const currentScrollY = window.scrollY;

    // 1. Scrolled state: frosted glass blur & height shrink
    if (currentScrollY > 20) {
      header.classList.add('header-scrolled');
    } else {
      header.classList.remove('header-scrolled');
    }

    // 2. Hide on scroll down, show on scroll up
    if (currentScrollY > scrollThreshold) {
      if (currentScrollY > lastScrollY + 6) {
        // Scrolling Down -> Hide
        header.classList.add('header-hidden');
      } else if (currentScrollY < lastScrollY - 6) {
        // Scrolling Up -> Reveal
        header.classList.remove('header-hidden');
      }
    } else {
      header.classList.remove('header-hidden');
    }

    lastScrollY = Math.max(0, currentScrollY);
  }

  window.addEventListener('scroll', onScroll, { passive: true });
}

/* --------------------------------------------------------------------------
   6. MOBILE FULL-SCREEN ANIMATED MENU DRAWER
   -------------------------------------------------------------------------- */
function initMobileDrawer() {
  const menuToggle = document.getElementById('menuToggleBtn');
  const mobileDrawer = document.getElementById('mobileNavDrawer');
  const mobileLinks = document.querySelectorAll('.mobile-nav-link');

  if (!menuToggle || !mobileDrawer) return;

  function toggleMenu(open) {
    const shouldOpen = open !== undefined ? open : !mobileDrawer.classList.contains('drawer-open');
    if (shouldOpen) {
      mobileDrawer.classList.add('drawer-open');
      menuToggle.classList.add('is-active');
      menuToggle.setAttribute('aria-expanded', 'true');
      document.body.style.overflow = 'hidden';
      if (lenisInstance) lenisInstance.stop();
    } else {
      mobileDrawer.classList.remove('drawer-open');
      menuToggle.classList.remove('is-active');
      menuToggle.setAttribute('aria-expanded', 'false');
      document.body.style.overflow = '';
      if (lenisInstance) lenisInstance.start();
    }
  }

  menuToggle.addEventListener('click', () => toggleMenu());

  // Close when clicking any menu link
  mobileLinks.forEach((link) => {
    link.addEventListener('click', () => {
      toggleMenu(false);
    });
  });

  // Close on Escape key
  window.addEventListener('keydown', (e) => {
    if (e.key === 'Escape' && mobileDrawer.classList.contains('drawer-open')) {
      toggleMenu(false);
    }
  });
}

/* --------------------------------------------------------------------------
   7. CUSTOM MAGNETIC CURSOR (DESKTOP ONLY)
   -------------------------------------------------------------------------- */
function initCustomCursor() {
  // Disable completely on touch devices
  if (window.matchMedia('(hover: none) or (pointer: coarse)').matches) {
    return;
  }

  const cursor = document.getElementById('customCursor');
  const follower = document.getElementById('customCursorFollower');
  if (!cursor || !follower) return;

  let mouseX = window.innerWidth / 2;
  let mouseY = window.innerHeight / 2;
  let followerX = mouseX;
  let followerY = mouseY;
  let isMoving = false;

  window.addEventListener('mousemove', (e) => {
    mouseX = e.clientX;
    mouseY = e.clientY;
    if (!isMoving) {
      document.body.classList.add('cursor-active');
      isMoving = true;
    }
    cursor.style.transform = `translate3d(${mouseX}px, ${mouseY}px, 0) translate(-50%, -50%)`;
  });

  // Smooth trailing follower animation
  function animateFollower() {
    followerX += (mouseX - followerX) * 0.16;
    followerY += (mouseY - followerY) * 0.16;
    follower.style.transform = `translate3d(${followerX}px, ${followerY}px, 0) translate(-50%, -50%)`;
    requestAnimationFrame(animateFollower);
  }
  requestAnimationFrame(animateFollower);

  // Scale up cursor on interactive targets
  const interactiveSelector = 'a, button, input, .folded-corner-card, .btn-play-store';
  document.querySelectorAll(interactiveSelector).forEach((el) => {
    el.addEventListener('mouseenter', () => {
      document.body.classList.add('cursor-hover');
    });
    el.addEventListener('mouseleave', () => {
      document.body.classList.remove('cursor-hover');
    });
  });
}

/* --------------------------------------------------------------------------
   8. GOOGLE PLAY DOWNLOAD MODAL (ACCESSIBLE COMING SOON / STATUS)
   -------------------------------------------------------------------------- */
function initDownloadModal() {
  const modal = document.getElementById('siteModalOverlay');
  const closeBtn = document.getElementById('modalCloseBtn');
  const confirmBtn = document.getElementById('modalConfirmBtn');
  const triggers = document.querySelectorAll('.play-store-trigger');

  if (!modal) return;

  function openModal() {
    modal.classList.add('modal-visible');
    modal.setAttribute('aria-hidden', 'false');
    document.body.style.overflow = 'hidden';
    if (lenisInstance) lenisInstance.stop();
  }

  function closeModal() {
    modal.classList.remove('modal-visible');
    modal.setAttribute('aria-hidden', 'true');
    document.body.style.overflow = '';
    if (lenisInstance) lenisInstance.start();
  }

  triggers.forEach((trigger) => {
    trigger.addEventListener('click', (e) => {
      if (ZENVORA_CONFIG.playStoreUrl) {
        window.open(ZENVORA_CONFIG.playStoreUrl, '_blank', 'noopener,noreferrer');
      } else {
        e.preventDefault();
        openModal();
      }
    });
  });

  if (closeBtn) closeBtn.addEventListener('click', closeModal);
  if (confirmBtn) confirmBtn.addEventListener('click', closeModal);
  modal.addEventListener('click', (e) => {
    if (e.target === modal) closeModal();
  });
  window.addEventListener('keydown', (e) => {
    if (e.key === 'Escape' && modal.classList.contains('modal-visible')) {
      closeModal();
    }
  });
}
