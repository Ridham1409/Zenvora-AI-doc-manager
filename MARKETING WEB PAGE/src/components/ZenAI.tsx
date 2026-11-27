import React, { useEffect, useState } from 'react';
import { FileText, Globe2, Send, ShieldCheck, Trash2, X } from 'lucide-react';
import { useRegion } from '../context/RegionContext';
import { MaskedTextReveal } from './ScrollMotion';
import { Reveal, ZenAiMark } from './ZenvoraLogo';

export const ZenAI: React.FC = () => {
  const { content } = useRegion();
  const [activeIndex, setActiveIndex] = useState(0);
  const [autoCycle, setAutoCycle] = useState(true);

  useEffect(() => {
    if (!autoCycle) return;
    const id = window.setInterval(() => {
      setActiveIndex((prev) => (prev + 1) % content.zenAi.demos.length);
    }, 4500);
    return () => window.clearInterval(id);
  }, [autoCycle, content.zenAi.demos.length]);

  const currentDemo = content.zenAi.demos[activeIndex] || content.zenAi.demos[0];

  return (
    <section id="zen-ai" className="px-4 py-12 sm:px-6 lg:px-8 lg:py-20">
      <div className="relative mx-auto max-w-[1200px] overflow-hidden rounded-[36px] bg-[#0B1B3F] px-6 py-14 text-white shadow-[0_32px_80px_rgba(11,27,63,0.28)] sm:rounded-[40px] sm:px-10 lg:px-14 lg:py-20">
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -right-24 -top-24 h-80 w-80 rounded-full bg-[#2D5FD8]/30 blur-3xl"
        />
        <div
          aria-hidden="true"
          className="pointer-events-none absolute -bottom-24 -left-24 h-80 w-80 rounded-full bg-[#22C7A9]/20 blur-3xl"
        />

        <div className="relative z-10 grid grid-cols-1 items-center gap-12 lg:grid-cols-12">
          {/* Left Copy & Language Prompt Switcher */}
          <div className="lg:col-span-6">
            <Reveal>
              <div className="inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/10 px-4 py-1.5 text-xs font-bold text-[#7CE8D5]">
                <ZenAiMark className="h-4 w-4" />
                <span>{content.zenAi.badge}</span>
              </div>
            </Reveal>

            <MaskedTextReveal className="mt-5">
              <h2 className="text-[clamp(30px,4.2vw,48px)] font-extrabold leading-[1.08] tracking-[-0.03em] text-white">
                {content.zenAi.headingLead}{' '}
                <span className="bg-gradient-to-r from-[#5B9BFF] to-[#22C7A9] bg-clip-text text-transparent">
                  {content.zenAi.headingHighlight}
                </span>
              </h2>
            </MaskedTextReveal>

            <Reveal delay={0.08}>
              <p className="mt-4 max-w-lg text-base leading-relaxed text-[#B8C7E8]">
                {content.zenAi.description}
              </p>

              <div className="mt-6 flex flex-wrap items-center gap-2">
                <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-[#8CA3D1]">
                  <Globe2 className="h-3.5 w-3.5" aria-hidden="true" />
                  Try a prompt:
                </span>
                {content.zenAi.demos.map((demo, idx) => {
                  const selected = idx === activeIndex;
                  return (
                    <button
                      key={demo.id}
                      type="button"
                      onClick={() => {
                        setAutoCycle(false);
                        setActiveIndex(idx);
                      }}
                      aria-pressed={selected}
                      className={`rounded-full px-3.5 py-1.5 text-xs font-bold transition-all cursor-pointer ${
                        selected
                          ? 'bg-[#2D5FD8] text-white shadow-[0_8px_24px_rgba(45,95,216,0.45)]'
                          : 'border border-white/15 bg-white/5 text-[#CBD8F5] hover:bg-white/15'
                      }`}
                    >
                      {demo.languageNative}
                    </button>
                  );
                })}
              </div>
            </Reveal>
          </div>

          {/* Right Phone Showing REAL Material 3 Light ZenAiChatSheet.kt UI */}
          <Reveal delay={0.1} className="flex justify-center lg:col-span-6 lg:justify-end">
            <div
              data-testid="zen-ai-chat-phone"
              className="w-full max-w-[358px] rounded-[38px] border-[6px] border-white/15 bg-[#0E1424] p-2 shadow-[0_28px_70px_rgba(0,0,0,0.42)]"
            >
              {/* Crisp white Material 3 Sheet matching ZenAiChatSheet.kt */}
              <div className="overflow-hidden rounded-[30px] bg-white p-4 text-[#1B2540]">
                {/* Authentic Zen AI Header Row */}
                <div className="flex items-center justify-between border-b border-[#EEF3FF] pb-3">
                  <div className="flex items-center gap-2">
                    <ZenAiMark className="h-7 w-7" />
                    <div>
                      <div className="flex items-center gap-1.5">
                        <p className="font-[var(--font-display)] text-sm font-extrabold text-[#1B2540]">
                          Zen AI
                        </p>
                        <span className="inline-flex items-center gap-1 rounded-full bg-[#ECFDF5] px-2 py-0.5 text-[9.5px] font-bold text-[#059669]">
                          <ShieldCheck className="h-2.5 w-2.5" aria-hidden="true" />
                          On-Device
                        </span>
                      </div>
                      <p className="text-[10px] font-medium text-[#64708A]">
                        Scoping to local vault
                      </p>
                    </div>
                  </div>
                  <div className="flex items-center gap-1.5 text-[#64708A]">
                    <span className="rounded-full border border-[#DCE6FF] bg-[#F3F7FF] px-2.5 py-0.5 text-[10px] font-bold text-[#2D5FD8]">
                      27
                    </span>
                    <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
                    <X className="h-3.5 w-3.5" aria-hidden="true" />
                  </div>
                </div>

                {/* Chat Messages */}
                <div className="mt-4 min-h-[240px] space-y-3">
                  <div className="ml-auto max-w-[85%] rounded-2xl rounded-tr-sm bg-[#2D5FD8] px-3.5 py-2.5 text-xs font-semibold text-white shadow-xs">
                    “{currentDemo.prompt}”
                  </div>

                  <div className="space-y-2.5">
                    <div className="max-w-[92%] rounded-2xl rounded-tl-sm bg-[#F2F4FA] px-3.5 py-2.5 text-xs leading-relaxed text-[#1B2540]">
                      <div className="mb-1 flex items-center gap-1.5 text-[10px] font-extrabold text-[#2D5FD8]">
                        <ZenAiMark className="h-3.5 w-3.5" />
                        <span>Zen AI</span>
                      </div>
                      {currentDemo.reply}
                    </div>

                    <div className="rounded-2xl border border-[#DCE6FF] bg-[#FAF8FF] p-3.5 text-[#1B2540] shadow-xs">
                      <div className="flex items-start gap-2.5">
                        <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-[#EEF4FF] text-[#2D5FD8]">
                          <FileText className="h-4 w-4" aria-hidden="true" />
                        </span>
                        <div className="min-w-0 flex-1">
                          <p className="truncate text-xs font-extrabold text-[#1B2540]">
                            {currentDemo.fileName}
                          </p>
                          <p className="mt-0.5 text-[11px] font-semibold text-[#2D5FD8]">
                            {currentDemo.folder}
                          </p>
                          <p className="mt-1 text-[10px] text-[#64708A]">{currentDemo.fileMeta}</p>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>

                {/* Quick Chips + Rounded Input matching ZenAiChatSheet.kt */}
                <div className="mt-3 flex gap-1.5 overflow-hidden text-[10px] font-semibold text-[#1B2540]">
                  <span className="truncate rounded-full border border-[#E2E8F0] bg-[#F8FAFF] px-2.5 py-1">
                    When does my driving licence expire?
                  </span>
                </div>

                <div className="mt-2.5 flex items-center justify-between rounded-full border border-[#DCE6FF] bg-[#F8FAFF] px-3.5 py-2 text-[11px] text-[#64708A]">
                  <span>Ask Zen AI…</span>
                  <span className="flex h-6 w-6 items-center justify-center rounded-full bg-[#2D5FD8] text-white">
                    <Send className="h-3 w-3" aria-hidden="true" />
                  </span>
                </div>
              </div>
            </div>
          </Reveal>
        </div>
      </div>
    </section>
  );
};
