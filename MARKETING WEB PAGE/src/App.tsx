import { useCallback, useEffect, useRef, useState } from 'react';
import gsap from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';
import Lenis from 'lenis';
import { AppShowcase } from './components/AppShowcase';
import { BeforeAfter } from './components/BeforeAfter';
import { CTABanner } from './components/CTABanner';
import { FAQ } from './components/FAQ';
import { FeatureRow } from './components/FeatureRow';
import { Footer } from './components/Footer';
import { Hero } from './components/Hero';
import { HowItWorks } from './components/HowItWorks';
import { LegalPageView, PlayStoreModal } from './components/LegalPages';
import { Navbar } from './components/Navbar';
import { Pricing } from './components/Pricing';
import { Privacy } from './components/Privacy';
import {
  KineticVelocityTrack,
  ScrollProgressRail,
  ScrollScrubStatement,
} from './components/ScrollMotion';
import { Stats } from './components/Stats';
import { Testimonials } from './components/Testimonials';
import { ToolsGrid } from './components/ToolsGrid';
import { ZenAI } from './components/ZenAI';
import { RegionProvider, useRegion } from './context/RegionContext';
import { AppRoute, parseRoute, withBaseUrl } from './utils/zenvoraLogic';

gsap.registerPlugin(ScrollTrigger);

function MainContent({
  route,
  onNavigate,
  onOpenPlayModal,
  scrollToTarget,
}: {
  route: AppRoute;
  onNavigate: (route: AppRoute, hash?: string) => void;
  onOpenPlayModal: () => void;
  scrollToTarget: (target: string | number) => void;
}) {
  const { region } = useRegion();

  return (
    <>
      {/* Global Fixed Tiranga Ambient Background across entire website for India edition */}
      {region === 'india' && (
        <div
          aria-hidden="true"
          className="pointer-events-none fixed inset-0 z-0 overflow-hidden select-none"
        >
          <img
            src={withBaseUrl('assets/hero-tiranga-bg.jpg')}
            alt=""
            aria-hidden="true"
            className="h-full w-full object-cover object-top opacity-20 mix-blend-multiply sm:opacity-25"
          />
          <div className="absolute inset-0 bg-gradient-to-b from-white/20 via-transparent to-white/40" />
        </div>
      )}

      <Navbar
        currentRoute={route}
        onNavigate={onNavigate}
        onOpenPlayModal={onOpenPlayModal}
      />

      {route === '/' ? (
        <main>
          <Hero
            onOpenPlayModal={onOpenPlayModal}
            onScrollTo={(hash) => scrollToTarget(hash)}
          />
          <ScrollScrubStatement />
          <AppShowcase />
          <BeforeAfter />
          <KineticVelocityTrack />
          <Stats />
          <FeatureRow />
          <ToolsGrid />
          <HowItWorks />
          <ZenAI />
          <Privacy onNavigate={(r) => onNavigate(r)} />
          <Pricing onOpenPlayModal={onOpenPlayModal} />
          <Testimonials />
          <CTABanner onOpenPlayModal={onOpenPlayModal} />
          <FAQ />
        </main>
      ) : (
        <LegalPageView route={route} onNavigate={(r) => onNavigate(r)} />
      )}

      <Footer currentRoute={route} onNavigate={onNavigate} />
    </>
  );
}

export default function App() {
  const [route, setRoute] = useState<AppRoute>(() =>
    typeof window !== 'undefined' ? parseRoute(window.location.pathname) : '/'
  );
  const [playModalOpen, setPlayModalOpen] = useState(false);
  const lenisRef = useRef<Lenis | null>(null);

  // Sync Lenis buttery smooth scroll with GSAP ScrollTrigger ticker (calibrated for Windows mouse wheels)
  useEffect(() => {
    const lenis = new Lenis({
      duration: 1.2,
      easing: (t) => Math.min(1, 1.001 - Math.pow(2, -10 * t)),
      orientation: 'vertical',
      gestureOrientation: 'vertical',
      smoothWheel: true,
      wheelMultiplier: 1.25, // Noticeable, silky smooth glide for Windows notched mouse wheels
      touchMultiplier: 1.8,
      infinite: false,
    });
    lenisRef.current = lenis;

    lenis.on('scroll', ScrollTrigger.update);

    const tick = (time: number) => {
      lenis.raf(time * 1000);
    };
    gsap.ticker.add(tick);
    gsap.ticker.lagSmoothing(0);

    return () => {
      gsap.ticker.remove(tick);
      lenis.destroy();
      lenisRef.current = null;
    };
  }, []);

  // Intercept in-page hash links so Lenis smoothly glides to every section
  const scrollToTarget = useCallback((target: string | number) => {
    if (lenisRef.current) {
      lenisRef.current.scrollTo(target, {
        duration: 1.25,
        easing: (t: number) => (t === 1 ? 1 : 1 - Math.pow(2, -10 * t)),
      });
      return;
    }
    if (typeof target === 'number') {
      window.scrollTo({ top: target, behavior: 'smooth' });
    } else {
      document.querySelector(target)?.scrollIntoView({ behavior: 'smooth' });
    }
  }, []);

  useEffect(() => {
    const onPopState = () => setRoute(parseRoute(window.location.pathname));
    window.addEventListener('popstate', onPopState);
    return () => window.removeEventListener('popstate', onPopState);
  }, []);

  useEffect(() => {
    const timer = window.setTimeout(() => ScrollTrigger.refresh(), 140);
    return () => window.clearTimeout(timer);
  }, [route]);

  const handleNavigate = useCallback(
    (nextRoute: AppRoute, hash?: string) => {
      const hasPrefix = window.location.pathname.startsWith('/zenvora');
      const basePath = hasPrefix ? '/zenvora' : '';
      const targetPath = nextRoute === '/' ? (basePath || '/') : `${basePath}${nextRoute}`;
      if (window.location.pathname !== targetPath) {
        window.history.pushState({}, '', hash ? `${targetPath}${hash}` : targetPath);
      }
      setRoute(nextRoute);
      if (hash) {
        window.setTimeout(() => scrollToTarget(hash), 70);
      } else {
        scrollToTarget(0);
      }
    },
    [scrollToTarget]
  );

  return (
    <RegionProvider>
      <div className="min-h-screen overflow-x-clip bg-white text-[#0B1B3F]">
        <ScrollProgressRail />
        <MainContent
          route={route}
          onNavigate={handleNavigate}
          onOpenPlayModal={() => setPlayModalOpen(true)}
          scrollToTarget={scrollToTarget}
        />
        <PlayStoreModal open={playModalOpen} onClose={() => setPlayModalOpen(false)} />
      </div>
    </RegionProvider>
  );
}
