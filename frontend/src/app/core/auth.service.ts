import { Injectable, computed, inject, signal } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Observable, catchError, map, of, tap } from 'rxjs';
import { ApiService } from './api.service';
import { CurrentUser } from './models';

/** Session de l'utilisateur connecté (le cookie de session est géré par le navigateur). */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private api = inject(ApiService);
  readonly user = signal<CurrentUser | null>(null);
  private loaded = false;

  readonly isHiker = computed(() => this.hasRole('HIKER'));
  readonly isOrganizer = computed(() => this.hasRole('ORGANIZER'));
  readonly isAdmin = computed(() => this.hasRole('ADMIN'));

  hasRole(role: string): boolean {
    return this.user()?.roles.includes(role) ?? false;
  }

  /** Charge l'utilisateur courant une seule fois (au démarrage ou au premier garde). */
  load(): Observable<CurrentUser | null> {
    if (this.loaded) return of(this.user());
    return this.api.me().pipe(
      catchError(() => of(null)),
      tap((u) => { this.user.set(u); this.loaded = true; }),
    );
  }

  login(email: string, password: string): Observable<CurrentUser> {
    return this.api.login(email, password).pipe(tap((u) => { this.user.set(u); this.loaded = true; }));
  }

  logout(): Observable<unknown> {
    return this.api.logout().pipe(
      catchError(() => of(null)),
      tap(() => this.user.set(null)),
    );
  }
}

/** Garde de route : exige un des rôles donnés, sinon renvoie à la page de connexion. */
export function roleGuard(...roles: string[]): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    return auth.load().pipe(
      map((user) => (user && roles.some((r) => user.roles.includes(r)) ? true : router.createUrlTree(['/connexion']))),
    );
  };
}
