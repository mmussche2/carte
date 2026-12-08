import { HttpClient } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, inject, output, signal } from '@angular/core';
import { Observable } from 'rxjs';
import { API_URL } from '../api';
import { ControverseAdmin } from '../models';

const URL_ADMIN = `${API_URL}/admin/controverses`;

/** Popup admin : casseroles proposées (visiteurs, recherche automatique) à valider ou refuser. */
@Component({
  selector: 'app-admin-casseroles',
  templateUrl: './admin-casseroles.html',
  styleUrl: './admin-casseroles.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AdminCasserolesComponent {
  private readonly http = inject(HttpClient);

  /** Une casserole validée est désormais publique : le parent peut rafraîchir ses données. */
  readonly validated = output<ControverseAdmin>();
  readonly closed = output<void>();

  protected readonly propositions = signal<ControverseAdmin[]>([]);
  protected readonly loading = signal(true);
  /** Identifiant en cours de traitement (boutons désactivés). */
  protected readonly busyId = signal<number | null>(null);
  protected readonly error = signal('');

  constructor() {
    this.http.get<ControverseAdmin[]>(URL_ADMIN, { params: { publiee: false } }).subscribe({
      next: (list) => {
        this.propositions.set(list);
        this.loading.set(false);
      },
      error: () => {
        this.error.set($localize`:@@admin.erreur.chargement:Impossible de charger les propositions.`);
        this.loading.set(false);
      },
    });
  }

  protected validate(p: ControverseAdmin): void {
    this.treat(p, this.http.patch<void>(`${URL_ADMIN}/${p.id}`, null), () => this.validated.emit(p));
  }

  protected reject(p: ControverseAdmin): void {
    this.treat(p, this.http.delete<void>(`${URL_ADMIN}/${p.id}`));
  }

  protected close(): void {
    this.closed.emit();
  }

  private treat(p: ControverseAdmin, call: Observable<void>, onDone?: () => void): void {
    if (this.busyId() !== null) return;
    this.busyId.set(p.id);
    this.error.set('');
    call.subscribe({
      next: () => {
        this.propositions.update((list) => list.filter((c) => c.id !== p.id));
        this.busyId.set(null);
        onDone?.();
      },
      error: () => {
        this.error.set($localize`:@@admin.erreur.action:L'action a échoué : réessayez (session expirée ?).`);
        this.busyId.set(null);
      },
    });
  }
}
