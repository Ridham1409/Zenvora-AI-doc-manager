import React, { useState } from 'react';
import { ChevronDown } from 'lucide-react';
import { useRegion } from '../context/RegionContext';
import { MaskedTextReveal } from './ScrollMotion';
import { Reveal } from './ZenvoraLogo';

export const FAQ: React.FC = () => {
  const { content } = useRegion();
  const [openIdx, setOpenIdx] = useState<number | null>(0);

  return (
    <section id="faq" className="px-4 py-16 sm:px-6 lg:px-8 lg:py-24">
      <div className="mx-auto max-w-[820px]">
        <div className="text-center">
          <MaskedTextReveal>
            <h2 className="text-[clamp(28px,4vw,42px)] font-extrabold leading-[1.1] tracking-[-0.03em] text-[#0B1B3F]">
              {content.faq.headingLead}{' '}
              <span className="zenvora-gradient-text">{content.faq.headingHighlight}</span>
            </h2>
          </MaskedTextReveal>
        </div>

        <div className="mt-10 space-y-3">
          {content.faq.items.map((item, idx) => {
            const isOpen = openIdx === idx;
            const panelId = `faq-panel-${idx}`;
            return (
              <div
                key={item.question}
                className={`rounded-[22px] border transition-colors ${
                  isOpen
                    ? 'border-[#2F6BFF]/40 bg-[#F3F7FF]/70 shadow-[0_14px_34px_rgba(47,107,255,0.08)]'
                    : 'border-[#E6EEFF] bg-white hover:border-[#CFE0FF]'
                }`}
              >
                <h3>
                  <button
                    type="button"
                    aria-expanded={isOpen}
                    aria-controls={panelId}
                    onClick={() => setOpenIdx(isOpen ? null : idx)}
                    className="flex min-h-[56px] w-full items-center justify-between gap-4 px-6 py-4 text-left text-base font-bold text-[#0B1B3F] cursor-pointer"
                  >
                    <span>{item.question}</span>
                    <ChevronDown
                      className={`h-5 w-5 shrink-0 text-[#2F6BFF] transition-transform duration-200 ${
                        isOpen ? 'rotate-180' : ''
                      }`}
                      aria-hidden="true"
                    />
                  </button>
                </h3>
                {isOpen && (
                  <div
                    id={panelId}
                    className="px-6 pb-5 text-sm leading-relaxed text-[#5B6784]"
                  >
                    {item.answer}
                  </div>
                )}
              </div>
            );
          })}
        </div>
      </div>
    </section>
  );
};
