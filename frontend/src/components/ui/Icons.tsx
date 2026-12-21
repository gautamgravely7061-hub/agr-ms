import type { SVGProps } from "react";

type IconProps = SVGProps<SVGSVGElement>;

export function AgriLogoIcon({ className = "", ...props }: IconProps) {
  return (
    <svg
      viewBox="0 0 36 36"
      width="32"
      height="32"
      fill="none"
      aria-hidden="true"
      className={className}
      {...props}
    >
      <rect width="36" height="36" rx="10" fill="rgba(255,255,255,0.16)" />
      <path
        d="M18 28V15M18 16c0-5 4-8 9-8 0 5-3 9-9 9M18 19.5c0-4-3.5-7-8-7 0 4.5 2.8 7.5 8 7.5"
        stroke="#D8F3DC"
        strokeWidth="2.3"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
      <circle cx="27" cy="9.5" r="2.6" fill="#F9A825" />
    </svg>
  );
}

export function CropIcon(props: IconProps) {
  return (
    <svg
      viewBox="0 0 24 24"
      width="22"
      height="22"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      {...props}
    >
      <path d="M12 21V9" />
      <path d="M12 11c0-4 3.5-7 8-7 0 4.5-3 7.5-8 7.5" />
      <path d="M12 15c0-3.5-3-6-7-6 0 4 2.5 6.5 7 6.5" />
      <path d="M5 21h14" />
    </svg>
  );
}

export function WeatherIcon(props: IconProps) {
  return (
    <svg
      viewBox="0 0 24 24"
      width="22"
      height="22"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      {...props}
    >
      <circle cx="9" cy="8" r="3.5" />
      <path d="M9 2v1M9 13v1M3 8h1M14 8h1M4.8 3.8l.7.7M12.5 11.5l.7.7M13.2 3.8l-.7.7" />
      <path d="M8.5 18h8a3.5 3.5 0 0 0 .4-6.98A4.5 4.5 0 0 0 8.2 12a3 3 0 0 0 .3 6Z" />
      <path d="M10 21l-1 1.5M14 21l-1 1.5M18 21l-1 1.5" />
    </svg>
  );
}

export function SoilIcon(props: IconProps) {
  return (
    <svg
      viewBox="0 0 24 24"
      width="22"
      height="22"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      {...props}
    >
      <path d="M12 13V4" />
      <path d="M12 7c0-2.5 2-4 5-4 0 2.5-1.5 4.5-5 4.5" />
      <path d="M3 16c3-1.5 6 1.5 9 0s6-1.5 9 0" />
      <path d="M3 20c3-1.5 6 1.5 9 0s6-1.5 9 0" />
    </svg>
  );
}

export function AiSparkIcon(props: IconProps) {
  return (
    <svg
      viewBox="0 0 24 24"
      width="22"
      height="22"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      {...props}
    >
      <path d="M12 3l1.8 4.2L18 9l-4.2 1.8L12 15l-1.8-4.2L6 9l4.2-1.8L12 3Z" />
      <path d="M5 17l.8 1.8L7.6 19.6l-1.8.8L5 22l-.8-1.6-1.8-.8 1.8-.8L5 17Z" />
      <path d="M19 14l.8 1.7 1.7.8-1.7.8L19 19l-.8-1.7-1.7-.8 1.7-.8L19 14Z" />
    </svg>
  );
}

export function SupportIcon(props: IconProps) {
  return (
    <svg
      viewBox="0 0 24 24"
      width="22"
      height="22"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      {...props}
    >
      <path d="M12 22s7-3.5 7-10V6l-7-3-7 3v6c0 6.5 7 10 7 10Z" />
      <path d="M9.5 12.2l1.8 1.8 3.6-4" />
    </svg>
  );
}

export function AlertBellIcon(props: IconProps) {
  return (
    <svg
      viewBox="0 0 24 24"
      width="22"
      height="22"
      fill="none"
      stroke="currentColor"
      strokeWidth="2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      {...props}
    >
      <path d="M18 8a6 6 0 1 0-12 0c0 7-3 9-3 9h18s-3-2-3-9" />
      <path d="M13.73 21a2 2 0 0 1-3.46 0" />
    </svg>
  );
}


export function MenuIcon(props: IconProps) {
  return (
    <svg
      viewBox="0 0 24 24"
      width="22"
      height="22"
      fill="none"
      stroke="currentColor"
      strokeWidth="2.2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      {...props}
    >
      <path d="M4 7h16" />
      <path d="M4 12h16" />
      <path d="M4 17h16" />
    </svg>
  );
}

export function CloseIcon(props: IconProps) {
  return (
    <svg
      viewBox="0 0 24 24"
      width="22"
      height="22"
      fill="none"
      stroke="currentColor"
      strokeWidth="2.2"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      {...props}
    >
      <path d="M18 6 6 18" />
      <path d="m6 6 12 12" />
    </svg>
  );
}
