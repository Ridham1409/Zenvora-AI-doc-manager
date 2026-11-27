import React from 'react';
import { ShieldCheck, Sparkles, UserRound } from 'lucide-react';
import { useRegion } from '../context/RegionContext';
import { SHOW_TESTIMONIALS } from '../data/content';
import { Reveal, ZenvoraLogoMark } from './ZenvoraLogo';

export const Testimonials: React.FC = () => {
  const { content, region } = useRegion();
  const { founderNote, placeholderReviews } = content.socialProof;

  return (
    <section aria-label="Founder note and community proof" className="px-4 py-14 sm:px-6 lg:px-8 lg:py-22">
      <div className="mx-auto max-w-[1040px]">
        {/* Reference A Testimonial Block — strictly hidden behind SHOW_TESTIMONIALS until real Play Store reviews exist */}
        {SHOW_TESTIMONIALS ? (
          <div className="space-y-12">
            {placeholderReviews.map((review) => (
              <Reveal key={review.id}>
                <div className="grid grid-cols-1 items-center gap-10 lg:grid-cols-12">
                  {/* Left: Reference A rounded colored square + floating badge */}
                  <div className="relative mx-auto flex w-full max-w-[300px] items-center justify-center py-6 lg:col-span-5">
                    <div className="relative h-56 w-56 rounded-[32px] bg-gradient-to-br from-[#EAF2FF] to-[#DCE8FF] p-6 flex items-center justify-center shadow-[0_20px_50px_rgba(47,107,255,0.12)]">
                      <UserRound className="h-20 w-20 text-[#2F6BFF]/70" aria-hidden="true" />
                    </div>
                    <div className="zenvora-glass-card absolute -top-1 right-2 px-3.5 py-2 text-xs font-bold text-[#0B1B3F]">
                      Verified Play Store Review
                    </div>
                  </div>

                  {/* Right: Big Quote Icon + Quote */}
                  <div className="lg:col-span-7">
                    <span
                      aria-hidden="true"
                      className="block font-serif text-7xl leading-none text-[#2F6BFF]"
                    >
                      “
                    </span>
                    <blockquote className="-mt-3 text-xl font-bold leading-relaxed text-[#0B1B3F]">
                      {review.quote}
                    </blockquote>
                    <p className="mt-4 text-sm font-extrabold text-[#0B1B3F]">{review.author}</p>
                    <p className="text-xs text-[#5B6784]">{review.role}</p>
                  </div>
                </div>
              </Reveal>
            ))}
          </div>
        ) : (
          /* Visible Alternative Block in exact Reference A visual architecture: Built in Bharat by Xpeartz */
          <Reveal>
            <div className="grid grid-cols-1 items-center gap-12 lg:grid-cols-12">
              {/* Left Layered Visual Collage (Reference A rounded square + floating pill + bottom blue card) */}
              <div className="relative mx-auto flex w-full max-w-[340px] justify-center py-8 lg:col-span-5">
                {/* Floating top-right glass badge */}
                {region === 'india' ? (
                  <div className="zenvora-glass-card absolute right-0 top-2 z-20 inline-flex items-center gap-2 rounded-full border border-orange-200/90 bg-gradient-to-r from-orange-50 via-white to-emerald-50 px-4 py-2 text-xs font-bold text-[#C2410C] shadow-sm">
                    <span>🇮🇳</span>
                    <span>{founderNote.badge}</span>
                  </div>
                ) : (
                  <div className="zenvora-glass-card absolute right-0 top-2 z-20 inline-flex items-center gap-2 rounded-full px-4 py-2 text-xs font-bold text-[#0B1B3F]">
                    <Sparkles className="h-3.5 w-3.5 text-[#2F6BFF]" aria-hidden="true" />
                    <span>{founderNote.badge}</span>
                  </div>
                )}

                {/* Soft sky-blue rounded brand frame */}
                <div className="relative flex h-64 w-64 flex-col items-center justify-center rounded-[34px] border border-[#DCE6FF] bg-gradient-to-br from-[#EAF2FF] via-[#DCE8FF] to-[#CFE0FF] p-6 text-center shadow-[0_24px_60px_rgba(45,95,216,0.14)]">
                  <div className="flex h-24 w-24 items-center justify-center rounded-3xl bg-white p-4 shadow-[0_14px_32px_rgba(45,95,216,0.2)]">
                    <ZenvoraLogoMark className="h-16 w-16" />
                  </div>
                  <p className="mt-4 font-[var(--font-display)] text-sm font-extrabold text-[#0B1B3F]">
                    {founderNote.photoPlaceholderLabel}
                  </p>
                  <p className="mt-0.5 text-[11px] font-medium text-[#5B6784]">
                    Xpeartz · Android Utility Studio
                  </p>
                </div>

                {/* Bottom-right overlapping blue accent card (Reference A collage geometry) */}
                <div
                  className={`absolute -bottom-2 right-2 z-20 rounded-[22px] px-4 py-3.5 text-white shadow-[0_18px_38px_rgba(47,107,255,0.36)] ${
                    region === 'india'
                      ? 'border border-orange-200/40 bg-gradient-to-br from-[#0B1B3F] via-[#152957] to-[#046A38]'
                      : 'bg-gradient-to-br from-[#2F6BFF] to-[#1D4ED8]'
                  }`}
                >
                  <div className="flex items-center gap-2 text-xs font-bold">
                    <ShieldCheck className="h-4 w-4 text-[#22C7A9]" aria-hidden="true" />
                    <span>100% On-Device</span>
                  </div>
                  <p className="mt-1 text-[11px] text-blue-100">
                    {region === 'india' ? '🇮🇳 Made in Bharat · Xpeartz' : 'Private by Design · Xpeartz'}
                  </p>
                </div>
              </div>

              {/* Right: Big Quote Icon + Founder Note */}
              <div className="lg:col-span-7">
                <span
                  aria-hidden="true"
                  className="block font-serif text-7xl leading-none text-[#2F6BFF] select-none"
                >
                  “
                </span>
                <blockquote className="-mt-3 text-xl font-bold leading-relaxed tracking-[-0.015em] text-[#0B1B3F] sm:text-2xl">
                  “{founderNote.quote}”
                </blockquote>

                <div className="mt-6 flex flex-wrap items-center gap-3">
                  <div>
                    <p className="font-[var(--font-display)] text-base font-extrabold text-[#0B1B3F]">
                      {founderNote.author}
                    </p>
                    <p className="text-xs font-semibold text-[#5B6784]">{founderNote.role}</p>
                  </div>
                  <span className="h-5 w-[1px] bg-[#DCE6FF]" aria-hidden="true" />
                  <span
                    className={`rounded-full px-3 py-1 text-xs font-bold ${
                      region === 'india'
                        ? 'border border-orange-200/90 bg-gradient-to-r from-orange-50 via-white to-emerald-50 text-[#C2410C]'
                        : 'bg-[#F3F7FF] text-[#2F6BFF]'
                    }`}
                  >
                    {region === 'india' ? `🇮🇳 ${founderNote.badge}` : founderNote.badge}
                  </span>
                </div>
              </div>
            </div>
          </Reveal>
        )}
      </div>
    </section>
  );
};
