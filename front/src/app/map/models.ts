export interface Controverse {
  date: string;
  type: string;
  statut: string;
  resume: string;
  sources: string[];
}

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

/** Propriétés d'une feature renvoyée par /api/circonscriptions. */
export interface CirconscriptionProps {
  codeCirconscription: string;
  nomCirconscription: string;
  codeDepartement: string;
  nomDepartement: string;
  depute: Depute | null;
}
