import { HttpInterceptorFn } from '@angular/common/http';
import Keycloak from 'keycloak-js';
import { from, switchMap } from 'rxjs';

let keycloak: Keycloak;

export const auth = {
  get subject(): string { return keycloak.subject ?? ''; },
  get name(): string { return keycloak.tokenParsed?.['name'] ?? ''; },
  get firstName(): string { return keycloak.tokenParsed?.['given_name'] ?? ''; },
  hasRole(role: 'CLIENT' | 'ADVISOR'): boolean { return keycloak.hasRealmRole(role); },
  logout(): void { void keycloak.logout({ redirectUri: location.origin + '/' }); },
};

export async function initAuth(): Promise<void> {
  const response = await fetch('/config.json');
  if (!response.ok) throw new Error('Configuration de connexion inaccessible');
  const { keycloakUrl, realm, clientId } = await response.json();
  keycloak = new Keycloak({ url: keycloakUrl, realm, clientId });
  await keycloak.init({ onLoad: 'login-required', pkceMethod: 'S256', checkLoginIframe: false });
}

async function freshToken(): Promise<string> {
  try {
    await keycloak.updateToken(30);
    if (keycloak.token) return keycloak.token;
  } catch {
    await keycloak.login();
  }
  throw new Error('Session expirée');
}

export const authInterceptor: HttpInterceptorFn = (request, next) => {
  if (!request.url.startsWith('/api/')) return next(request);
  return from(freshToken()).pipe(
    switchMap((token) => next(request.clone({ setHeaders: { Authorization: `Bearer ${token}` } }))),
  );
};
