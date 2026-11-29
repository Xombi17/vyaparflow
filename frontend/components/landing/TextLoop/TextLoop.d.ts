import type { CSSProperties, ReactElement } from "react";

interface TextLoopProps {
  id?: string;
  text?: string;
  shape?: "wave" | "circle" | "infinity" | "arch" | "line";
  path?: string;
  speed?: number;
  direction?: "forward" | "reverse";
  separator?: string;
  curviness?: number;
  tilt?: number;
  cross?: boolean;
  crossColor?: string;
  crossAngle?: number;
  draggable?: boolean;
  scrollBoost?: number;
  fontSize?: number;
  fontWeight?: CSSProperties["fontWeight"];
  letterSpacing?: number;
  uppercase?: boolean;
  outline?: boolean;
  outlineWidth?: number;
  color?: string;
  ribbon?: boolean;
  ribbonColor?: string;
  lowerFill?: string;
  ribbonWidth?: number;
  edgeFade?: number;
  pauseOnHover?: boolean;
  className?: string;
  style?: CSSProperties;
}

export default function TextLoop(props: TextLoopProps): ReactElement;
