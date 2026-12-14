import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { LabelPipe } from '../core/label.pipe';
import { TrailSummary } from '../core/models';
import { LatLng } from '../map/map-adapter';
import { TrailMapComponent } from '../map/trail-map.component';

/** CU-10 Créer une randonnée (organisateur). */
@Component({
  selector: 'app-create-hike',
  imports: [FormsModule, LabelPipe, TrailMapComponent],
  template: `
    <div class="narrow">
      <h1>Créer une randonnée</h1>
      <form (ngSubmit)="create()">
        <label>Sentier (liste de la CCN, randonnée permise)
          <select name="trail" [(ngModel)]="f.trailId" required>
            <option value="" disabled>Choisir un sentier…</option>
            @for (t of trails; track t.trailId) {
              <option [value]="t.trailId">{{ t.name }} — {{ t.difficulty | label }} — {{ t.season | label }}</option>
            }
          </select>
        </label>
        @if (selected(); as t) {
          <p class="muted">{{ t.type }} · {{ t.surface }} · secteur {{ t.sector }} · stationnement {{ t.parkingAvailable ? 'oui' : 'non' }}</p>
          <app-trail-map [route]="t.route" [start]="startOf(t)" [meetingPoint]="meeting" [editable]="true"
                         (meetingPointChange)="meeting = $event" />
          @if (meeting) {
            <p>Point de rencontre : {{ meeting[0].toFixed(5) }}, {{ meeting[1].toFixed(5) }}
              <button type="button" class="secondary" (click)="meeting = null">Retirer</button></p>
          }
        }
        <label>Titre <input name="title" [(ngModel)]="f.title" required /></label>
        <label>Description <textarea name="description" [(ngModel)]="f.description" rows="3"></textarea></label>
        <div class="row">
          <label>Début <input name="start" type="datetime-local" [(ngModel)]="f.startDateTime" required /></label>
          <label>Durée prévue (heures) <input name="duration" type="number" min="0.5" step="0.5" [(ngModel)]="hours" required /></label>
        </div>
        <div class="row">
          <label>Date limite d'inscription <input name="deadline" type="datetime-local" [(ngModel)]="f.registrationDeadline" required /></label>
          <label>Capacité <input name="capacity" type="number" min="1" [(ngModel)]="f.capacity" required /></label>
        </div>
        <p class="muted">La date limite doit être au plus 14 jours avant le début. La date doit être dans la saison du sentier.</p>
        @if (error) { <p class="error">{{ error }}</p> }
        <button type="submit">Créer</button>
      </form>
    </div>
  `,
})
export class CreateHikeComponent implements OnInit {
  private api = inject(ApiService);
  private router = inject(Router);
  trails: TrailSummary[] = [];
  error = '';
  hours = 3;
  meeting: LatLng | null = null;
  f = { trailId: '', title: '', description: '', startDateTime: '', registrationDeadline: '', capacity: 12 };

  ngOnInit() {
    this.api.trails().subscribe({ next: (t) => (this.trails = t), error: (e) => (this.error = errorMessage(e)) });
  }

  selected(): TrailSummary | undefined {
    return this.trails.find((t) => t.trailId === this.f.trailId);
  }

  startOf(t: TrailSummary): LatLng | null {
    return t.startLatitude != null && t.startLongitude != null ? [t.startLatitude, t.startLongitude] : null;
  }

  create() {
    this.error = '';
    const body = {
      ...this.f,
      durationMinutes: Math.round(this.hours * 60),
      meetingLatitude: this.meeting?.[0] ?? null,
      meetingLongitude: this.meeting?.[1] ?? null,
    };
    this.api.createHike(body).subscribe({
      next: (r) => this.router.navigate(['/randonnees', r.hikeId]),
      error: (e) => (this.error = errorMessage(e)),
    });
  }
}
