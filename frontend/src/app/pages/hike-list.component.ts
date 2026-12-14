import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { LabelPipe, WhenPipe } from '../core/label.pipe';
import { DIFFICULTIES, HikeSummary } from '../core/models';

/** CU-01 Parcourir les randonnées : liste, recherche et randonnées adaptées au niveau. */
@Component({
  selector: 'app-hike-list',
  imports: [FormsModule, RouterLink, LabelPipe, WhenPipe],
  template: `
    <h1>{{ matching ? 'Randonnées adaptées à mon niveau' : 'Randonnées ouvertes' }}</h1>
    @if (!matching) {
      <form class="search" (ngSubmit)="search()">
        <label>Sentier <input name="trail" [(ngModel)]="trailName" placeholder="ex. Lac-Pink" /></label>
        <label>Date <input name="date" type="date" [(ngModel)]="date" /></label>
        <label>Difficulté
          <select name="difficulty" [(ngModel)]="difficulty">
            <option value="">Toutes</option>
            @for (d of difficulties; track d) { <option [value]="d">{{ d | label }}</option> }
          </select>
        </label>
        <button type="submit">Rechercher</button>
        <button type="button" class="secondary" (click)="reset()">Tout afficher</button>
      </form>
    }
    @if (error) { <p class="error">{{ error }}</p> }
    @if (hikes.length === 0 && !error) { <p class="muted">Aucune randonnée ne correspond.</p> }
    <div class="cards">
      @for (h of hikes; track h.hikeId) {
        <a class="card" [routerLink]="['/randonnees', h.hikeId]">
          <h3>{{ h.title }}</h3>
          <p>{{ h.trailName }} · <span class="badge {{ h.difficulty }}">{{ h.difficulty | label }}</span></p>
          <p>{{ h.startDateTime | when }}</p>
          <p class="muted">Organisée par {{ h.organizerName }}</p>
          <p><strong>{{ h.remainingPlaces }}</strong> place(s) restante(s)</p>
        </a>
      }
    </div>
  `,
})
export class HikeListComponent implements OnInit {
  private api = inject(ApiService);
  private route = inject(ActivatedRoute);
  matching = false;
  hikes: HikeSummary[] = [];
  error = '';
  difficulties = DIFFICULTIES;
  trailName = '';
  date = '';
  difficulty = '';

  ngOnInit() {
    this.matching = !!this.route.snapshot.data['matching'];
    this.load();
  }

  load() {
    const request = this.matching ? this.api.matchingHikes() : this.api.openHikes();
    request.subscribe({ next: (h) => (this.hikes = h), error: (e) => (this.error = errorMessage(e)) });
  }

  search() {
    this.error = '';
    this.api.searchHikes(this.trailName, this.date, this.difficulty)
      .subscribe({ next: (h) => (this.hikes = h), error: (e) => (this.error = errorMessage(e)) });
  }

  reset() {
    this.trailName = this.date = this.difficulty = '';
    this.load();
  }
}

