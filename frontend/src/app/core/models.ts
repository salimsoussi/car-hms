export interface CurrentUser {
  email: string;
  roles: string[];
  displayName: string;
}

export interface HikeSummary {
  hikeId: string;
  title: string;
  trailName: string;
  startDateTime: string;
  difficulty: string;
  organizerName: string;
  remainingPlaces: number;
  status: string;
}

export interface TrailSummary {
  trailId: string;
  name: string;
  type: string;
  surface: string;
  difficulty: string;
  season: string;
  sector: string;
  parkingAvailable: boolean;
  startLatitude?: number | null;
  startLongitude?: number | null;
  route: number[][][];
}

export interface HikeDetails {
  hikeId: string;
  title: string;
  description: string;
  trail: TrailSummary;
  startDateTime: string;
  expectedDuration: string;
  registrationDeadline: string;
  capacity: number;
  remainingPlaces: number;
  status: string;
  organizerName: string;
  organizerEmail: string;
  meetingLatitude?: number | null;
  meetingLongitude?: number | null;
}

export interface Address {
  street: string;
  city: string;
  postalCode: string;
}

export interface EmergencyContact {
  name: string;
  phoneNumber: string;
}

export interface HikerProfile {
  email: string;
  firstName: string;
  lastName: string;
  phoneNumber: string;
  address: Address;
  dateOfBirth: string;
  emergencyContact: EmergencyContact;
  skillLevel: string;
  membershipStatus: string;
  organizerLevel?: string | null;
  certificationExpiryDate?: string | null;
}

export interface SignUpSummary {
  signUpId: string;
  hikeId: string;
  hikeTitle: string;
  hikeStartDateTime: string;
  signedUpAt: string;
  status: string;
  waitlistPosition?: number | null;
}

export interface TrailUsageReport {
  trailId: string;
  trailName: string;
  from: string;
  to: string;
  hikeCount: number;
  participantCount: number;
  cancelledHikeCount: number;
}

export const DIFFICULTIES = ['FACILE', 'MODERE', 'DIFFICILE', 'TRES_DIFFICILE'];
export const SKILL_LEVELS = ['DEBUTANT', 'INTERMEDIAIRE', 'AVANCE', 'EXPERT'];

export const LABELS: Record<string, string> = {
  FACILE: 'Facile', MODERE: 'Modéré', DIFFICILE: 'Difficile', TRES_DIFFICILE: 'Très difficile',
  DEBUTANT: 'Débutant', INTERMEDIAIRE: 'Intermédiaire', AVANCE: 'Avancé', EXPERT: 'Expert',
  OUVERTE: 'Ouverte', COMPLETE: 'Complète', FERMEE: 'Fermée', TERMINEE: 'Terminée', ANNULEE: 'Annulée',
  CONFIRMEE: 'Confirmée', EN_ATTENTE: "En liste d'attente",
  ACTIVE: 'Active', EXPIREE: 'Expirée', SUSPENDUE: 'Suspendue',
  TOUTE_L_ANNEE: "Toute l'année", HIVER: 'Hiver', ETE: 'Été', HORS_HIVER: 'Hors hiver',
};
