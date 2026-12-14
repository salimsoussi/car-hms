import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { errorMessage } from '../core/api.service';
import { AuthService } from '../core/auth.service';

/** CU-03 Se connecter. */
@Component({
  selector: 'app-login',
  imports: [FormsModule, RouterLink],
  template: `
    <div class="narrow">
      <h1>Connexion</h1>
      <form (ngSubmit)="login()">
        <label>Courriel <input name="email" type="email" [(ngModel)]="email" required autocomplete="username" /></label>
        <label>Mot de passe <input name="password" type="password" [(ngModel)]="password" required autocomplete="current-password" /></label>
        @if (error) { <p class="error">{{ error }}</p> }
        <button type="submit">Se connecter</button>
      </form>
      <p class="muted">Pas encore membre ? <a routerLink="/inscription">S'enregistrer avec un code d'invitation</a></p>
    </div>
  `,
})
export class LoginComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  email = '';
  password = '';
  error = '';

  login() {
    this.error = '';
    this.auth.login(this.email, this.password).subscribe({
      next: (user) => this.router.navigateByUrl(user.roles.includes('ADMIN') ? '/admin' : '/randonnees'),
      error: (e) => (this.error = e?.status === 401 ? 'Courriel ou mot de passe invalide.' : errorMessage(e)),
    });
  }
}
