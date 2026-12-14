import { Component, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { LabelPipe } from '../core/label.pipe';
import { SKILL_LEVELS } from '../core/models';

/** CU-02 Enregistrer un randonneur (avec un code d'invitation). */
@Component({
  selector: 'app-register',
  imports: [FormsModule, LabelPipe],
  template: `
    <div class="narrow">
      <h1>Devenir membre du club</h1>
      <form (ngSubmit)="register()">
        <fieldset>
          <legend>Compte</legend>
          <label>Code d'invitation <input name="code" [(ngModel)]="f.invitationCode" required placeholder="CAIRN-0004" /></label>
          <label>Courriel <input name="email" type="email" [(ngModel)]="f.email" required /></label>
          <label>Mot de passe (8 caractères ou plus) <input name="password" type="password" [(ngModel)]="f.password" required minlength="8" /></label>
        </fieldset>
        <fieldset>
          <legend>Informations personnelles</legend>
          <div class="row">
            <label>Prénom <input name="first" [(ngModel)]="f.firstName" required /></label>
            <label>Nom <input name="last" [(ngModel)]="f.lastName" required /></label>
          </div>
          <div class="row">
            <label>Téléphone <input name="phone" [(ngModel)]="f.phoneNumber" required /></label>
            <label>Date de naissance <input name="birth" type="date" [(ngModel)]="f.dateOfBirth" required /></label>
          </div>
          <label>Adresse <input name="street" [(ngModel)]="f.address.street" required /></label>
          <div class="row">
            <label>Ville <input name="city" [(ngModel)]="f.address.city" required /></label>
            <label>Code postal <input name="postal" [(ngModel)]="f.address.postalCode" required /></label>
          </div>
          <div class="row">
            <label>Personne-ressource <input name="contact" [(ngModel)]="f.emergencyContact.name" required /></label>
            <label>Téléphone d'urgence <input name="contactPhone" [(ngModel)]="f.emergencyContact.phoneNumber" required /></label>
          </div>
          <label>Niveau d'habileté
            <select name="level" [(ngModel)]="f.skillLevel">
              @for (l of levels; track l) { <option [value]="l">{{ l | label }}</option> }
            </select>
          </label>
        </fieldset>
        <fieldset>
          <legend>Décharge de responsabilité</legend>
          <p class="muted">Je reconnais les risques liés à la randonnée et dégage le club Cairn de toute responsabilité.</p>
          <label class="check"><input type="checkbox" name="waiver" [(ngModel)]="f.waiverAccepted" /> J'accepte la décharge</label>
          <label>Nom du tuteur légal (obligatoire si moins de 18 ans) <input name="guardian" [(ngModel)]="f.legalGuardianName" /></label>
        </fieldset>
        @if (error) { <p class="error">{{ error }}</p> }
        <button type="submit">S'enregistrer</button>
      </form>
    </div>
  `,
})
export class RegisterComponent {
  private api = inject(ApiService);
  private router = inject(Router);
  levels = SKILL_LEVELS;
  error = '';
  f = {
    invitationCode: '', email: '', password: '', firstName: '', lastName: '', phoneNumber: '', dateOfBirth: '',
    address: { street: '', city: '', postalCode: '' },
    emergencyContact: { name: '', phoneNumber: '' },
    skillLevel: 'DEBUTANT', waiverAccepted: false, legalGuardianName: '',
  };

  register() {
    this.error = '';
    this.api.register({ ...this.f, legalGuardianName: this.f.legalGuardianName || null }).subscribe({
      next: () => this.router.navigate(['/connexion']),
      error: (e) => (this.error = errorMessage(e)),
    });
  }
}
