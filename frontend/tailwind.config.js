/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        background: '#F7F6F2',
        surface: {
          DEFAULT: '#FFFFFF',
          subtle: '#F0F0EA',
          muted: '#E9E9E2',
        },
        foreground: '#222824',
        muted: {
          DEFAULT: '#F0F0EA',
          foreground: '#737B75',
        },
        border: '#E2E4DC',
        input: '#E2E4DC',
        sage: {
          DEFAULT: '#DDEBE0',
          ink: '#285742',
          light: '#EEF6F0',
        },
        powder: {
          DEFAULT: '#E2ECF6',
          ink: '#23527C',
        },
        lavender: {
          DEFAULT: '#EAE4F4',
          ink: '#4E3A6B',
        },
        peach: {
          DEFAULT: '#F7E6D9',
          ink: '#7C4626',
        },
        status: {
          success: '#2D6A4F',
          warning: '#8A5A14',
          danger: '#A23B3B',
          info: '#1D638B',
        },
      },
      fontFamily: {
        sans: ['Geist', 'Inter', '-apple-system', 'BlinkMacSystemFont', 'Segoe UI', 'sans-serif'],
        mono: ['"IBM Plex Mono"', 'ui-monospace', 'SFMono-Regular', 'Menlo', 'monospace'],
        serif: ['Fraunces', 'Georgia', 'serif'],
      },
      borderRadius: {
        sm: '6px',
        DEFAULT: '8px',
        md: '10px',
        lg: '12px',
        xl: '16px',
      },
      boxShadow: {
        subtle: '0 1px 2px 0 rgba(0, 0, 0, 0.03)',
        card: '0 1px 3px 0 rgba(0, 0, 0, 0.04), 0 1px 2px -1px rgba(0, 0, 0, 0.04)',
        dialog: '0 10px 25px -5px rgba(0, 0, 0, 0.08), 0 8px 10px -6px rgba(0, 0, 0, 0.04)',
      },
    },
  },
  plugins: [],
};
