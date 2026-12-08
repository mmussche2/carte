import { ChangeDetectionStrategy, Component, inject, output, signal } from '@angular/core';
import { AdminCasserolesComponent } from '../admin-casseroles/admin-casseroles';
import { AuthService } from '../auth/auth';
import { LoginComponent } from '../auth/login/login';

/** Menu en haut de page : titre, accès admin aux casseroles proposées (si connecté) et connexion. */
@Component({
  selector: 'app-header',
  imports: [LoginComponent, AdminCasserolesComponent],
  templateUrl: './header.html',
  styleUrl: './header.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class HeaderComponent {
  protected readonly auth = inject(AuthService);
  /** Une casserole proposée vient d'être publiée : la carte doit se recharger. */
  readonly casseroleValidee = output<void>();
  protected readonly reviewing = signal(false);
}
