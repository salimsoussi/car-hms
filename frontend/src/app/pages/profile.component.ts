import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, errorMessage } from '../core/api.service';
import { LabelPipe } from '../core/label.pipe';
import { HikerProfile } from '../core/models';

/** CU-07 Mettre à jour un randonneur (partie randonneur). */
@Component({
  selector: 'app-profile',
  imports: [FormsModule, LabelPipe],
  template: `
    <div class="narrow">
      <h1>Mon profil</h1>
      @if (p; as p) {
        <p class="muted">{{ p.email }} · niveau {{ p.skillLevel | label }} · adhésion {{ p.membershipStatus | label }}
          @if (p.organizerLevel) { · organisateur ({{ p.organizerLevel | label }}, certification valide jusqu'au {{ p.certificationExpiryDate }}) }
        </p>
        <form (ngSubmit)="save()">
          <div class="row">
            <label>Prénom <input name="first" [(ngModel)]="p.firstName" /></label>
            <label>Nom <input name="last" [(ngModel)]="p.lastName" /></label>
          </div>
          <label>Téléphone <input name="phone" [(ngModel)]="p.phoneNumber" /></label>
          <label>Adresse <input name="street" [(ngModel)]="p.address.street" /></label>
          <div class="row">
            <label>Ville <input name="city" [(ngModel)]="p.address.city" /></label>
            <label>Code postal <input name="postal" [(ngModel)]="p.address.postalCode" /></label>
          </div>
          <div class="row">
            <label>Personne-ressource <input name="contact" [(ngModel)]="p.emergencyContact.name" /></label>
            <label>Téléphone d'urgence <input name="contactPhone" [(ngModel)]="p.emergencyContact.phoneNumber" /></label>
          </div>
          @if (message) { <p class="success">{{ message }}</p> }
          @if (error) { <p class="error">{{ error }}</p> }
          <button type="submit">Enregistrer</button>
        </form>
      }
    </div>
  `,
})
export class ProfileComponent implements OnInit {
  private api = inject(ApiService);
  p: HikerProfile | null = null;
  message = '';
  error = '';

  ngOnInit() {
    this.api.profile().subscribe({ next: (p) => (this.p = p), error: (e) => (this.error = errorMessage(e)) });
  }

  save() {
    if (!this.p) return;
    this.message = this.error = '';
    const { firstName, lastName, phoneNumber, address, emergencyContact } = this.p;
    this.api.updateProfile({ firstName, lastName, phoneNumber, address, emergencyContact }).subscribe({
      next: () => (this.message = 'Informations enregistrées.'),
      error: (e) => (this.error = errorMessage(e)),
    });
  }
}
