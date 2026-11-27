import React, { useState } from 'react';
import { ArrowRight, Check } from 'lucide-react';
import { useRegion } from '../context/RegionContext';
import { COMPANY_WEBSITE, CONTACT_EMAIL } from '../data/content';
import { AppRoute } from '../utils/zenvoraLogic';
import { MadeInIndiaBadge, ZenvoraWordmark } from './ZenvoraLogo';

interface FooterProps {
  currentRoute: AppRoute;
  onNavigate: (route: AppRoute, hash?: string) => void;
}

export const Footer: React.FC<FooterProps> = ({ currentRoute, onNavigate }) => {
  const { content, region } = useRegion();
  const [email, setEmail] = useState('');
  const [subscribed, setSubscribed] = useState(false);

  const handleAnchor = (e: React.MouseEvent<HTMLAnchorElement>, href: string) => {
    e.preventDefault();
    if (currentRoute !== '/') {
      onNavigate('/', href);
      return;
    }
    document.querySelector(href)?.scrollIntoView({ behavior: 'smooth' });
  };

  const handleNewsletter = (e: React.FormEvent) => {
    e.preventDefault();
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) return;
    setSubscribed(true);
    setEmail('');
  };

  return (
    <footer className="border-t border-[#E6EEFF] bg-[#F3F7FF]/70 px-4 pb-10 pt-14 sm:px-6 lg:px-8">
      <div className="mx-auto max-w-[1160px]">
        <div className="grid grid-cols-1 gap-10 md:grid-cols-12">
          {/* Brand + Tagline */}
          <div className="md:col-span-4">
            <a
              href="#top"
              onClick={(e) => {
                e.preventDefault();
                onNavigate('/', '#top');
              }}
              aria-label="Zenvora Home"
              className="inline-flex"
            >
              <ZenvoraWordmark />
            </a>
            <p className="mt-3 max-w-xs text-sm leading-relaxed text-[#5B6784]">
              {content.brand.tagline}
            </p>
          </div>

          {/* Product Links */}
          <div className="md:col-span-2">
            <h3 className="text-xs font-extrabold uppercase tracking-wider text-[#0B1B3F]">
              Product
            </h3>
            <ul className="mt-4 space-y-2.5 text-sm text-[#5B6784]">
              {content.footer.columns.product.map((item) => (
                <li key={item.label}>
                  <a
                    href={item.href}
                    onClick={(e) => handleAnchor(e, item.href)}
                    className="transition-colors hover:text-[#2F6BFF]"
                  >
                    {item.label}
                  </a>
                </li>
              ))}
            </ul>
          </div>

          {/* Legal Pages */}
          <div className="md:col-span-2">
            <h3 className="text-xs font-extrabold uppercase tracking-wider text-[#0B1B3F]">
              Legal
            </h3>
            <ul className="mt-4 space-y-2.5 text-sm text-[#5B6784]">
              {content.footer.columns.legal.map((item) => (
                <li key={item.route}>
                  <a
                    href={item.route}
                    onClick={(e) => {
                      e.preventDefault();
                      onNavigate(item.route);
                    }}
                    className="transition-colors hover:text-[#2F6BFF]"
                  >
                    {item.label}
                  </a>
                </li>
              ))}
            </ul>
          </div>

          {/* Contact + Reference A Optional Newsletter Pill */}
          <div className="md:col-span-4">
            <h3 className="text-xs font-extrabold uppercase tracking-wider text-[#0B1B3F]">
              Contact &amp; Updates
            </h3>
            <ul className="mt-4 space-y-1.5 text-sm text-[#5B6784]">
              <li>
                <a
                  href={`mailto:${CONTACT_EMAIL}`}
                  className="font-mono text-xs text-[#2F6BFF] hover:underline"
                >
                  {CONTACT_EMAIL}
                </a>
              </li>
              <li>
                <a
                  href={COMPANY_WEBSITE}
                  target="_blank"
                  rel="noreferrer"
                  className="transition-colors hover:text-[#2F6BFF]"
                >
                  xpeartz.com
                </a>
              </li>
            </ul>

            {/* Optional Newsletter Pill Input (Reference A style) */}
            <form onSubmit={handleNewsletter} className="mt-5">
              <label htmlFor="footer-newsletter" className="block text-xs font-bold text-[#0B1B3F]">
                {content.footer.newsletterTitle}
              </label>
              {subscribed ? (
                <div className="mt-2 inline-flex items-center gap-1.5 rounded-full bg-[#DCFCE7] px-4 py-2 text-xs font-bold text-[#16A34A]">
                  <Check className="h-3.5 w-3.5" aria-hidden="true" />
                  <span>Saved locally for launch updates.</span>
                </div>
              ) : (
                <div className="mt-2 flex items-center rounded-full border border-[#DCE6FF] bg-white p-1 shadow-sm focus-within:border-[#2F6BFF]">
                  <input
                    id="footer-newsletter"
                    type="email"
                    required
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder={content.footer.newsletterPlaceholder}
                    className="min-w-0 flex-1 bg-transparent px-3.5 py-1.5 text-xs text-[#0B1B3F] placeholder:text-[#94A3B8] focus:outline-none"
                  />
                  <button
                    type="submit"
                    className="zenvora-btn-primary inline-flex min-h-[34px] items-center gap-1 px-4 py-1.5 text-xs font-bold whitespace-nowrap cursor-pointer"
                  >
                    <span>{content.footer.newsletterButton}</span>
                    <ArrowRight className="h-3 w-3" aria-hidden="true" />
                  </button>
                </div>
              )}
            </form>
          </div>
        </div>

        <div className="mt-10 flex flex-col items-center justify-between gap-3 border-t border-[#DCE6FF] pt-6 text-xs text-[#5B6784] sm:flex-row">
          <p>{content.brand.copyright}</p>
          {region === 'india' ? (
            <div className="inline-flex items-center gap-2 font-bold text-[#C2410C]">
              <MadeInIndiaBadge className="h-4 w-auto" alt="Made in India" />
              <span>Made in Bharat · 100% On-Device · Sovereign Privacy</span>
            </div>
          ) : (
            <p>Private by Design · 100% On-Device · GDPR Compliant</p>
          )}
        </div>
      </div>
    </footer>
  );
};
