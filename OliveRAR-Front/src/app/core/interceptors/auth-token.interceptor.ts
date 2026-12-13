import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { isPlatformServer } from '@angular/common';
import { inject, PLATFORM_ID } from '@angular/core';
import { Router } from '@angular/router';
import { EMPTY, catchError, throwError } from 'rxjs';

export const authTokenInterceptor: HttpInterceptorFn = (req, next) => {
  // Rendu côté serveur / pré-rendu : l'API (chemin relatif /api) n'est pas joignable et il n'y a pas de session.
  // On ne lance donc aucun appel ; la page se charge réellement dans le navigateur.
  if (isPlatformServer(inject(PLATFORM_ID)) && req.url.startsWith('/')) {
    return EMPTY;
  }

  if (typeof localStorage === 'undefined') {
    return next(req);
  }

  const router = inject(Router);
  const token = localStorage.getItem('token');
  const request = token
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;

  return next(request).pipe(
    catchError((error: HttpErrorResponse) => {
      // Session expirée ou jeton invalide : retour à la connexion (sauf pour les appels /api/auth)
      if (error.status === 401 && token && !req.url.includes('/api/auth/')) {
        localStorage.removeItem('token');
        localStorage.removeItem('user');
        router.navigate(['/login']);
      }
      return throwError(() => error);
    })
  );
};
