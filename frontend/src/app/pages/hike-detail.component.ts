import { Component, OnInit, inject, input } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { DurationPipe, LabelPipe, WhenPipe } from '../core/label.pipe';
import { HikeDetails } from '../core/models';
import { LatLng } from '../map/map-adapter';
import { TrailMapComponent } from '../map/trail-map.component';

/** CU-01 (détail), CU-05 S'inscrire et CU-11 Annuler une randonnée. */
@Component({
  selector: 'app-hike-detail',
  imports: [FormsModule, RouterLink, LabelPipe, WhenPipe, DurationPipe, TrailMapComponent],
  template: `
    <a routerLink="/randonnees">← Retour aux randonnées</a>
    @if (hike; as h) {
      <h1>{{ h.title }} <span class="status">{{ h.status | label }}</span></h1>
      <div class="detail">
        <section>
          <p>{{ h.description }}</p>
          <dl>
            <dt>Date et heure</dt><dd>{{ h.startDateTime | when }}</dd>
            <dt>Durée prévue</dt><dd>{{ h.expectedDuration | duration }}</dd>
            <dt>Date limite d'inscription</dt><dd>{{ h.registrationDeadline | when }}</dd>
            <dt>Organisateur</dt><dd>{{ h.organizerName }}</dd>
            <dt>Places restantes</dt><dd>{{ h.remainingPlaces }} sur {{ h.capacity }}</dd>
          </dl>
        </section>
        <section class="panel">
          <h3>Sentier : {{ h.trail.name }}</h3>
          <dl>
            <dt>Difficulté</dt><dd><span class="badge {{ h.trail.difficulty }}">{{ h.trail.difficulty | label }}</span></dd>
            <dt>Saison</dt><dd>{{ h.trail.season | label }}</dd>
            <dt>Type</dt><dd>{{ h.trail.type }}</dd>
            <dt>Surface</dt><dd>{{ h.trail.surface }}</dd>
            <dt>Secteur</dt><dd>{{ h.trail.sector }}</dd>
            <dt>Stationnement</dt><dd>{{ h.trail.parkingAvailable ? 'Oui' : 'Non' }}</dd>
          </dl>
        </section>
      </div>

      <app-trail-map [route]="h.trail.route" [start]="start()" [meetingPoint]="meeting()" />
      <p class="muted">Tracé du sentier en rouge, départ en vert{{ meeting() ? ', point de rencontre en bleu' : '' }}.</p>

      @if (message) { <p class="success">{{ message }}</p> }
      @if (error) { <p class="error">{{ error }}</p> }

      <div class="actions">
        @if (auth.isHiker()) {
          <button (click)="signUp()">S'inscrire</button>
        } @else if (!auth.user()) {
          <a routerLink="/connexion" class="button">Se connecter pour s'inscrire</a>
        }
      </div>

      @if (canCancel()) {
        <form class="panel danger" (ngSubmit)="cancel()">
          <h3>Annuler cette randonnée</h3>
          <label>Motif <input name="reason" [(ngModel)]="reason" required placeholder="ex. Alerte d'orage" /></label>
          <button type="submit" class="danger">Annuler la randonnée</button>
        </form>
      }
    } @else if (error) {
      <p class="error">{{ error }}</p>
    }
  `,
})
export class HikeDetailComponent implements OnInit {
  readonly id = input.required<string>();
  auth = inject(AuthService);
  private api = inject(ApiService);
  hike: HikeDetails | null = null;
  message = '';
  error = '';
  reason = '';

  ngOnInit() {
    this.auth.load().subscribe();
    this.load();
  }

  load() {
    this.api.hike(this.id()).subscribe({
      next: (h) => (this.hike = h),
      error: () => (this.error = 'Randonnée introuvable.'),
    });
  }

  start(): LatLng | null {
    const t = this.hike?.trail;
    return t?.startLatitude != null && t?.startLongitude != null ? [t.startLatitude, t.startLongitude] : null;
  }

  meeting(): LatLng | null {
    const h = this.hike;
    return h?.meetingLatitude != null && h?.meetingLongitude != null ? [h.meetingLatitude, h.meetingLongitude] : null;
  }

  canCancel(): boolean {
    const h = this.hike;
    if (!h || h.status === 'ANNULEE' || h.status === 'TERMINEE') return false;
    return this.auth.isAdmin() || (this.auth.isOrganizer() && this.auth.user()?.email === h.organizerEmail);
  }

  signUp() {
    this.message = this.error = '';
    this.api.signUp(this.id()).subscribe({
      next: () => {
        this.message = "Inscription enregistrée. Un courriel de confirmation (ou votre position en liste d'attente) vous a été envoyé.";
        this.load();
      },
      error: (e) => (this.error = errorMessage(e)),
    });
  }

  cancel() {
    this.message = this.error = '';
    this.api.cancelHike(this.id(), this.reason).subscribe({
      next: () => { this.message = 'Randonnée annulée. Les randonneurs inscrits ont été avisés.'; this.load(); },
      error: (e) => (this.error = errorMessage(e)),
    });
  }
}
