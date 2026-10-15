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
        zenvora: {
          50: "#EFF6FF",
          100: "#DBEAFE",
          200: "#BFDBFE",
          300: "#93C5FD",
          400: "#60A5FA",
          500: "#2D5FD8",
          600: "#2563EB",
          700: "#1D4ED8",
          800: "#1E40AF",
          900: "#1B2540",
          950: "#0B1120",
          cyan: "#4FC3F0",
        },
      },
    },
  },
  plugins: [],
};

export default config;
