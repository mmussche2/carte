import { Controverse } from './controverse';

export interface Depute {
  id: string;
  civilite: string;
  prenom: string;
  nom: string;
  groupe: string | null;
  groupeNom: string | null;
  couleur: string | null;
  controverses: Controverse[];
}
