export const LANGUAGE_OPTIONS = [
  { code: 'en', label: 'English' },
  { code: 'te', label: 'Telugu' },
  { code: 'hi', label: 'Hindi' },
  { code: 'ta', label: 'Tamil' },
  { code: 'kn', label: 'Kannada' },
  { code: 'ml', label: 'Malayalam' },
  { code: 'mr', label: 'Marathi' },
  { code: 'bn', label: 'Bengali' },
  { code: 'es', label: 'Spanish' },
  { code: 'fr', label: 'French' },
];

const LANGUAGE_MAP = Object.fromEntries(LANGUAGE_OPTIONS.map((item) => [item.code, item.label]));

export function formatLanguageLabel(code) {
  if (!code) return '';
  const normalized = String(code).trim().toLowerCase();
  return LANGUAGE_MAP[normalized] ? `${LANGUAGE_MAP[normalized]} (${normalized})` : normalized.toUpperCase();
}

export const FORMAT_OPTIONS = [
  { value: 'TEXT', label: 'Text' },
  { value: 'ARTICLE', label: 'Article' },
  { value: 'PDF', label: 'PDF' },
  { value: 'AUDIO', label: 'Audio' },
  { value: 'VIDEO', label: 'Video' },
  { value: 'INTERACTIVE', label: 'Interactive' },
];

export const LEVEL_OPTIONS = [
  { value: 'BEGINNER', label: 'Beginner' },
  { value: 'INTERMEDIATE', label: 'Intermediate' },
  { value: 'ADVANCED', label: 'Advanced' },
];
