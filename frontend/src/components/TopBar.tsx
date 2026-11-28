'use client';

import { useState } from 'react';
import { Menu, X } from 'lucide-react';

interface TopBarProps {
  onOpenSampleWorkspace: () => void;
  onOpenAuthModal: () => void;
}

export function TopBar({ onOpenSampleWorkspace }: TopBarProps) {
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  const navItems = [
    { label: 'Workflow', href: '#workflow' },
    { label: 'Live Demo', href: '#rehearsal' },
    { label: 'Benchmark', href: '#benchmark' },
    { label: 'Expansion', href: '#expansion' },
  ];

  return (
    <header className="sticky top-0 z-40 border-b border-neutral-200 bg-white/95 backdrop-blur-sm">
      <div className="mx-auto flex max-w-6xl items-center justify-between gap-8 px-6 py-4">
        <a
          href="#top"
          className="whitespace-nowrap shrink-0 text-lg font-semibold tracking-tight text-neutral-950 focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-neutral-950"
        >
          VyaparFlow
        </a>

        <nav
          aria-label="Primary navigation"
          className="hidden md:flex items-center gap-7 text-sm font-medium text-neutral-600"
        >
          {navItems.map((item) => (
            <a
              key={item.href}
              href={item.href}
              className="whitespace-nowrap shrink-0 underline-offset-4 transition-colors duration-150 hover:text-neutral-950 hover:underline focus-visible:outline-2 focus-visible:outline-offset-4 focus-visible:outline-neutral-950"
            >
              {item.label}
            </a>
          ))}
        </nav>

        <div className="flex items-center gap-3 shrink-0">
          <button
            type="button"
            onClick={onOpenSampleWorkspace}
            className="hidden sm:inline-flex items-center justify-center whitespace-nowrap shrink-0 bg-neutral-950 px-4 py-2 text-xs font-medium text-white transition-colors duration-150 hover:bg-neutral-800 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-neutral-950 cursor-pointer"
          >
            Open Sample Shop
          </button>

          <button
            type="button"
            onClick={() => setMobileMenuOpen((prev) => !prev)}
            aria-label={mobileMenuOpen ? 'Close navigation menu' : 'Open navigation menu'}
            aria-expanded={mobileMenuOpen}
            className="inline-flex h-10 w-10 items-center justify-center border border-neutral-200 text-neutral-950 md:hidden focus-visible:outline-2 focus-visible:outline-neutral-950 cursor-pointer"
          >
            {mobileMenuOpen ? <X className="h-4 w-4" /> : <Menu className="h-4 w-4" />}
          </button>
        </div>
      </div>

      {mobileMenuOpen && (
        <div className="border-t border-neutral-200 bg-white px-6 py-4 md:hidden">
          <nav aria-label="Mobile navigation" className="flex flex-col gap-3">
            {navItems.map((item) => (
              <a
                key={item.href}
                href={item.href}
                onClick={() => setMobileMenuOpen(false)}
                className="py-2 text-sm font-medium text-neutral-800 hover:text-neutral-950"
              >
                {item.label}
              </a>
            ))}
            <button
              type="button"
              onClick={() => {
                setMobileMenuOpen(false);
                onOpenSampleWorkspace();
              }}
              className="mt-2 w-full bg-neutral-950 px-4 py-2.5 text-sm font-medium text-white cursor-pointer"
            >
              Open Sample Shop
            </button>
          </nav>
        </div>
      )}
    </header>
  );
}
