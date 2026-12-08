/** Vue admin d'une casserole (GET /api/admin/controverses) : identifie le député et l'origine. */
export interface ControverseAdmin {
  id: number;
  deputeId: string;
  deputeNom: string;
  date: string;
  type: string;
  statut: string;
  resume: string;
  sources: string[];
  publiee: boolean;
  /** manuelle, auto (recherche quotidienne de Claude) ou utilisateur (proposition d'un visiteur). */
  origine: string;
}
