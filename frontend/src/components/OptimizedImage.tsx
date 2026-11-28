'use client';

import Image from 'next/image';
import { useState } from 'react';
import { Layers } from 'lucide-react';

interface OptimizedImageProps {
  src?: string;
  alt: string;
  className?: string;
  imgClassName?: string;
  priority?: boolean;
  aspectClass?: string;
  fallbackTitle?: string;
  sizes?: string;
}

export function OptimizedImage({
  src,
  alt,
  className = '',
  imgClassName = '',
  priority = false,
  aspectClass = 'aspect-[4/3]',
  fallbackTitle,
  sizes = '(max-width: 768px) 100vw, (max-width: 1200px) 50vw, 1100px',
}: OptimizedImageProps) {
  const [failed, setFailed] = useState(false);
  const showFallback = !src || failed;

  return (
    <div
      className={`relative overflow-hidden bg-neutral-100 ${aspectClass} ${className}`}
    >
      {!showFallback ? (
        <Image
          src={src}
          alt={alt}
          fill
          priority={priority}
          sizes={sizes}
          onError={() => setFailed(true)}
          className={`object-cover ${imgClassName}`}
        />
      ) : (
        <div className="flex h-full w-full flex-col items-center justify-center gap-2 bg-neutral-100 p-6 text-center text-neutral-500">
          <Layers className="h-5 w-5 text-neutral-400" aria-hidden="true" />
          <span className="text-xs font-medium text-neutral-600">
            {fallbackTitle || alt}
          </span>
        </div>
      )}
    </div>
  );
}
