'use client';

import { useEffect, useMemo, useRef, useState } from 'react';
import gsap from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';
import {
  ArrowDown,
  ArrowRight,
  ArrowUpRight,
  Check,
  Mic,
} from 'lucide-react';
import { ASSETS, HINGLISH_VOICE_PROMPTS } from '../data/fixtures';
import { formatInr, parseHinglishVoiceInput } from '../lib/vyaparLogic';
import type { CatalogProduct, ProductCategory } from '../types/vyapar';
import { OptimizedImage } from './OptimizedImage';
import { TopBar } from './TopBar';

gsap.registerPlugin(ScrollTrigger);

interface LandingViewProps {
  onOpenSampleWorkspace: () => void;
  onOpenAuthModal: () => void;
  onCommitLandingDraftToSample: (product: CatalogProduct) => void;
}

interface WorkflowChapter {
  id: 'voice' | 'sync' | 'lowstock' | 'share';
  index: string;
  title: string;
  summary: string;
  image: string;
  imageAlt: string;
  meta: string;
}

const WORKFLOW_CHAPTERS: WorkflowChapter[] = [
  {
    id: 'voice',
    index: '01',
    title: 'Hinglish Voice Capture',
    summary:
      'Speak naturally at the loom or shop counter. VyaparFlow extracts item names, regional terms, INR pricing, and unit stock into an editable draft.',
    image: ASSETS.workflowVoice,
    imageAlt: 'Artisan holding a smartphone over stacked handloom cotton and silk textiles',
    meta: 'Android Counter Input · hi-IN / en-IN',
  },
  {
    id: 'sync',
    index: '02',
    title: 'Live Laptop Workspace',
    summary:
      'Keep your laptop catalog open. Every confirmed Android capture streams in under the same merchant UID with its document ID and tabular INR price.',
    image: ASSETS.banarasiSaree,
    imageAlt: 'Folded handwoven Banarasi silk saree with intricate zari border',
    meta: 'Shared UID Sync · Zero Duplicate SKUs',
  },
  {
    id: 'lowstock',
    index: '03',
    title: 'Spoken Low-Stock Query',
    summary:
      'Ask "Kaunsa maal kam hai?" from your desk to surface items at or below your threshold with a clear count before suppliers arrive.',
    image: ASSETS.chanderiDupatta,
    imageAlt: 'Handloom Chanderi cotton-silk dupatta draped on limestone plinth',
    meta: 'Instant Inventory Filter · <= 5 Units',
  },
  {
    id: 'share',
    index: '04',
    title: 'Bilingual Buyer Card',
    summary:
      'Generate a crisp English and regional listing card with verified availability and rupee pricing ready for WhatsApp or PNG export.',
    image: ASSETS.ikatYardage,
    imageAlt: 'Stacked hand-dyed Pochampally ikat cotton fabric bolts',
    meta: 'WhatsApp Text & PNG Export',
  },
];

export function LandingView({
  onOpenSampleWorkspace,
  onOpenAuthModal,
  onCommitLandingDraftToSample,
}: LandingViewProps) {
  const containerRef = useRef<HTMLDivElement>(null);
  const [activeChapterId, setActiveChapterId] = useState<WorkflowChapter['id']>('voice');

  const [transcript, setTranscript] = useState(HINGLISH_VOICE_PROMPTS[0].transcript);
  const parsed = useMemo(() => parseHinglishVoiceInput(transcript), [transcript]);

  const [editedName, setEditedName] = useState(parsed.nameEnglish);
  const [editedPrice, setEditedPrice] = useState(String(parsed.priceInr));
  const [editedStock, setEditedStock] = useState(String(parsed.stockQty));
  const [editedCategory, setEditedCategory] = useState<ProductCategory>(parsed.category);

  useEffect(() => {
    setEditedName(parsed.nameEnglish);
    setEditedPrice(String(parsed.priceInr));
    setEditedStock(String(parsed.stockQty));
    setEditedCategory(parsed.category);
  }, [parsed]);

  const activeChapter =
    WORKFLOW_CHAPTERS.find((c) => c.id === activeChapterId) ?? WORKFLOW_CHAPTERS[0];

  useEffect(() => {
    const prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
    if (prefersReducedMotion || !containerRef.current) return;

    const ctx = gsap.context(() => {
      // Apple-style multi-speed Hero parallax
      gsap.fromTo(
        '.hero-copy-parallax',
        { y: 0 },
        {
          y: -36,
          ease: 'none',
          scrollTrigger: {
            trigger: '.hero-parallax-trigger',
            start: 'top top',
            end: 'bottom top',
            scrub: true,
          },
        }
      );

      gsap.fromTo(
        '.hero-parallax-media',
        { yPercent: -3, scale: 1.04 },
        {
          yPercent: 7,
          scale: 1.12,
          ease: 'none',
          scrollTrigger: {
            trigger: '.hero-parallax-trigger',
            start: 'top top',
            end: 'bottom top',
            scrub: true,
          },
        }
      );

      // Workflow stage layered parallax (photo vs foreground UI sheet)
      gsap.fromTo(
        '.stage-photo-parallax',
        { yPercent: -6, scale: 1.14 },
        {
          yPercent: 6,
          scale: 1.18,
          ease: 'none',
          scrollTrigger: {
            trigger: '.workflow-parallax-trigger',
            start: 'top bottom',
            end: 'bottom top',
            scrub: true,
          },
        }
      );

      gsap.fromTo(
        '.stage-sheet-parallax',
        { y: 28 },
        {
          y: -20,
          ease: 'none',
          scrollTrigger: {
            trigger: '.workflow-parallax-trigger',
            start: 'top bottom',
            end: 'bottom top',
            scrub: true,
          },
        }
      );

      // Obsidian benchmark chapter 3-layer Apple parallax
      gsap.fromTo(
        '.obsidian-copy-parallax',
        { y: 24 },
        {
          y: -18,
          ease: 'none',
          scrollTrigger: {
            trigger: '.obsidian-band-trigger',
            start: 'top bottom',
            end: 'bottom top',
            scrub: true,
          },
        }
      );

      gsap.fromTo(
        '.obsidian-phone-parallax',
        { y: 40 },
        {
          y: -18,
          ease: 'none',
          scrollTrigger: {
            trigger: '.obsidian-band-trigger',
            start: 'top bottom',
            end: 'bottom top',
            scrub: true,
          },
        }
      );

      gsap.utils.toArray<HTMLElement>('.obsidian-gallery-parallax').forEach((card, idx) => {
        gsap.fromTo(
          card,
          { y: 24 + idx * 14 },
          {
            y: -12 - idx * 6,
            ease: 'none',
            scrollTrigger: {
              trigger: '.obsidian-gallery-trigger',
              start: 'top bottom',
              end: 'bottom top',
              scrub: true,
            },
          }
        );
      });

      // Interactive Rehearsal differential column parallax
      gsap.fromTo(
        '.rehearsal-left-parallax',
        { y: 24 },
        {
          y: -10,
          ease: 'none',
          scrollTrigger: {
            trigger: '.rehearsal-parallax-trigger',
            start: 'top bottom',
            end: 'bottom top',
            scrub: true,
          },
        }
      );

      gsap.fromTo(
        '.rehearsal-right-parallax',
        { y: 40 },
        {
          y: -18,
          ease: 'none',
          scrollTrigger: {
            trigger: '.rehearsal-parallax-trigger',
            start: 'top bottom',
            end: 'bottom top',
            scrub: true,
          },
        }
      );

      // Expansion 3-column staggered parallax
      gsap.utils.toArray<HTMLElement>('.pillar-parallax-item').forEach((col, idx) => {
        gsap.fromTo(
          col,
          { y: 18 + idx * 14 },
          {
            y: -6,
            ease: 'none',
            scrollTrigger: {
              trigger: '.expansion-parallax-trigger',
              start: 'top bottom',
              end: 'bottom top',
              scrub: true,
            },
          }
        );
      });
    }, containerRef);

    return () => ctx.revert();
  }, []);

  const handleSaveDraftToSample = (e: React.FormEvent) => {
    e.preventDefault();
    const numericPrice = Math.max(1, Number.parseInt(editedPrice, 10) || parsed.priceInr);
    const numericStock = Math.max(0, Number.parseInt(editedStock, 10) || 0);
    const newItem: CatalogProduct = {
      id: `sku_voice_${Date.now().toString(36)}`,
      nameEnglish: editedName.trim() || parsed.nameEnglish,
      nameRegional: parsed.nameRegional,
      priceInr: numericPrice,
      stockQty: numericStock,
      category: editedCategory,
      unit: parsed.unit,
      source: 'Android Voice',
      draftTranscript: transcript,
      updatedAt: new Date().toISOString(),
    };
    onCommitLandingDraftToSample(newItem);
  };

  return (
    <div id="top" ref={containerRef} className="min-h-screen bg-white text-neutral-950">
      <TopBar
        onOpenSampleWorkspace={onOpenSampleWorkspace}
        onOpenAuthModal={onOpenAuthModal}
      />

      <main>
        {/* Section 1: Centered Editorial Hero with Multi-Speed Apple Parallax */}
        <section className="hero-parallax-trigger border-b border-neutral-200 bg-white">
          <div className="hero-copy-parallax mx-auto max-w-5xl px-6 pb-14 pt-16 text-center will-change-transform md:pb-20 md:pt-24">
            <p className="text-xs font-medium tracking-wide text-neutral-500">
              VyaparFlow · Android Voice to Live Web Catalog
            </p>
            <h1
              className="mx-auto mt-5 max-w-3xl font-semibold tracking-tight text-neutral-950"
              style={{
                fontSize: 'clamp(2.5rem, 5vw, 4.25rem)',
                lineHeight: 1.05,
                textWrap: 'balance',
              }}
            >
              Speak your inventory. Command your catalog.
            </h1>
            <p className="mx-auto mt-6 max-w-xl text-base leading-relaxed text-neutral-600">
              Speak a Hinglish product description at the shop counter while serving customers. Review
              and refine the live listing on your laptop before sharing with buyers.
            </p>

            <div className="mt-8 flex flex-wrap items-center justify-center gap-3">
              <button
                type="button"
                onClick={onOpenSampleWorkspace}
                className="inline-flex items-center gap-2 whitespace-nowrap bg-neutral-950 px-6 py-3 text-sm font-medium text-white transition-colors duration-150 hover:bg-neutral-800 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-neutral-950 cursor-pointer"
              >
                Explore Sample Handloom Shop
                <ArrowRight className="h-4 w-4" aria-hidden="true" />
              </button>
              <button
                type="button"
                onClick={onOpenAuthModal}
                className="inline-flex items-center gap-2 whitespace-nowrap border border-neutral-300 bg-white px-6 py-3 text-sm font-medium text-neutral-950 transition-colors duration-150 hover:border-neutral-950 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-neutral-950 cursor-pointer"
              >
                Sign in with Google
              </button>
            </div>

            <a
              href="#workflow"
              className="mt-10 inline-flex items-center gap-2 text-xs font-medium tracking-widest text-neutral-400 uppercase hover:text-neutral-950 transition-colors"
            >
              Scroll Down
              <ArrowDown className="h-3.5 w-3.5" aria-hidden="true" />
            </a>
          </div>

          <div className="mx-auto max-w-6xl px-6 pb-16">
            <div className="overflow-hidden rounded-2xl border border-neutral-200 bg-neutral-100">
              <div className="hero-parallax-media will-change-transform">
                <OptimizedImage
                  src={ASSETS.heroAtelier}
                  alt="Master handloom weaver inspecting finely woven silk fabric on a wooden pit loom"
                  aspectClass="aspect-[16/9]"
                  priority
                />
              </div>
            </div>
          </div>
        </section>

        {/* Section 2: Grounded Interactive Architectural Showcase with Layered Parallax */}
        <section id="workflow" className="workflow-parallax-trigger bg-white py-24 md:py-32">
          <div className="mx-auto max-w-6xl px-6">
            <div className="grid grid-cols-1 gap-12 lg:grid-cols-12 lg:items-start">
              {/* Left Sticky Chapter Selector */}
              <div className="lg:col-span-5 lg:sticky lg:top-24">
                <p className="text-xs font-medium text-neutral-500">
                  Unified Phone &amp; Web Workflow
                </p>
                <h2
                  className="mt-4 text-3xl font-semibold tracking-tight text-neutral-950 sm:text-4xl"
                  style={{ textWrap: 'balance' }}
                >
                  Find clarity in every shelf and SKU.
                </h2>
                <p className="mt-4 text-sm leading-relaxed text-neutral-600">
                  Select any stage of the merchant loop below to inspect how spoken entries flow
                  from Android into your web workspace.
                </p>

                <div
                  role="tablist"
                  aria-label="VyaparFlow workflow chapters"
                  className="mt-8 border-t border-neutral-200"
                >
                  {WORKFLOW_CHAPTERS.map((chapter) => {
                    const isActive = chapter.id === activeChapterId;
                    return (
                      <button
                        key={chapter.id}
                        type="button"
                        role="tab"
                        aria-selected={isActive}
                        onClick={() => setActiveChapterId(chapter.id)}
                        className={`w-full border-b border-neutral-200 py-4 text-left transition-colors cursor-pointer ${
                          isActive ? 'text-neutral-950' : 'text-neutral-400 hover:text-neutral-700'
                        }`}
                      >
                        <div className="flex items-baseline justify-between gap-4">
                          <span className="text-base font-semibold">
                            {chapter.index}. {chapter.title}
                          </span>
                          <span className="text-xs tabular-nums">
                            {isActive ? 'Active' : 'Inspect'}
                          </span>
                        </div>
                        {isActive && (
                          <p className="mt-2 text-sm leading-relaxed text-neutral-600">
                            {chapter.summary}
                          </p>
                        )}
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Right Grounded Dual-Layer Parallax Product Stage */}
              <div className="lg:col-span-7">
                <div className="overflow-hidden rounded-2xl border border-neutral-200 bg-neutral-100">
                  <div className="stage-photo-parallax will-change-transform">
                    <OptimizedImage
                      src={activeChapter.image}
                      alt={activeChapter.imageAlt}
                      aspectClass="aspect-[4/3]"
                    />
                  </div>
                </div>

                {/* Foreground Product Inspection Sheet gliding at differential parallax speed */}
                <div className="stage-sheet-parallax relative mx-3 -mt-10 rounded-xl border border-neutral-200 bg-white p-6 shadow-sm will-change-transform sm:mx-6 sm:p-8">
                  <div className="flex flex-wrap items-center justify-between gap-2 border-b border-neutral-200 pb-4">
                    <span className="text-xs font-medium text-neutral-500">
                      {activeChapter.index} · {activeChapter.title}
                    </span>
                    <span className="text-xs text-neutral-500">{activeChapter.meta}</span>
                  </div>

                  {activeChapter.id === 'voice' && (
                    <div className="mt-5 space-y-4">
                      <div className="border border-neutral-200 bg-neutral-50 p-4">
                        <div className="text-xs text-neutral-500">Spoken Hinglish Description</div>
                        <p className="mt-1 text-sm font-medium text-neutral-950">
                          &ldquo;Banarasi katan silk saree laal zari, chaar hazaar aath sau pachaas
                          rupaye, chaudah piece.&rdquo;
                        </p>
                      </div>
                      <div className="grid grid-cols-3 gap-4 pt-1 text-xs">
                        <div>
                          <div className="text-neutral-500">Extracted Title</div>
                          <div className="mt-1 font-semibold text-neutral-950">
                            Banarasi Katan Silk Saree
                          </div>
                        </div>
                        <div>
                          <div className="text-neutral-500">Price (INR)</div>
                          <div className="mt-1 font-semibold tabular-nums text-neutral-950">
                            ₹4,850
                          </div>
                        </div>
                        <div>
                          <div className="text-neutral-500">Stock Count</div>
                          <div className="mt-1 font-semibold tabular-nums text-neutral-950">
                            14 pcs
                          </div>
                        </div>
                      </div>
                    </div>
                  )}

                  {activeChapter.id === 'sync' && (
                    <div className="mt-5 divide-y divide-neutral-200 text-xs">
                      <div className="flex items-center justify-between py-2.5">
                        <div>
                          <div className="font-semibold text-neutral-950">
                            Banarasi Katan Silk Saree
                          </div>
                          <div className="text-neutral-500">sku_banarasi_katan_01 · Android Voice</div>
                        </div>
                        <div className="text-right font-semibold tabular-nums text-neutral-950">
                          ₹4,850 · 14 pcs
                        </div>
                      </div>
                      <div className="flex items-center justify-between py-2.5">
                        <div>
                          <div className="font-semibold text-neutral-950">
                            Chanderi Cotton-Silk Dupatta
                          </div>
                          <div className="text-neutral-500">sku_chanderi_dupatta_02 · Android Voice</div>
                        </div>
                        <div className="text-right font-semibold tabular-nums text-neutral-950">
                          ₹1,650 · 3 pcs
                        </div>
                      </div>
                      <div className="flex items-center justify-between py-2.5">
                        <div>
                          <div className="font-semibold text-neutral-950">
                            Pochampally Ikat Cotton Yardage
                          </div>
                          <div className="text-neutral-500">sku_pochampally_ikat_03 · Web Edit</div>
                        </div>
                        <div className="text-right font-semibold tabular-nums text-neutral-950">
                          ₹680 · 26 m
                        </div>
                      </div>
                    </div>
                  )}

                  {activeChapter.id === 'lowstock' && (
                    <div className="mt-5 space-y-4">
                      <div className="border border-neutral-950 bg-neutral-950 p-4 text-white">
                        <div className="text-xs text-neutral-400">Spoken Query Readback</div>
                        <p className="mt-1 text-sm font-medium">
                          3 items at or below 5 units: Maheshwari Handloom Saree (2 pcs), Chanderi
                          Dupatta (3 pcs), Tussar Silk Stole (4 pcs).
                        </p>
                      </div>
                      <div className="flex items-center justify-between text-xs text-neutral-600">
                        <span>Threshold: 5 units or fewer</span>
                        <button
                          type="button"
                          onClick={onOpenSampleWorkspace}
                          className="font-medium text-neutral-950 underline underline-offset-4 cursor-pointer"
                        >
                          Try query in workspace
                        </button>
                      </div>
                    </div>
                  )}

                  {activeChapter.id === 'share' && (
                    <div className="mt-5 flex flex-col justify-between gap-4 border border-neutral-950 bg-neutral-950 p-5 text-white sm:flex-row sm:items-end">
                      <div>
                        <div className="text-xs text-neutral-400">
                          Kaveri Handloom House · Varanasi
                        </div>
                        <div className="mt-1.5 text-lg font-semibold">
                          Banarasi Katan Silk Saree
                        </div>
                        <div className="text-xs text-neutral-300">बनारसी कतान सिल्क साड़ी</div>
                      </div>
                      <div className="text-left sm:text-right">
                        <div className="text-xl font-semibold tabular-nums">₹4,850</div>
                        <div className="text-xs text-neutral-400 tabular-nums">
                          14 pcs available
                        </div>
                      </div>
                    </div>
                  )}
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* Section 3: Rounded-Top Obsidian Chapter with 3-Layer Apple Scroll Parallax */}
        <section
          id="benchmark"
          className="obsidian-band-trigger rounded-t-[32px] md:rounded-t-[48px] bg-neutral-950 pt-20 text-white md:pt-28"
        >
          <div className="mx-auto max-w-6xl px-6">
            <div className="grid grid-cols-1 gap-12 lg:grid-cols-12 lg:items-center">
              <div className="obsidian-copy-parallax pb-12 will-change-transform lg:col-span-5 lg:pb-24">
                <p className="text-xs font-medium tracking-wide text-neutral-400">
                  Counter Speed Benchmark
                </p>
                <h2
                  className="mt-4 text-3xl font-semibold tracking-tight text-white sm:text-4xl"
                  style={{ lineHeight: 1.12, textWrap: 'balance' }}
                >
                  For inventory that moves faster than typing
                </h2>
                <p className="mt-5 text-sm leading-relaxed text-neutral-300">
                  Speak one Hinglish description and correct a single field instead of tapping
                  through five separate mobile inputs while a customer waits at the counter.
                </p>

                <div className="mt-10 grid grid-cols-3 border-y border-neutral-800 py-5">
                  <div>
                    <div className="text-xs text-neutral-400">Voice Draft</div>
                    <div className="mt-1.5 text-2xl font-semibold tabular-nums text-white">
                      8.4s
                    </div>
                  </div>
                  <div className="border-x border-neutral-800 px-4">
                    <div className="text-xs text-neutral-400">Manual Form</div>
                    <div className="mt-1.5 text-2xl font-semibold tabular-nums text-neutral-400">
                      34.2s
                    </div>
                  </div>
                  <div className="pl-4">
                    <div className="text-xs text-neutral-400">Gain</div>
                    <div className="mt-1.5 text-2xl font-semibold tabular-nums text-white">
                      4.1x
                    </div>
                  </div>
                </div>
              </div>

              {/* Dashed Vertical Guide Frame + Phone Hardware Showcase */}
              <div className="relative flex justify-center border-x border-dashed border-neutral-800 px-4 pt-4 pb-10 lg:col-span-7">
                <div className="obsidian-phone-parallax w-full max-w-sm rounded-[36px] border-[6px] border-neutral-700 bg-white p-6 text-neutral-950 will-change-transform">
                  <div className="mx-auto mb-5 h-1.5 w-14 rounded-full bg-neutral-200" />
                  <div className="flex items-center justify-between text-xs text-neutral-500">
                    <span>Kaveri Handloom House</span>
                    <span>Android Sync</span>
                  </div>

                  <div className="mt-6 border border-neutral-200 bg-neutral-50 p-4 text-center">
                    <div className="text-xs text-neutral-500">Catalog Entry Ready</div>
                    <div className="mt-2 text-3xl font-semibold tabular-nums text-neutral-950">
                      ₹4,850
                    </div>
                    <div className="mt-1 text-xs font-medium text-neutral-700">
                      Banarasi Katan Silk Saree · 14 pcs
                    </div>
                  </div>

                  <div className="mt-5 grid grid-cols-2 gap-2.5">
                    <button
                      type="button"
                      onClick={onOpenSampleWorkspace}
                      className="bg-neutral-950 py-2.5 text-xs font-medium text-white hover:bg-neutral-800 cursor-pointer"
                    >
                      Open Dashboard
                    </button>
                    <button
                      type="button"
                      onClick={onOpenAuthModal}
                      className="border border-neutral-300 bg-white py-2.5 text-xs font-medium text-neutral-950 hover:border-neutral-950 cursor-pointer"
                    >
                      Link Account
                    </button>
                  </div>

                  <div className="mt-6 border-t border-neutral-200 pt-4 text-left">
                    <div className="text-[11px] font-medium text-neutral-500">
                      Recent Spoken Syncs
                    </div>
                    <div className="mt-2.5 space-y-2 text-xs">
                      <div className="flex justify-between">
                        <span className="text-neutral-800">Chanderi Silk Dupatta</span>
                        <span className="tabular-nums text-neutral-500">3 pcs</span>
                      </div>
                      <div className="flex justify-between">
                        <span className="text-neutral-800">Pochampally Ikat Yardage</span>
                        <span className="tabular-nums text-neutral-500">26 m</span>
                      </div>
                    </div>
                  </div>
                  <div className="mx-auto mt-6 h-1 w-24 rounded-full bg-neutral-200" />
                </div>
              </div>
            </div>
          </div>

          {/* Handloom Proof Trio Inside Obsidian Band with Staggered Parallax */}
          <div className="obsidian-gallery-trigger border-t border-neutral-800 py-16">
            <div className="mx-auto grid max-w-6xl grid-cols-1 gap-6 px-6 md:grid-cols-3">
              <div className="obsidian-gallery-parallax overflow-hidden rounded-2xl border border-neutral-800 bg-neutral-900/50 will-change-transform">
                <OptimizedImage
                  src={ASSETS.banarasiSaree}
                  alt="Banarasi Katan Silk Saree studio shot"
                  aspectClass="aspect-[4/3]"
                />
                <div className="p-5">
                  <div className="text-xs text-neutral-400">Sarees · Varanasi Loom</div>
                  <div className="mt-1 text-base font-medium text-white">
                    Banarasi Katan Silk Saree
                  </div>
                  <div className="mt-2 flex items-center justify-between text-xs text-neutral-300 tabular-nums">
                    <span>₹4,850</span>
                    <span>14 pcs in stock</span>
                  </div>
                </div>
              </div>

              <div className="obsidian-gallery-parallax overflow-hidden rounded-2xl border border-neutral-800 bg-neutral-900/50 will-change-transform">
                <OptimizedImage
                  src={ASSETS.chanderiDupatta}
                  alt="Chanderi Cotton-Silk Dupatta studio shot"
                  aspectClass="aspect-[4/3]"
                />
                <div className="p-5">
                  <div className="text-xs text-neutral-400">Dupattas · Low Stock Alert</div>
                  <div className="mt-1 text-base font-medium text-white">
                    Chanderi Cotton-Silk Dupatta
                  </div>
                  <div className="mt-2 flex items-center justify-between text-xs text-neutral-300 tabular-nums">
                    <span>₹1,650</span>
                    <span>3 pcs · Low stock</span>
                  </div>
                </div>
              </div>

              <div className="obsidian-gallery-parallax overflow-hidden rounded-2xl border border-neutral-800 bg-neutral-900/50 will-change-transform">
                <OptimizedImage
                  src={ASSETS.ikatYardage}
                  alt="Pochampally Ikat Cotton Yardage studio shot"
                  aspectClass="aspect-[4/3]"
                />
                <div className="p-5">
                  <div className="text-xs text-neutral-400">Yardage · Meter Count</div>
                  <div className="mt-1 text-base font-medium text-white">
                    Pochampally Ikat Yardage
                  </div>
                  <div className="mt-2 flex items-center justify-between text-xs text-neutral-300 tabular-nums">
                    <span>₹680 / m</span>
                    <span>26 meters in stock</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* Section 4: Interactive Hinglish Draft Rehearsal with Differential Column Parallax */}
        <section
          id="rehearsal"
          className="rehearsal-parallax-trigger border-b border-neutral-200 bg-neutral-50 py-20 md:py-28"
        >
          <div className="mx-auto max-w-6xl px-6">
            <div className="max-w-2xl">
              <p className="text-xs font-medium text-neutral-500">Interactive Catalog Parser</p>
              <h2
                className="mt-3 text-3xl font-semibold tracking-tight text-neutral-950"
                style={{ textWrap: 'balance' }}
              >
                Test a spoken Hinglish catalog entry before signing in.
              </h2>
              <p className="mt-3 text-sm leading-relaxed text-neutral-600">
                Choose a sample Hinglish phrase or edit the transcript below. Correct any parsed
                field, then push it directly into the live sample handloom workspace.
              </p>
            </div>

            <div className="mt-10 grid grid-cols-1 gap-8 lg:grid-cols-12">
              <div className="rehearsal-left-parallax rounded-2xl border border-neutral-200 bg-white p-6 will-change-transform sm:p-8 lg:col-span-6">
                <div className="flex items-center justify-between border-b border-neutral-200 pb-4">
                  <span className="text-sm font-semibold text-neutral-950">
                    1. Spoken Hinglish Input
                  </span>
                  <Mic className="h-4 w-4 text-neutral-500" aria-hidden="true" />
                </div>

                <div className="mt-5 flex flex-wrap gap-2">
                  {HINGLISH_VOICE_PROMPTS.map((preset) => (
                    <button
                      key={preset.id}
                      type="button"
                      onClick={() => setTranscript(preset.transcript)}
                      className={`border px-3 py-1.5 text-xs font-medium cursor-pointer whitespace-nowrap ${
                        transcript === preset.transcript
                          ? 'border-neutral-950 bg-neutral-950 text-white'
                          : 'border-neutral-300 bg-white text-neutral-700 hover:border-neutral-950'
                      }`}
                    >
                      {preset.label}
                    </button>
                  ))}
                </div>

                <label
                  htmlFor="landing-transcript"
                  className="mt-5 block text-xs font-medium text-neutral-600"
                >
                  Hinglish Description Transcript
                </label>
                <textarea
                  id="landing-transcript"
                  rows={3}
                  value={transcript}
                  onChange={(e) => setTranscript(e.target.value)}
                  className="mt-1.5 w-full border border-neutral-300 bg-white p-3 text-sm text-neutral-950 focus:border-neutral-950 focus:outline-none"
                />

                <p className="mt-3 text-xs text-neutral-500">
                  Tip: Try changing words like &ldquo;baarah sau&rdquo; or &ldquo;paanch piece&rdquo;
                  to watch live field extraction update on the right.
                </p>
              </div>

              <form
                onSubmit={handleSaveDraftToSample}
                className="rehearsal-right-parallax rounded-2xl border border-neutral-200 bg-white p-6 will-change-transform sm:p-8 lg:col-span-6"
              >
                <div className="flex items-center justify-between border-b border-neutral-200 pb-4">
                  <span className="text-sm font-semibold text-neutral-950">
                    2. Structured Draft Review
                  </span>
                  <span className="text-xs text-neutral-500">Editable before save</span>
                </div>

                <div className="mt-5 space-y-4">
                  <div>
                    <label
                      htmlFor="draft-name"
                      className="block text-xs font-medium text-neutral-600"
                    >
                      Item Name (English)
                    </label>
                    <input
                      id="draft-name"
                      type="text"
                      value={editedName}
                      onChange={(e) => setEditedName(e.target.value)}
                      className="mt-1.5 w-full border border-neutral-300 bg-white px-3 py-2 text-sm text-neutral-950 focus:border-neutral-950 focus:outline-none"
                    />
                  </div>

                  <div className="text-xs text-neutral-500">
                    Regional Label: <span className="text-neutral-900">{parsed.nameRegional}</span>
                  </div>

                  <div className="grid grid-cols-3 gap-3">
                    <div>
                      <label
                        htmlFor="draft-price"
                        className="block text-xs font-medium text-neutral-600"
                      >
                        Price (INR)
                      </label>
                      <input
                        id="draft-price"
                        type="number"
                        min="1"
                        value={editedPrice}
                        onChange={(e) => setEditedPrice(e.target.value)}
                        className="mt-1.5 w-full border border-neutral-300 bg-white px-3 py-2 text-sm tabular-nums text-neutral-950 focus:border-neutral-950 focus:outline-none"
                      />
                    </div>
                    <div>
                      <label
                        htmlFor="draft-stock"
                        className="block text-xs font-medium text-neutral-600"
                      >
                        Stock ({parsed.unit})
                      </label>
                      <input
                        id="draft-stock"
                        type="number"
                        min="0"
                        value={editedStock}
                        onChange={(e) => setEditedStock(e.target.value)}
                        className="mt-1.5 w-full border border-neutral-300 bg-white px-3 py-2 text-sm tabular-nums text-neutral-950 focus:border-neutral-950 focus:outline-none"
                      />
                    </div>
                    <div>
                      <label
                        htmlFor="draft-category"
                        className="block text-xs font-medium text-neutral-600"
                      >
                        Category
                      </label>
                      <select
                        id="draft-category"
                        value={editedCategory}
                        onChange={(e) => setEditedCategory(e.target.value as ProductCategory)}
                        className="mt-1.5 w-full border border-neutral-300 bg-white px-3 py-2 text-sm text-neutral-950 focus:border-neutral-950 focus:outline-none"
                      >
                        <option value="Sarees">Sarees</option>
                        <option value="Dupattas">Dupattas</option>
                        <option value="Stoles">Stoles</option>
                        <option value="Yardage">Yardage</option>
                      </select>
                    </div>
                  </div>
                </div>

                <div className="mt-6 flex items-center justify-between border-t border-neutral-200 pt-5">
                  <div className="text-sm font-semibold tabular-nums text-neutral-950">
                    {formatInr(Number.parseInt(editedPrice, 10) || parsed.priceInr)}
                  </div>
                  <button
                    type="submit"
                    className="inline-flex items-center gap-2 whitespace-nowrap bg-neutral-950 px-4 py-2.5 text-sm font-medium text-white hover:bg-neutral-800 cursor-pointer"
                  >
                    <Check className="h-4 w-4" aria-hidden="true" />
                    Save to Sample Workspace
                  </button>
                </div>
              </form>
            </div>
          </div>
        </section>

        {/* Section 5: Dashed 3-Column Pillars with Staggered Parallax */}
        <section
          id="expansion"
          className="expansion-parallax-trigger border-b border-neutral-200 bg-white py-20 md:py-28"
        >
          <div className="mx-auto max-w-6xl px-6">
            <div className="flex flex-col justify-between gap-6 pb-12 md:flex-row md:items-end">
              <div>
                <p className="text-xs font-medium text-neutral-500">Designed for Real Shops</p>
                <h2
                  className="mt-2 text-3xl font-semibold tracking-tight text-neutral-950"
                  style={{ textWrap: 'balance' }}
                >
                  Filter out catalog clutter across every counter trade.
                </h2>
              </div>
              <button
                type="button"
                onClick={onOpenSampleWorkspace}
                className="inline-flex items-center gap-1.5 self-start text-sm font-medium text-neutral-950 underline underline-offset-4 hover:text-neutral-600 cursor-pointer"
              >
                Launch interactive workspace
                <ArrowUpRight className="h-4 w-4" aria-hidden="true" />
              </button>
            </div>

            <div className="grid grid-cols-1 border-y border-dashed border-neutral-300 md:grid-cols-3">
              <div className="pillar-parallax-item border-b border-dashed border-neutral-300 py-8 will-change-transform md:border-b-0 md:border-r md:pr-8">
                <div className="text-xs font-medium tabular-nums text-neutral-400">01</div>
                <h3 className="mt-4 text-xl font-semibold text-neutral-950">
                  Artisan Collectives
                </h3>
                <p className="mt-3 text-sm leading-relaxed text-neutral-600">
                  Dictate handloom items, regional weave names, and variant counts while packing,
                  then hand off final catalog review to a coordinator on the web.
                </p>
              </div>
              <div className="pillar-parallax-item border-b border-dashed border-neutral-300 py-8 will-change-transform md:border-b-0 md:border-r md:px-8">
                <div className="text-xs font-medium tabular-nums text-neutral-400">02</div>
                <h3 className="mt-4 text-xl font-semibold text-neutral-950">
                  Counter &amp; Kirana Staff
                </h3>
                <p className="mt-3 text-sm leading-relaxed text-neutral-600">
                  Record restocks and shelf adjustments in Hinglish without pausing customer service,
                  with idempotent sync that never duplicates SKUs.
                </p>
              </div>
              <div className="pillar-parallax-item py-8 will-change-transform md:pl-8">
                <div className="text-xs font-medium tabular-nums text-neutral-400">03</div>
                <h3 className="mt-4 text-xl font-semibold text-neutral-950">
                  Owners &amp; Wholesalers
                </h3>
                <p className="mt-3 text-sm leading-relaxed text-neutral-600">
                  Run spoken low-stock checks from a laptop desk, update shop metadata across
                  connected devices, and export bilingual buyer cards.
                </p>
              </div>
            </div>
          </div>
        </section>
      </main>

      <footer className="bg-neutral-950 py-14 text-white">
        <div className="mx-auto flex max-w-6xl flex-col items-start justify-between gap-8 px-6 sm:flex-row sm:items-center">
          <div>
            <div className="text-lg font-semibold tracking-tight text-white">VyaparFlow</div>
            <p className="mt-1.5 text-xs text-neutral-400">
              Challenge prototype · Sample views use fictional handloom catalog data.
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-6 text-xs font-medium text-neutral-300">
            <button
              type="button"
              onClick={onOpenSampleWorkspace}
              className="hover:text-white underline-offset-4 hover:underline cursor-pointer"
            >
              Sample Dashboard
            </button>
            <button
              type="button"
              onClick={onOpenAuthModal}
              className="hover:text-white underline-offset-4 hover:underline cursor-pointer"
            >
              Switch Account
            </button>
          </div>
        </div>
      </footer>
    </div>
  );
}
