import { AudioWaveform } from "lucide-react";
import SpecularButton from "./SpecularButton/SpecularButton";

export const BRASS_SPECULAR = {
  tint: "#edbc8a",
  tintOpacity: 0.1,
  textColor: "#fff0dc",
  lineColor: "#f7d6a4",
  baseColor: "#ae805c",
  autoAnimate: true,
  speed: 0.8,
  proximity: 140,
} as const;

export function SectionLabel({ children }: { children: string }) {
  return (
    <SpecularButton as="span" {...BRASS_SPECULAR} className="launch-label" size="sm">
      <AudioWaveform size={17} aria-hidden="true" />{children}
    </SpecularButton>
  );
}

type Props = { id: string; label: string; title: string; description?: string; className?: string };

export default function SectionHeading({ id, label, title, description, className = "" }: Props) {
  const [lead, emphasis] = title.split("\n");

  return (
    <div className={`sec-head landing-heading ${className}`}>
      <SectionLabel>{label}</SectionLabel>
      <h2 className="h-display h-section" id={id}>{lead}{emphasis && <> <em>{emphasis}</em></>}</h2>
      {description && <p>{description}</p>}
    </div>
  );
}
