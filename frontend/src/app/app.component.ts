import { Component, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './core/auth.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <header class="topbar">
      <a routerLink="/randonnees" class="brand">⛰ Club Cairn</a>
      <nav>
        <a routerLink="/randonnees" routerLinkActive="active">Randonnées</a>
        @if (auth.isHiker()) {
          <a routerLink="/pour-moi" routerLinkActive="active">Pour mon niveau</a>
          <a routerLink="/mes-inscriptions" routerLinkActive="active">Mes inscriptions</a>
          <a routerLink="/profil" routerLinkActive="active">Mon profil</a>
        }
        @if (auth.isOrganizer()) {
          <a routerLink="/organiser" routerLinkActive="active">Créer une randonnée</a>
        }
        @if (auth.isOrganizer() || auth.isAdmin()) {
          <a routerLink="/gestion" routerLinkActive="active">Gérer</a>
        }
        @if (auth.isAdmin()) {
          <a routerLink="/admin" routerLinkActive="active">Administration</a>
          <a routerLink="/rapport" routerLinkActive="active">Rapport</a>
        }
      </nav>
      <div class="session">
        @if (auth.user(); as user) {
          <span class="who">{{ user.displayName }}</span>
          <button class="secondary" (click)="logout()">Se déconnecter</button>
        } @else {
          <a routerLink="/inscription">Devenir membre</a>
          <a routerLink="/connexion" class="button">Se connecter</a>
        }
      </div>
    </header>
    <main><router-outlet /></main>
  `,
})
export class AppComponent {
  auth = inject(AuthService);
  private router = inject(Router);

  constructor() {
    this.auth.load().subscribe();
  }

  logout() {
    this.auth.logout().subscribe(() => this.router.navigateByUrl('/randonnees'));
  }
}
