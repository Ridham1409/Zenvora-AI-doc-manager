import React from 'react';
import { ArrowRight, Check, Sparkles } from 'lucide-react';
import { useRegion } from '../context/RegionContext';
import { MaskedTextReveal } from './ScrollMotion';
import { Reveal } from './ZenvoraLogo';

interface PricingProps {
  onOpenPlayModal: () => void;
}

export const Pricing: React.FC<PricingProps> = ({ onOpenPlayModal }) => {
  const { content } = useRegion();
  return (
    <section id="pricing" className="px-4 py-16 sm:px-6 lg:px-8 lg:py-24">
      <div className="mx-auto max-w-[960px]">
        <div className="mx-auto max-w-2xl text-center">
          <MaskedTextReveal>
            <h2 className="text-[clamp(28px,4vw,44px)] font-extrabold leading-[1.1] tracking-[-0.03em] text-[#0B1B3F]">
              {content.pricing.headingLead}{' '}
              <span className="zenvora-gradient-text">{content.pricing.headingHighlight}</span>
            </h2>
          </MaskedTextReveal>
          <Reveal delay={0.08}>
            <p className="mt-3 text-base text-[#5B6784]">{content.pricing.subtext}</p>
          </Reveal>
        </div>

        <div className="mt-12 grid grid-cols-1 gap-6 md:grid-cols-2">
          {content.pricing.plans.map((plan, idx) => (
            <Reveal key={plan.id} delay={idx * 0.08}>
              <div
                className={`relative h-full rounded-[28px] p-[2px] transition-transform duration-200 hover:-translate-y-1 ${
                  plan.recommended
                    ? 'bg-gradient-to-br from-[#2F6BFF] via-[#5B9BFF] to-[#22C7A9] shadow-[0_24px_65px_rgba(47,107,255,0.2)]'
                    : 'bg-[#E6EEFF] shadow-[0_18px_48px_rgba(47,107,255,0.07)]'
                }`}
              >
                <div className="relative flex h-full flex-col justify-between rounded-[26px] bg-white p-7 sm:p-8">
                  {plan.badge && (
                    <span className="absolute -top-3.5 right-6 inline-flex items-center gap-1 rounded-full bg-gradient-to-r from-[#2F6BFF] to-[#5B9BFF] px-3.5 py-1 text-xs font-bold text-white shadow-[0_8px_20px_rgba(47,107,255,0.4)]">
                      <Sparkles className="h-3 w-3" aria-hidden="true" />
                      {plan.badge}
                    </span>
                  )}

                  <div>
                    <h3 className="text-xl font-extrabold text-[#0B1B3F]">{plan.name}</h3>
                    <p className="mt-1.5 text-sm text-[#5B6784]">{plan.description}</p>

                    <div className="mt-6 flex flex-wrap items-baseline gap-2">
                      {plan.originalPrice && (
                        <span className="font-[var(--font-display)] text-2xl font-bold tracking-tight text-[#94A3B8] line-through decoration-[#EF4444] decoration-2 sm:text-3xl">
                          {plan.originalPrice}
                        </span>
                      )}
                      <span className="font-[var(--font-display)] text-4xl font-extrabold tracking-[-0.03em] text-[#0B1B3F] sm:text-5xl">
                        {plan.price}
                      </span>
                      <span
                        className={`text-sm font-bold ${
                          plan.recommended ? 'text-[#16A34A]' : 'text-[#5B6784]'
                        }`}
                      >
                        {plan.period}
                      </span>
                    </div>

                    {plan.urgencyText && (
                      <div className="mt-3 inline-flex items-center gap-2 rounded-full border border-emerald-200 bg-emerald-50/90 px-3.5 py-1 text-xs font-bold text-emerald-800 shadow-xs">
                        <span className="relative flex h-2 w-2">
                          <span className="absolute inline-flex h-full w-full animate-ping rounded-full bg-emerald-400 opacity-75" />
                          <span className="relative inline-flex h-2 w-2 rounded-full bg-emerald-500" />
                        </span>
                        <span>{plan.urgencyText}</span>
                      </div>
                    )}

                    <ul className="mt-6 space-y-3 border-t border-[#EEF3FF] pt-6">
                      {plan.features.map((feat) => (
                        <li key={feat} className="flex items-start gap-2.5 text-sm text-[#334155]">
                          <span className="mt-0.5 flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-[#22C7A9]/15 text-[#16A34A]">
                            <Check className="h-3 w-3 stroke-[3]" aria-hidden="true" />
                          </span>
                          <span>{feat}</span>
                        </li>
                      ))}
                    </ul>
                  </div>

                  <button
                    type="button"
                    onClick={onOpenPlayModal}
                    className={`group mt-8 inline-flex min-h-[48px] w-full items-center justify-center gap-2 px-6 py-3 text-sm font-bold cursor-pointer ${
                      plan.recommended ? 'zenvora-btn-primary' : 'zenvora-btn-secondary'
                    }`}
                  >
                    <span>{plan.cta}</span>
                    <ArrowRight
                      className="h-4 w-4 transition-transform group-hover:translate-x-0.5"
                      aria-hidden="true"
                    />
                  </button>
                </div>
              </div>
            </Reveal>
          ))}
        </div>

        <p className="mt-6 text-center text-xs font-medium text-[#5B6784]">
          {content.pricing.footnote}
        </p>
      </div>
    </section>
  );
};
