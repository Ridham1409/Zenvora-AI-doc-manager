import React from 'react';
import { FileText, Lock } from 'lucide-react';
import { useRegion } from '../context/RegionContext';
import { MaskedTextReveal } from './ScrollMotion';
import {
  PlayStoreQrCode,
  Reveal,
  StoreBadgePair,
  ZenAiMark,
  ZenvoraWordmark,
} from './ZenvoraLogo';

interface CTABannerProps {
  onOpenPlayModal: () => void;
}

export const CTABanner: React.FC<CTABannerProps> = ({ onOpenPlayModal }) => {
  const { content, region } = useRegion();
  return (
    <section className="px-4 py-16 sm:px-6 lg:px-8 lg:py-24">
      <Reveal className="mx-auto max-w-[1160px]">
        <div className="zenvora-cta-banner relative overflow-visible rounded-[32px] px-6 py-12 text-white sm:rounded-[40px] sm:px-10 lg:px-14 lg:py-16">
          <div
            aria-hidden="true"
            className="pointer-events-none absolute inset-0 overflow-hidden rounded-[32px] sm:rounded-[40px]"
          >
            <div className="animate-cta-shine absolute inset-y-0 left-0 w-1/3 bg-gradient-to-r from-transparent via-white/15 to-transparent" />
            <div className="absolute -right-20 -top-20 h-72 w-72 rounded-full bg-white/15 blur-3xl" />
          </div>

          <div className="relative z-10 grid grid-cols-1 items-center gap-12 lg:grid-cols-12">
            <div className="lg:col-span-7">
              <MaskedTextReveal>
                <h2 className="text-[clamp(28px,4vw,46px)] font-extrabold leading-[1.08] tracking-[-0.03em] text-white">
                  {content.ctaBanner.heading}
                </h2>
              </MaskedTextReveal>
              <p className="mt-4 max-w-xl text-base leading-relaxed text-blue-100">
                {content.ctaBanner.subtext}
              </p>

              <div className="mt-8 flex flex-col items-start gap-5">
                <StoreBadgePair darkSurface onAppleClick={onOpenPlayModal} />

                {/* Real Scannable Play Store QR Code Card */}
                <button
                  type="button"
                  onClick={onOpenPlayModal}
                  className="inline-flex items-center gap-4 rounded-2xl border border-white/25 bg-white/10 p-3 text-left transition-all hover:bg-white/20 cursor-pointer"
                >
                  <div className="flex h-16 w-16 shrink-0 items-center justify-center rounded-xl bg-white p-1.5 shadow-sm">
                    <PlayStoreQrCode size={54} className="h-full w-full" />
                  </div>
                  <div>
                    <p className="text-xs font-extrabold text-white">
                      Scan QR to Install on Android
                    </p>
                    <p className="mt-0.5 font-mono text-[10.5px] text-blue-100">
                      play.google.com/store/apps/details?id=com.xpeartz.zenvora
                    </p>
                  </div>
                </button>
              </div>
            </div>

            <div className="relative flex justify-center lg:col-span-5">
              <div
                aria-hidden="true"
                className="animate-float-a zenvora-glass-card absolute -left-2 top-4 z-20 hidden items-center gap-2 px-3.5 py-2 text-xs font-bold text-[#0B1B3F] sm:flex lg:-left-8"
              >
                <Lock className="h-4 w-4 text-[#16A34A]" />
                <span>{region === 'india' ? '🇮🇳 Made in India · 30+ Tools' : '30+ PDF Tools'}</span>
              </div>

              <div
                aria-hidden="true"
                className="animate-float-b zenvora-glass-card absolute -right-2 bottom-6 z-20 hidden items-center gap-2 px-3.5 py-2 text-xs font-bold text-[#0B1B3F] sm:flex lg:-right-4"
              >
                <ZenAiMark className="h-4 w-4" />
                <span>Zen AI · On-Device</span>
              </div>

              <div className="relative z-10 w-[246px] rounded-[36px] border-[6px] border-[#0B1B3F] bg-[#F6F8FC] p-3 text-[#0B1B3F] shadow-[0_30px_65px_rgba(11,27,63,0.42)] lg:-my-24 lg:-rotate-6">
                <div className="flex items-center justify-between pb-2.5">
                  <ZenvoraWordmark compact />
                  <span className="rounded-full bg-[#DCFCE7] px-2 py-0.5 text-[9px] font-bold text-[#16A34A]">
                    Offline
                  </span>
                </div>

                <div className="rounded-2xl bg-gradient-to-br from-[#2D5FD8] to-[#4FC3F0] p-3 text-white">
                  <p className="text-[10px] font-semibold text-blue-100">Good afternoon</p>
                  <p className="mt-0.5 text-xs font-extrabold">Identity · Finance · Family</p>
                  <div className="mt-2 flex items-center gap-1.5 text-[10px] font-bold text-[#A7F3D0]">
                    <Lock className="h-3 w-3" aria-hidden="true" />
                    <span>6-Digit PIN &amp; Biometric Lock</span>
                  </div>
                </div>

                <div className="mt-2.5 space-y-1.5">
                  {[
                    { name: 'Dad_License.pdf', badge: 'Family' },
                    { name: 'Photo_48KB.jpg', badge: '48 KB' },
                    { name: '10th_Marksheet.pdf', badge: 'Education' },
                  ].map((item) => (
                    <div
                      key={item.name}
                      className="flex items-center justify-between rounded-xl border border-[#EEF3FF] bg-white px-2.5 py-2"
                    >
                      <span className="flex items-center gap-1.5 truncate text-[10px] font-bold">
                        <FileText className="h-3 w-3 shrink-0 text-[#2D5FD8]" aria-hidden="true" />
                        <span className="truncate">{item.name}</span>
                      </span>
                      <span className="shrink-0 text-[9px] font-bold text-[#2D5FD8]">
                        {item.badge}
                      </span>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          </div>
        </div>
      </Reveal>
    </section>
  );
};
