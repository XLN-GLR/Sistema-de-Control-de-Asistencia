import type { Config } from "tailwindcss";

const config: Config = {
  content: [
    "./src/pages/**/*.{js,ts,jsx,tsx,mdx}",
    "./src/components/**/*.{js,ts,jsx,tsx,mdx}",
    "./src/app/**/*.{js,ts,jsx,tsx,mdx}",
  ],
  theme: {
    extend: {
      colors: {
        // Paleta oficial BioAsiste (DESIGN.md)
        primary: {
          DEFAULT: "#1E3A8A", // Blue 900
          variant: "#2563EB", // Blue 600
          light: "#DBEAFE",   // Blue 100
        },
        surface: {
          DEFAULT: "#FFFFFF",
          muted: "#F8FAFC",   // Slate 50
        },
        status: {
          success: "#059669", // Emerald 600 (A tiempo / Sincronizado)
          warning: "#D97706", // Amber 600 (Atraso / Desfase)
          error: "#DC2626",   // Red 600 (Ausencia / Error)
          pending: "#4B5563", // Gray 600 (Offline)
        },
      },
    },
  },
  plugins: [],
};
export default config;
