import { Depute } from './depute';

/** Propriétés d'une feature renvoyée par /api/circonscriptions. */
export interface CirconscriptionProps {
  codeCirconscription: string;
  nomCirconscription: string;
  codeDepartement: string;
  nomDepartement: string;
  depute: Depute | null;
}
