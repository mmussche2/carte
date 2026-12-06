import { ChangeDetectionStrategy, Component, inject, input, output, signal } from '@angular/core';
import { AuthService } from '../auth/auth';
import { ControverseFormComponent } from '../controverse-form/controverse-form';
import { CirconscriptionProps, Controverse } from '../models';

/** Popin de détail d'une circonscription : député, controverses et (si connecté) ajout d'une controverse. */
@Component({
  selector: 'app-circonscription-detail',
  imports: [ControverseFormComponent],
  templateUrl: './circonscription-detail.html',
  styleUrl: './circonscription-detail.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CirconscriptionDetailComponent {
  /** Le seul compte existant est ADMIN : être connecté suffit à pouvoir ajouter une controverse. */
  protected readonly auth = inject(AuthService);

  readonly circonscription = input.required<CirconscriptionProps>();
  readonly closed = output<void>();
  /** Controverse créée côté API ; le parent met à jour ses données. */
  readonly controverseAdded = output<Controverse>();

  protected readonly adding = signal(false);

  protected onAdded(created: Controverse): void {
    this.controverseAdded.emit(created);
    this.adding.set(false);
  }
}
