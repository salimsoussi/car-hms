import { Routes } from '@angular/router';
import { roleGuard } from './core/auth.service';
import { AdminComponent } from './pages/admin.component';
import { CreateHikeComponent } from './pages/create-hike.component';
import { HikeDetailComponent } from './pages/hike-detail.component';
import { HikeListComponent } from './pages/hike-list.component';
import { LoginComponent } from './pages/login.component';
import { ManageHikesComponent } from './pages/manage-hikes.component';
import { MySignUpsComponent } from './pages/my-signups.component';
import { ProfileComponent } from './pages/profile.component';
import { RegisterComponent } from './pages/register.component';
import { ReportComponent } from './pages/report.component';

export const routes: Routes = [
  { path: '', pathMatch: 'full', redirectTo: 'randonnees' },
  { path: 'randonnees', component: HikeListComponent },
  { path: 'randonnees/:id', component: HikeDetailComponent },
  { path: 'connexion', component: LoginComponent },
  { path: 'inscription', component: RegisterComponent },
  { path: 'pour-moi', component: HikeListComponent, data: { matching: true }, canActivate: [roleGuard('HIKER')] },
  { path: 'mes-inscriptions', component: MySignUpsComponent, canActivate: [roleGuard('HIKER')] },
  { path: 'profil', component: ProfileComponent, canActivate: [roleGuard('HIKER')] },
  { path: 'organiser', component: CreateHikeComponent, canActivate: [roleGuard('ORGANIZER')] },
  { path: 'gestion', component: ManageHikesComponent, canActivate: [roleGuard('ORGANIZER', 'ADMIN')] },
  { path: 'admin', component: AdminComponent, canActivate: [roleGuard('ADMIN')] },
  { path: 'rapport', component: ReportComponent, canActivate: [roleGuard('ADMIN')] },
  { path: '**', redirectTo: 'randonnees' },
];
