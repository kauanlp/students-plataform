/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_API_BASE_URL?: string;
  readonly VITE_DEFAULT_API_MODE?: 'http' | 'demo';
  readonly VITE_TEACHER_TIMEZONE?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
