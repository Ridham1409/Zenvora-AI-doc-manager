import React, { useEffect, useRef, useState } from 'react';
import gsap from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';
import { useGSAP } from '@gsap/react';
import { useRegion } from '../context/RegionContext';

gsap.registerPlugin(ScrollTrigger, useGSAP);

const AnimatedCounter: React.FC<{ target: number; suffix: string }> = ({ target, suffix }) => {
  const ref = useRef<HTMLSpanElement>(null);
  const [display, setDisplay] = useState(target === 0 ? 0 : target);

  useEffect(() => {
    const el = ref.current;
    if (!el || target === 0) return;

    const obj = { val: 0 };
    const st = ScrollTrigger.create({
      trigger: el,
      start: 'top 90%',
      once: true,
      onEnter: () => {
        gsap.to(obj, {
          val: target,
          duration: 1.05,
          ease: 'power3.out',
          onUpdate: () => setDisplay(Math.round(obj.val)),
        });
      },
    });
    return () => st.kill();
  }, [target]);

  return (
    <span ref={ref} className="tabular-nums">
      {display}
      {suffix}
    </span>
  );
};

export const Stats: React.FC = () => {
  const { content } = useRegion();
  const sectionRef = useRef<HTMLElement>(null);

  useGSAP(
    () => {
      const root = sectionRef.current;
      if (!root) return;
      const items = root.querySelectorAll<HTMLElement>('.stat-item');

      gsap.fromTo(
        items,
        { autoAlpha: 0, y: 24 },
        {
          autoAlpha: 1,
          y: 0,
          duration: 0.65,
          stagger: 0.1,
          ease: 'power3.out',
          clearProps: 'transform,opacity,visibility',
          scrollTrigger: {
            trigger: root,
            start: 'top 86%',
            once: true,
          },
        }
      );
    },
    { scope: sectionRef }
  );

  return (
    <section ref={sectionRef} aria-label="Key Zenvora facts" className="px-4 py-8 sm:px-6 lg:px-8 lg:py-14">
      <div className="mx-auto max-w-[1160px] rounded-[28px] border border-[#E6EEFF] bg-white px-6 py-8 shadow-[0_20px_60px_rgba(45,95,216,0.08)] sm:px-10">
        <div className="grid grid-cols-1 divide-y divide-[#E6EEFF] sm:grid-cols-2 sm:divide-y-0 lg:grid-cols-4 lg:divide-x">
          {content.stats.map((stat, idx) => (
            <div
              key={stat.label}
              className={`stat-item flex flex-col items-center py-5 text-center sm:px-6 lg:py-2 ${
                idx === 1 || idx === 3 ? 'sm:border-l sm:border-[#E6EEFF] lg:border-l' : ''
              }`}
            >
              <p className="font-[var(--font-display)] text-4xl font-extrabold tracking-[-0.03em] text-[#0B1B3F] sm:text-[42px]">
                <span className={idx === 1 ? 'zenvora-gradient-text' : ''}>
                  <AnimatedCounter target={stat.value} suffix={stat.suffix} />
                </span>
              </p>
              <p className="mt-1.5 text-sm font-bold text-[#0B1B3F]">{stat.label}</p>
              <p className="mt-1 text-xs text-[#5B6784]">{stat.detail}</p>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
};
