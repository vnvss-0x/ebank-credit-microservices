import { HttpErrorResponse } from '@angular/common/http';

export type Flash = { ok: boolean; text: string } | null;

export function errorText(error: unknown): string {
  if (!(error instanceof HttpErrorResponse)) return 'Une erreur est survenue';
  if (error.status === 403) return 'Accès refusé';
  if (typeof error.error?.detail === 'string') return error.error.detail;
  if (error.status === 0 || error.status >= 500) return 'Service momentanément indisponible';
  return `Erreur ${error.status}`;
}
