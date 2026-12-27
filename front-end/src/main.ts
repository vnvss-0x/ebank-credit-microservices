import { bootstrapApplication } from '@angular/platform-browser';
import { appConfig } from './app/app.config';
import { App } from './app/app';
import { initAuth } from './app/core/auth';

initAuth()
  .then(() => bootstrapApplication(App, appConfig))
  .catch((err) => {
    console.error(err);
    document.body.textContent = 'Connexion à Keycloak impossible. Vérifiez que le conteneur est démarré.';
  });
