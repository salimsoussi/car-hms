import { Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { LabelPipe, WhenPipe } from '../core/label.pipe';
import { HikeSummary } from '../core/models';

/** CU-11 (étape 1) : randonnées que l'organisateur ou l'administrateur peut annuler. */
@Component({
  selector: 'app-manage-hikes',
  imports: [RouterLink, LabelPipe, WhenPipe],
  template: `
    <h1>Gérer les randonnées</h1>
    <p class="muted">Ouvrez une randonnée pour l'annuler (un motif est demandé).</p>
    @if (error) { <p class="error">{{ error }}</p> }
    @if (hikes.length === 0) { <p class="muted">Aucune randonnée à venir.</p> }
    @else {
      <table>
        <thead><tr><th>Randonnée</th><th>Sentier</th><th>Date</th><th>Statut</th><th>Places restantes</th></tr></thead>
        <tbody>
          @for (h of hikes; track h.hikeId) {
            <tr>
              <td><a [routerLink]="['/randonnees', h.hikeId]">{{ h.title }}</a></td>
              <td>{{ h.trailName }}</td>
              <td>{{ h.startDateTime | when }}</td>
              <td>{{ h.status | label }}</td>
              <td>{{ h.remainingPlaces }}</td>
            </tr>
          }
        </tbody>
      </table>
    }
  `,
})
export class ManageHikesComponent implements OnInit {
  private api = inject(ApiService);
  hikes: HikeSummary[] = [];
  error = '';

  ngOnInit() {
    this.api.cancellableHikes().subscribe({ next: (h) => (this.hikes = h), error: (e) => (this.error = errorMessage(e)) });
  }
}
