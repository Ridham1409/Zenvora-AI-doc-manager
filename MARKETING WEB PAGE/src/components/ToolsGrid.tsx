import React, { useMemo, useRef, useState } from 'react';
import gsap from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';
import { useGSAP } from '@gsap/react';
import {
  ChevronDown,
  ChevronUp,
  Crop,
  FileImage,
  FilePenLine,
  FilePlus2,
  FileText,
  Image as ImageIcon,
  Layers,
  Lock,
  Minimize2,
  PenTool,
  RotateCw,
  ScanText,
  Scissors,
  Search,
  Sparkles,
  Stamp,
} from 'lucide-react';
import { useRegion } from '../context/RegionContext';
import { ToolItem } from '../data/content';
import { filterTools } from '../utils/zenvoraLogic';
import { MaskedTextReveal } from './ScrollMotion';
import { Reveal } from './ZenvoraLogo';

gsap.registerPlugin(ScrollTrigger, useGSAP);

const renderToolIcon = (key: ToolItem['iconKey']) => {
  const cls = 'h-5 w-5 transition-transform duration-300 group-hover:scale-110 group-hover:-rotate-3';
  switch (key) {
    case 'merge':
      return <Layers className={cls} aria-hidden="true" />;
    case 'split':
      return <Scissors className={cls} aria-hidden="true" />;
    case 'compress':
      return <Minimize2 className={cls} aria-hidden="true" />;
    case 'jpgToPdf':
      return <FileImage className={cls} aria-hidden="true" />;
    case 'pdfToJpg':
      return <ImageIcon className={cls} aria-hidden="true" />;
    case 'edit':
      return <FilePenLine className={cls} aria-hidden="true" />;
    case 'pages':
      return <FilePlus2 className={cls} aria-hidden="true" />;
    case 'photoResize':
      return <Crop className={cls} aria-hidden="true" />;
    case 'signResize':
      return <PenTool className={cls} aria-hidden="true" />;
    case 'imgCompress':
      return <Minimize2 className={cls} aria-hidden="true" />;
    case 'ocr':
      return <ScanText className={cls} aria-hidden="true" />;
    case 'rotate':
      return <RotateCw className={cls} aria-hidden="true" />;
    case 'lock':
      return <Lock className={cls} aria-hidden="true" />;
    case 'watermark':
      return <Stamp className={cls} aria-hidden="true" />;
    case 'reorder':
      return <FileText className={cls} aria-hidden="true" />;
    case 'crop':
      return <Crop className={cls} aria-hidden="true" />;
    default:
      return <Sparkles className={cls} aria-hidden="true" />;
  }
};

export const ToolsGrid: React.FC = () => {
  const { content } = useRegion();
  const sectionRef = useRef<HTMLElement>(null);
  const [showAll, setShowAll] = useState(false);
  const [query, setQuery] = useState('');
  const [category, setCategory] = useState<'All' | ToolItem['category']>('All');

  const visibleTools = useMemo(() => {
    if (!showAll) {
      return content.tools.filter((t) => t.featured).slice(0, 12);
    }
    return filterTools(content.tools, query, category);
  }, [showAll, query, category, content.tools]);

  useGSAP(
    () => {
      const root = sectionRef.current;
      if (!root) return;
      const cards = root.querySelectorAll<HTMLElement>('.tool-grid-card');
      if (!cards.length) return;

      gsap.fromTo(
        cards,
        { autoAlpha: 0, y: 24, scale: 0.96 },
        {
          autoAlpha: 1,
          y: 0,
          scale: 1,
          duration: 0.55,
          stagger: { amount: 0.45, from: 'start' },
          ease: 'power3.out',
          clearProps: 'transform,opacity,visibility',
          scrollTrigger: {
            trigger: root,
            start: 'top 80%',
            once: true,
          },
        }
      );
    },
    { scope: sectionRef, dependencies: [showAll, category, query] }
  );

  return (
    <section ref={sectionRef} id="tools" className="bg-[#F3F7FF] px-4 py-16 sm:px-6 lg:px-8 lg:py-24">
      <div className="mx-auto max-w-[1160px]">
        <div className="mx-auto max-w-2xl text-center">
          <MaskedTextReveal>
            <h2 className="text-[clamp(28px,4vw,44px)] font-extrabold leading-[1.1] tracking-[-0.03em] text-[#0B1B3F]">
              {content.toolsSection.headingLead}{' '}
              <span className="zenvora-gradient-text">
                {content.toolsSection.headingHighlight}
              </span>
            </h2>
          </MaskedTextReveal>
          <Reveal delay={0.08}>
            <p className="mt-4 text-base text-[#5B6784]">{content.toolsSection.subtext}</p>
          </Reveal>
        </div>

        {/* Search + Category filter when expanded to all 30+ tools */}
        {showAll && (
          <div className="mx-auto mt-8 flex max-w-2xl flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
            <div className="relative flex-1">
              <label htmlFor="tools-filter-input" className="sr-only">
                Filter all 30+ Zenvora tools
              </label>
              <Search
                className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-[#5B6784]"
                aria-hidden="true"
              />
              <input
                id="tools-filter-input"
                type="text"
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                placeholder="Search PDF, resize, OCR, watermark..."
                className="min-h-[44px] w-full rounded-full border border-[#DCE6FF] bg-white pl-10 pr-4 text-sm text-[#0B1B3F] placeholder:text-[#94A3B8] focus:border-[#2F6BFF] focus:outline-none"
              />
            </div>

            <div className="flex flex-wrap gap-1.5">
              {(['All', 'PDF', 'Image & Forms', 'Organise & OCR'] as const).map((cat) => (
                <button
                  key={cat}
                  type="button"
                  onClick={() => setCategory(cat)}
                  className={`rounded-full px-3.5 py-2 text-xs font-bold transition-colors cursor-pointer ${
                    category === cat
                      ? 'bg-[#2F6BFF] text-white'
                      : 'border border-[#DCE6FF] bg-white text-[#5B6784] hover:border-[#2F6BFF]'
                  }`}
                >
                  {cat}
                </button>
              ))}
            </div>
          </div>
        )}

        {/* 4×3 Grid (12 Flagship Tools) or Full 32-Tool Directory */}
        <div
          data-testid="tools-grid"
          className="mt-10 grid grid-cols-1 gap-4 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-4"
        >
          {visibleTools.map((tool) => (
            <div key={tool.id} className="tool-grid-card">
              <div className="group h-full rounded-[24px] border border-[#E6EEFF] bg-white p-5 shadow-[0_14px_36px_rgba(47,107,255,0.06)] transition-all duration-200 hover:-translate-y-1 hover:border-[#2F6BFF] hover:shadow-[0_22px_54px_rgba(47,107,255,0.16)]">
                <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-[#EEF4FF] text-[#2F6BFF] transition-colors group-hover:bg-[#2F6BFF] group-hover:text-white">
                  {renderToolIcon(tool.iconKey)}
                </div>
                <h3 className="mt-4 text-base font-bold text-[#0B1B3F]">{tool.name}</h3>
                <p className="mt-1.5 text-xs leading-relaxed text-[#5B6784]">{tool.description}</p>
              </div>
            </div>
          ))}
        </div>

        {/* Toggle Button: View all 30+ tools */}
        <div className="mt-10 flex justify-center">
          <button
            type="button"
            onClick={() => setShowAll((prev) => !prev)}
            aria-expanded={showAll}
            className="zenvora-btn-secondary inline-flex min-h-[48px] items-center gap-2 px-7 py-3 text-sm font-bold cursor-pointer"
          >
            <span>
              {showAll
                ? content.toolsSection.collapseLabel
                : `${content.toolsSection.viewAllLabel} (${content.tools.length})`}
            </span>
            {showAll ? (
              <ChevronUp className="h-4 w-4 text-[#2F6BFF]" aria-hidden="true" />
            ) : (
              <ChevronDown className="h-4 w-4 text-[#2F6BFF]" aria-hidden="true" />
            )}
          </button>
        </div>
      </div>
    </section>
  );
};
