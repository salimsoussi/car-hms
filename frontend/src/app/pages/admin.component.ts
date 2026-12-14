import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, errorMessage } from '../core/api.service';
import { LabelPipe, WhenPipe } from '../core/label.pipe';
import { DIFFICULTIES, HikerProfile } from '../core/models';

/** CU-07 (administrateur : adhésion, certification) et outils de test de la minuterie (CU-08, CU-09). */
@Component({
  selector: 'app-admin',
  imports: [FormsModule, LabelPipe, WhenPipe],
  template: `
    <h1>Administration</h1>
    <div class="detail">
      <section class="panel">
        <h3>Randonneur</h3>
        <form class="search" (ngSubmit)="find()">
          <label>Courriel <input name="email" type="email" [(ngModel)]="email" required /></label>
          <button type="submit">Rechercher</button>
        </form>
        @if (hiker; as h) {
          <p><strong>{{ h.firstName }} {{ h.lastName }}</strong> ({{ h.email }}) · niveau {{ h.skillLevel | label }}</p>
          <p>Adhésion : <strong>{{ h.membershipStatus | label }}</strong>
            @if (h.organizerLevel) { · organisateur {{ h.organizerLevel | label }} jusqu'au {{ h.certificationExpiryDate }} }</p>

          <form class="search" (ngSubmit)="changeMembership()">
            <label>Statut d'adhésion
              <select name="membership" [(ngModel)]="membership">
                <option value="ACTIVE">Active</option>
                <option value="EXPIREE">Expirée</option>
                <option value="SUSPENDUE">Suspendue</option>
              </select>
            </label>
            <button type="submit">Modifier</button>
          </form>

          <form (ngSubmit)="recordCertification()">
            <h4>Certification de chef de randonnée</h4>
            <div class="row">
              <label>Numéro <input name="number" [(ngModel)]="cert.certificateNumber" required /></label>
              <label>Niveau d'organisateur
                <select name="level" [(ngModel)]="cert.organizerLevel">
                  @for (d of difficulties; track d) { <option [value]="d">{{ d | label }}</option> }
                </select>
              </label>
            </div>
            <div class="row">
              <label>Délivrée le <input name="issue" type="date" [(ngModel)]="cert.issueDate" required /></label>
              <label>Expire le <input name="expiry" type="date" [(ngModel)]="cert.expiryDate" required /></label>
            </div>
            <button type="submit">Enregistrer la certification</button>
          </form>
        }
        @if (message) { <p class="success">{{ message }}</p> }
        @if (error) { <p class="error">{{ error }}</p> }
      </section>

      <section class="panel">
        <h3>Minuterie (tests et démonstration)</h3>
        <p class="muted">La minuterie s'exécute automatiquement chaque minute. Ces boutons évitent d'attendre une échéance réelle.</p>
        <p>Heure du système : <strong>{{ clockNow | when }}</strong> (décalage {{ offset }} h)</p>
        <div class="actions">
          <button (click)="advance(1)">+1 h</button>
          <button (click)="advance(6)">+6 h</button>
          <button (click)="advance(24)">+24 h</button>
          <button class="secondary" (click)="resetClock()">Heure réelle</button>
        </div>
        <button (click)="runTimer()">Exécuter la minuterie maintenant</button>
        @if (timerResult) { <p class="success">{{ timerResult }}</p> }
      </section>
    </div>
  `,
})
export class AdminComponent implements OnInit {
  private api = inject(ApiService);
  difficulties = DIFFICULTIES;
  email = '';
  hiker: HikerProfile | null = null;
  membership = 'ACTIVE';
  cert = { certificateNumber: '', issueDate: '', expiryDate: '', organizerLevel: 'MODERE' };
  message = '';
  error = '';
  clockNow = '';
  offset = 0;
  timerResult = '';

  ngOnInit() {
    this.api.clock().subscribe((c) => this.showClock(c));
  }

  find() {
    this.message = this.error = '';
    this.api.hiker(this.email).subscribe({
      next: (h) => { this.hiker = h; this.membership = h.membershipStatus; },
      error: () => { this.hiker = null; this.error = 'Aucun randonneur avec ce courriel.'; },
    });
  }

  changeMembership() {
    this.message = this.error = '';
    this.api.changeMembership(this.email, this.membership).subscribe({
      next: () => { this.message = "Statut d'adhésion modifié."; this.find(); },
      error: (e) => (this.error = errorMessage(e)),
    });
  }

  recordCertification() {
    this.message = this.error = '';
    this.api.recordCertification(this.email, this.cert).subscribe({
      next: (r: any) => { this.find(); this.message = r?.message ?? 'Certification enregistrée.'; },
      error: (e) => (this.error = errorMessage(e)),
    });
  }

  advance(hours: number) {
    this.api.advanceClock(hours).subscribe((c) => this.showClock(c));
  }

  resetClock() {
    this.api.resetClock().subscribe((c) => this.showClock(c));
  }

  runTimer() {
    this.api.runTimer().subscribe((r) =>
      (this.timerResult = `${r.closedHikes} randonnée(s) fermée(s), ${r.remindersSent} rappel(s) envoyé(s).`));
  }

  private showClock(c: { now: string; offsetHours: number }) {
    this.clockNow = c.now;
    this.offset = c.offsetHours;
  }
}
