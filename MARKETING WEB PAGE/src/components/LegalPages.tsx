import React, { useState } from 'react';
import {
  AlertTriangle,
  ArrowLeft,
  CheckCircle2,
  ExternalLink,
  Mail,
  ShieldCheck,
  X,
} from 'lucide-react';
import { useRegion } from '../context/RegionContext';
import { CONTACT_EMAIL, PLAY_STORE_URL } from '../data/content';
import { AppRoute, validateDeleteAccountRequest } from '../utils/zenvoraLogic';
import {
  AppleStoreIcon,
  GooglePlayIcon,
  PlayStoreQrCode,
  ZenvoraLogoMark,
} from './ZenvoraLogo';

interface LegalPageProps {
  route: Exclude<AppRoute, '/'>;
  onNavigate: (route: AppRoute) => void;
}

export const LegalPageView: React.FC<LegalPageProps> = ({ route, onNavigate }) => {
  const { content } = useRegion();
  const [contact, setContact] = useState('');
  const [reason, setReason] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submittedHref, setSubmittedHref] = useState<string | null>(null);

  const handleDeleteSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const res = validateDeleteAccountRequest(contact, reason, CONTACT_EMAIL);
    if (!res.valid) {
      setError(res.error ?? 'Please check your input.');
      setSubmittedHref(null);
      return;
    }
    setError(null);
    setSubmittedHref(res.mailtoHref ?? `mailto:${CONTACT_EMAIL}`);
  };

  return (
    <main className="px-4 pb-20 pt-28 sm:px-6 lg:px-8 lg:pt-32">
      <div className="mx-auto max-w-[840px]">
        <button
          type="button"
          onClick={() => onNavigate('/')}
          className="inline-flex items-center gap-2 rounded-full border border-[#DCE6FF] bg-white px-4 py-2 text-xs font-bold text-[#0B1B3F] shadow-sm transition-colors hover:border-[#2F6BFF] hover:text-[#2F6BFF] cursor-pointer"
        >
          <ArrowLeft className="h-3.5 w-3.5" aria-hidden="true" />
          <span>Back to Zenvora Home</span>
        </button>

        {/* Legal placeholder review notice */}
        <div className="mt-6 flex items-start gap-3 rounded-2xl border border-amber-200 bg-amber-50/80 p-4 text-xs font-medium text-amber-900">
          <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-amber-600" aria-hidden="true" />
          <p>{content.legalPages.reviewBanner}</p>
        </div>

        <div className="zenvora-card mt-6 p-6 sm:p-10">
          {route === '/privacy-policy' && (
            <>
              <div className="flex items-center gap-2 text-xs font-bold text-[#2F6BFF]">
                <ShieldCheck className="h-4 w-4" aria-hidden="true" />
                <span>{content.legalPages.privacy.updated}</span>
              </div>
              <h1 className="mt-2 text-3xl font-extrabold tracking-[-0.03em] text-[#0B1B3F] sm:text-4xl">
                {content.legalPages.privacy.title}
              </h1>
              <div className="mt-8 space-y-6">
                {content.legalPages.privacy.sections.map((sec) => (
                  <section key={sec.heading}>
                    <h2 className="text-lg font-extrabold text-[#0B1B3F]">{sec.heading}</h2>
                    <p className="mt-2 text-sm leading-relaxed text-[#5B6784]">{sec.body}</p>
                  </section>
                ))}
              </div>
            </>
          )}

          {route === '/terms' && (
            <>
              <p className="text-xs font-bold text-[#2F6BFF]">
                {content.legalPages.terms.updated}
              </p>
              <h1 className="mt-2 text-3xl font-extrabold tracking-[-0.03em] text-[#0B1B3F] sm:text-4xl">
                {content.legalPages.terms.title}
              </h1>
              <div className="mt-8 space-y-6">
                {content.legalPages.terms.sections.map((sec) => (
                  <section key={sec.heading}>
                    <h2 className="text-lg font-extrabold text-[#0B1B3F]">{sec.heading}</h2>
                    <p className="mt-2 text-sm leading-relaxed text-[#5B6784]">{sec.body}</p>
                  </section>
                ))}
              </div>
            </>
          )}

          {route === '/delete-account' && (
            <>
              <p className="text-xs font-bold text-[#2F6BFF]">
                {content.legalPages.deleteAccount.updated}
              </p>
              <h1 className="mt-2 text-3xl font-extrabold tracking-[-0.03em] text-[#0B1B3F] sm:text-4xl">
                {content.legalPages.deleteAccount.title}
              </h1>
              <p className="mt-3 text-sm leading-relaxed text-[#5B6784]">
                {content.legalPages.deleteAccount.intro}
              </p>

              {submittedHref ? (
                <div
                  data-testid="delete-account-success"
                  className="mt-8 rounded-2xl border border-[#BBF7D0] bg-[#F0FDF9] p-6"
                >
                  <div className="flex items-center gap-2 text-base font-extrabold text-[#16A34A]">
                    <CheckCircle2 className="h-5 w-5" aria-hidden="true" />
                    <span>Deletion Request Ready</span>
                  </div>
                  <p className="mt-2 text-sm text-[#334155]">
                    Your request has been validated. Click below to send it directly via your email
                    app as a fallback, or contact Xpeartz at{' '}
                    <span className="font-mono font-semibold">{CONTACT_EMAIL}</span>.
                  </p>
                  <div className="mt-4 flex flex-wrap items-center gap-3">
                    <a
                      href={submittedHref}
                      className="zenvora-btn-primary inline-flex min-h-[44px] items-center gap-2 px-5 py-2.5 text-xs font-bold"
                    >
                      <Mail className="h-4 w-4" aria-hidden="true" />
                      <span>Send via Email App (mailto)</span>
                    </a>
                    <button
                      type="button"
                      onClick={() => {
                        setSubmittedHref(null);
                        setContact('');
                        setReason('');
                      }}
                      className="zenvora-btn-secondary inline-flex min-h-[44px] items-center px-5 py-2.5 text-xs font-bold cursor-pointer"
                    >
                      Submit Another Request
                    </button>
                  </div>
                </div>
              ) : (
                <form onSubmit={handleDeleteSubmit} noValidate className="mt-8 space-y-5">
                  <div>
                    <label
                      htmlFor="delete-contact-input"
                      className="block text-sm font-bold text-[#0B1B3F]"
                    >
                      Google Email or Mobile Number (OTP Login)
                    </label>
                    <input
                      id="delete-contact-input"
                      type="text"
                      value={contact}
                      onChange={(e) => setContact(e.target.value)}
                      placeholder="name@example.com or +91 9876543210"
                      className="mt-2 min-h-[46px] w-full rounded-2xl border border-[#DCE6FF] bg-[#F8FAFF] px-4 text-sm text-[#0B1B3F] placeholder:text-[#94A3B8] focus:border-[#2F6BFF] focus:bg-white focus:outline-none"
                    />
                  </div>

                  <div>
                    <label
                      htmlFor="delete-reason-input"
                      className="block text-sm font-bold text-[#0B1B3F]"
                    >
                      Reason / Request Details
                    </label>
                    <textarea
                      id="delete-reason-input"
                      rows={4}
                      value={reason}
                      onChange={(e) => setReason(e.target.value)}
                      placeholder="Please delete my Zenvora login account and associated records."
                      className="mt-2 w-full rounded-2xl border border-[#DCE6FF] bg-[#F8FAFF] p-4 text-sm text-[#0B1B3F] placeholder:text-[#94A3B8] focus:border-[#2F6BFF] focus:bg-white focus:outline-none"
                    />
                  </div>

                  {error && (
                    <div
                      role="alert"
                      className="rounded-2xl border border-[#FECACA] bg-[#FEF2F2] px-4 py-3 text-xs font-semibold text-[#DC2626]"
                    >
                      {error}
                    </div>
                  )}

                  <div className="flex flex-wrap items-center gap-3">
                    <button
                      type="submit"
                      className="zenvora-btn-primary inline-flex min-h-[48px] items-center gap-2 px-6 py-3 text-sm font-bold cursor-pointer"
                    >
                      <span>Submit Deletion Request</span>
                    </button>
                    <a
                      href={`mailto:${CONTACT_EMAIL}?subject=${encodeURIComponent('Zenvora Account Deletion Request')}`}
                      className="inline-flex items-center gap-1.5 text-xs font-semibold text-[#2F6BFF] hover:underline"
                    >
                      <Mail className="h-3.5 w-3.5" aria-hidden="true" />
                      <span>Or email {CONTACT_EMAIL} directly</span>
                    </a>
                  </div>
                </form>
              )}
            </>
          )}
        </div>
      </div>
    </main>
  );
};

interface PlayStoreModalProps {
  open: boolean;
  onClose: () => void;
}

export const PlayStoreModal: React.FC<PlayStoreModalProps> = ({ open, onClose }) => {
  React.useEffect(() => {
    if (!open) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [open, onClose]);

  if (!open) return null;

  const hasLivePlayUrl = !PLAY_STORE_URL.includes('{{');

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="play-modal-title"
      className="fixed inset-0 z-50 flex items-center justify-center bg-[#0B1B3F]/45 p-4 backdrop-blur-sm"
      onClick={onClose}
    >
      <div
        className="w-full max-w-md rounded-[32px] border border-[#DCE6FF] bg-white p-7 shadow-[0_32px_80px_rgba(11,27,63,0.28)]"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-start justify-between gap-4">
          <div className="flex items-center gap-3">
            <span className="flex h-11 w-11 items-center justify-center rounded-2xl bg-[#EEF4FF] p-2 shadow-xs">
              <ZenvoraLogoMark className="h-full w-full" />
            </span>
            <div>
              <h2 id="play-modal-title" className="text-lg font-extrabold text-[#0B1B3F]">
                Download Zenvora App
              </h2>
              <p className="text-xs text-[#5B6784]">Made in India by Xpeartz · 100% On-Device</p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close Google Play dialog"
            className="flex h-9 w-9 items-center justify-center rounded-full border border-[#DCE6FF] text-[#5B6784] hover:text-[#0B1B3F] cursor-pointer"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="mt-6 flex flex-col items-center rounded-2xl border border-[#E6EEFF] bg-[#F3F7FF] p-5 text-center">
          <div className="rounded-2xl bg-white p-2.5 shadow-sm">
            <PlayStoreQrCode size={140} className="h-32 w-32" />
          </div>
          <p className="mt-3 text-xs font-extrabold text-[#0B1B3F]">
            Scan with phone camera to open Google Play
          </p>
          <p className="mt-1 break-all font-mono text-[10.5px] text-[#5B6784]">{PLAY_STORE_URL}</p>
        </div>

        <div className="mt-5 flex flex-col gap-2.5">
          {hasLivePlayUrl ? (
            <a
              href={PLAY_STORE_URL}
              target="_blank"
              rel="noreferrer"
              className="inline-flex min-h-[48px] items-center justify-center gap-2.5 rounded-full bg-[#0B1B3F] px-6 py-3 text-sm font-bold text-white shadow-md transition-colors hover:bg-[#152957]"
            >
              <GooglePlayIcon className="h-4 w-4 shrink-0" />
              <span>Open Google Play Store</span>
              <ExternalLink className="h-4 w-4" aria-hidden="true" />
            </a>
          ) : (
            <button
              type="button"
              onClick={onClose}
              className="zenvora-btn-primary inline-flex min-h-[48px] items-center justify-center gap-2 px-6 py-3 text-sm font-bold cursor-pointer"
            >
              <span>Set PLAY_STORE_URL in content.ts</span>
            </button>
          )}

          {/* Apple App Store Status Card inside Modal */}
          <div className="flex items-center justify-between rounded-2xl border border-[#DCE6FF] bg-[#FAF8FF] px-4 py-2.5 text-xs">
            <span className="inline-flex items-center gap-2 font-bold text-[#0B1B3F]">
              <AppleStoreIcon className="h-4 w-4 text-[#0B1B3F]" />
              <span>Apple App Store (iOS)</span>
            </span>
            <span className="rounded-full bg-[#FEF3C7] px-2.5 py-0.5 text-[10px] font-extrabold text-[#92400E]">
              App is developing
            </span>
          </div>

          <p className="mt-1 text-center text-[11px] text-[#5B6784]">
            Free on Android · Zenvora Pro ₹99/month removes ads
          </p>
        </div>
      </div>
    </div>
  );
};
