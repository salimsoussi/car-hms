import { Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, errorMessage } from '../core/api.service';
import { TrailSummary, TrailUsageReport } from '../core/models';

/** CU-12 Générer un rapport d'utilisation des sentiers (administrateur). */
@Component({
  selector: 'app-report',
  imports: [FormsModule],
  template: `
    <div class="narrow">
      <h1>Rapport d'utilisation d'un sentier</h1>
      <form (ngSubmit)="generate()">
        <label>Sentier
          <select name="trail" [(ngModel)]="trailId" required>
            <option value="" disabled>Choisir un sentier…</option>
            @for (t of trails; track t.trailId) { <option [value]="t.trailId">{{ t.name }}</option> }
          </select>
        </label>
        <div class="row">
          <label>Du <input name="from" type="date" [(ngModel)]="from" required /></label>
          <label>Au <input name="to" type="date" [(ngModel)]="to" required /></label>
        </div>
        @if (error) { <p class="error">{{ error }}</p> }
        <button type="submit">Générer</button>
      </form>
      @if (report; as r) {
        <div class="panel">
          <h3>{{ r.trailName }} — du {{ r.from }} au {{ r.to }}</h3>
          <div class="stats">
            <div><strong>{{ r.hikeCount }}</strong><span>randonnées</span></div>
            <div><strong>{{ r.participantCount }}</strong><span>participants</span></div>
            <div><strong>{{ r.cancelledHikeCount }}</strong><span>randonnées annulées</span></div>
          </div>
        </div>
      }
    </div>
  `,
})
export class ReportComponent implements OnInit {
  private api = inject(ApiService);
  trails: TrailSummary[] = [];
  trailId = '';
  from = new Date(new Date().getFullYear(), 0, 1).toISOString().slice(0, 10);
  to = new Date(new Date().getFullYear(), 11, 31).toISOString().slice(0, 10);
  report: TrailUsageReport | null = null;
  error = '';

  ngOnInit() {
    this.api.trails().subscribe({ next: (t) => (this.trails = t), error: (e) => (this.error = errorMessage(e)) });
  }

  generate() {
    this.error = '';
    this.report = null;
    this.api.report(this.trailId, this.from, this.to).subscribe({
      next: (r) => (this.report = r),
      error: (e) => (this.error = errorMessage(e)),
    });
  }
}
