import { ChangeDetectionStrategy, Component, inject, input, output, signal } from '@angular/core';
import { AuthService } from '../auth/auth';
import { ControverseFormComponent } from '../controverse-form/controverse-form';
import { CirconscriptionProps, Controverse } from '../models';

/** Popin de détail d'une circonscription : député, controverses, ajout (admin) ou proposition (visiteur). */
@Component({
  selector: 'app-circonscription-detail',
  imports: [ControverseFormComponent],
  templateUrl: './circonscription-detail.html',
  styleUrl: './circonscription-detail.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CirconscriptionDetailComponent {
  /** Le seul compte existant est ADMIN : connecté, l'ajout est publié ; sinon c'est une proposition à valider. */
  protected readonly auth = inject(AuthService);

  readonly circonscription = input.required<CirconscriptionProps>();
  readonly closed = output<void>();
  /** Controverse créée côté API ; le parent met à jour ses données. */
  readonly controverseAdded = output<Controverse>();

  protected readonly adding = signal(false);
  protected readonly proposed = signal(false);

  protected onProposed(): void {
    this.proposed.set(true);
    this.adding.set(false);
  }

  protected onAdded(created: Controverse): void {
    this.controverseAdded.emit(created);
    this.adding.set(false);
  }
}
