import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  CurrentUser, HikeDetails, HikeSummary, HikerProfile, SignUpSummary, TrailSummary, TrailUsageReport,
} from './models';

/** Accès à l'API REST du backend (même origine : /api est relayé par nginx ou le proxy de développement). */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);

  // Authentification
  login(email: string, password: string): Observable<CurrentUser> {
    return this.http.post<CurrentUser>('/api/auth/login', { email, password });
  }
  logout(): Observable<unknown> {
    return this.http.post('/api/auth/logout', {});
  }
  me(): Observable<CurrentUser> {
    return this.http.get<CurrentUser>('/api/auth/me');
  }

  // Randonnées
  openHikes(): Observable<HikeSummary[]> {
    return this.http.get<HikeSummary[]>('/api/hikes');
  }
  searchHikes(trailName: string, date: string, difficulty: string): Observable<HikeSummary[]> {
    let params = new HttpParams();
    if (trailName) params = params.set('trailName', trailName);
    if (date) params = params.set('date', date);
    if (difficulty) params = params.set('difficulty', difficulty);
    return this.http.get<HikeSummary[]>('/api/hikes/search', { params });
  }
  matchingHikes(): Observable<HikeSummary[]> {
    return this.http.get<HikeSummary[]>('/api/hikes/matching');
  }
  hike(id: string): Observable<HikeDetails> {
    return this.http.get<HikeDetails>(`/api/hikes/${id}`);
  }
  signUp(hikeId: string): Observable<{ signUpId: string }> {
    return this.http.post<{ signUpId: string }>(`/api/hikes/${hikeId}/signups`, {});
  }
  trails(): Observable<TrailSummary[]> {
    return this.http.get<TrailSummary[]>('/api/trails');
  }
  createHike(body: unknown): Observable<{ hikeId: string }> {
    return this.http.post<{ hikeId: string }>('/api/hikes', body);
  }
  cancellableHikes(): Observable<HikeSummary[]> {
    return this.http.get<HikeSummary[]>('/api/hikes/cancellable');
  }
  cancelHike(hikeId: string, reason: string): Observable<unknown> {
    return this.http.post(`/api/hikes/${hikeId}/cancel`, { reason });
  }

  // Randonneur
  register(body: unknown): Observable<{ email: string }> {
    return this.http.post<{ email: string }>('/api/hikers', body);
  }
  profile(): Observable<HikerProfile> {
    return this.http.get<HikerProfile>('/api/me/profile');
  }
  updateProfile(body: unknown): Observable<unknown> {
    return this.http.put('/api/me/profile', body);
  }
  mySignUps(): Observable<SignUpSummary[]> {
    return this.http.get<SignUpSummary[]>('/api/me/signups');
  }
  cancelSignUp(signUpId: string): Observable<unknown> {
    return this.http.delete(`/api/me/signups/${signUpId}`);
  }

  // Administrateur
  hiker(email: string): Observable<HikerProfile> {
    return this.http.get<HikerProfile>('/api/admin/hikers', { params: { email } });
  }
  changeMembership(email: string, membershipStatus: string): Observable<unknown> {
    return this.http.put('/api/admin/hikers/membership', { membershipStatus }, { params: { email } });
  }
  recordCertification(email: string, body: unknown): Observable<unknown> {
    return this.http.post('/api/admin/hikers/certification', body, { params: { email } });
  }
  report(trailId: string, from: string, to: string): Observable<TrailUsageReport> {
    return this.http.get<TrailUsageReport>('/api/admin/report', { params: { trailId, from, to } });
  }
  runTimer(): Observable<{ closedHikes: number; remindersSent: number }> {
    return this.http.post<{ closedHikes: number; remindersSent: number }>('/api/admin/timer/run', {});
  }
  clock(): Observable<{ now: string; offsetHours: number }> {
    return this.http.get<{ now: string; offsetHours: number }>('/api/admin/clock');
  }
  advanceClock(hours: number): Observable<{ now: string; offsetHours: number }> {
    return this.http.post<{ now: string; offsetHours: number }>('/api/admin/clock/advance', { hours });
  }
  resetClock(): Observable<{ now: string; offsetHours: number }> {
    return this.http.post<{ now: string; offsetHours: number }>('/api/admin/clock/reset', {});
  }
}

/** Message d'erreur lisible à partir d'une réponse d'erreur HTTP. */
export function errorMessage(error: any, fallback = 'Une erreur est survenue.'): string {
  if (error?.status === 401) return 'Veuillez vous connecter.';
  if (error?.status === 403) return "Cette fonction n'est pas permise pour votre rôle.";
  return error?.error?.message ?? fallback;
}
