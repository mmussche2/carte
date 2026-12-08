import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../auth';

@Component({
  selector: 'app-login',
  imports: [FormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './login.html',
  styleUrl: './login.css',
})
export class LoginComponent {
  protected readonly auth = inject(AuthService);
  protected username = '';
  protected password = '';
  protected readonly busy = signal(false);
  protected readonly error = signal('');

  protected submit(): void {
    this.busy.set(true);
    this.error.set('');
    this.auth.login(this.username, this.password).subscribe({
      next: () => {
        this.password = '';
        this.busy.set(false);
      },
      error: (e) => {
        this.error.set(e.status === 401 ? $localize`:@@login.erreur.identifiants:Identifiants invalides` : $localize`:@@login.erreur.serveur:Serveur injoignable`);
        this.busy.set(false);
      },
    });
  }
}
