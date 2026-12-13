import { RenderMode, ServerRoute } from '@angular/ssr';

export const serverRoutes: ServerRoute[] = [
  // Pages publiques : pré-rendues au build
  { path: 'login', renderMode: RenderMode.Prerender },
  { path: 'forgot-password', renderMode: RenderMode.Prerender },
  { path: 'reset-password', renderMode: RenderMode.Prerender },
  // Pages protégées (guards selon le rôle) : rendues dans le navigateur uniquement.
  // Les pré-rendre produirait des redirections vers /login figées dans le build.
  { path: '**', renderMode: RenderMode.Client }
];
