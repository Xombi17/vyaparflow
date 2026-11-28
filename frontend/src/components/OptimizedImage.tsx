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
}

export function OptimizedImage({
  src,
  alt,
  className = '',
  imgClassName = '',
  priority = false,
  aspectClass = 'aspect-[4/3]',
  fallbackTitle,
}: OptimizedImageProps) {
  const [loaded, setLoaded] = useState(false);
  const [failed, setFailed] = useState(false);

  const showFallback = !src || failed;

  return (
    <div
      className={`relative overflow-hidden bg-neutral-100 ${aspectClass} ${className}`}
    >
      {!showFallback ? (
        <>
          {!loaded && (
            <div
              aria-hidden="true"
              className="absolute inset-0 bg-neutral-100"
            />
          )}
          <img
            src={src}
            alt={alt}
            loading={priority ? 'eager' : 'lazy'}
            decoding="async"
            fetchPriority={priority ? 'high' : 'auto'}
            referrerPolicy="no-referrer"
            onLoad={() => setLoaded(true)}
            onError={() => setFailed(true)}
            className={`h-full w-full object-cover transition-opacity duration-300 ${
              loaded ? 'opacity-100' : 'opacity-0'
            } ${imgClassName}`}
          />
        </>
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
