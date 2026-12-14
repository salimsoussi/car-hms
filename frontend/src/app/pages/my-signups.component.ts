import { Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { LabelPipe, WhenPipe } from '../core/label.pipe';
import { SignUpSummary } from '../core/models';

/** CU-06 Annuler une inscription. */
@Component({
  selector: 'app-my-signups',
  imports: [RouterLink, LabelPipe, WhenPipe],
  template: `
    <h1>Mes inscriptions</h1>
    @if (message) { <p class="success">{{ message }}</p> }
    @if (error) { <p class="error">{{ error }}</p> }
    @if (signUps.length === 0) { <p class="muted">Aucune inscription annulable.</p> }
    @else {
      <table>
        <thead><tr><th>Randonnée</th><th>Date</th><th>Statut</th><th>Position</th><th></th></tr></thead>
        <tbody>
          @for (s of signUps; track s.signUpId) {
            <tr>
              <td><a [routerLink]="['/randonnees', s.hikeId]">{{ s.hikeTitle }}</a></td>
              <td>{{ s.hikeStartDateTime | when }}</td>
              <td>{{ s.status | label }}</td>
              <td>{{ s.waitlistPosition ?? '—' }}</td>
              <td><button class="danger" (click)="cancel(s)">Annuler</button></td>
            </tr>
          }
        </tbody>
      </table>
    }
  `,
})
export class MySignUpsComponent implements OnInit {
  private api = inject(ApiService);
  signUps: SignUpSummary[] = [];
  message = '';
  error = '';

  ngOnInit() {
    this.load();
  }

  load() {
    this.api.mySignUps().subscribe({ next: (s) => (this.signUps = s), error: (e) => (this.error = errorMessage(e)) });
  }

  cancel(s: SignUpSummary) {
    this.message = this.error = '';
    this.api.cancelSignUp(s.signUpId).subscribe({
      next: () => { this.message = `Inscription à « ${s.hikeTitle} » annulée.`; this.load(); },
      error: (e) => (this.error = errorMessage(e)),
    });
  }
}
