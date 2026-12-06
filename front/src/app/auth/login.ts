import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuthService } from './auth';

@Component({
  selector: 'app-login',
  imports: [FormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    @if (auth.isLoggedIn()) {
      <span>Connecté : <strong>{{ auth.username() }}</strong></span>
      <button type="button" (click)="auth.logout()">Déconnexion</button>
    } @else {
      <form (ngSubmit)="submit()">
        <input name="username" placeholder="Identifiant" autocomplete="username" [(ngModel)]="username" required />
        <input
          name="password"
          type="password"
          placeholder="Mot de passe"
          autocomplete="current-password"
          [(ngModel)]="password"
          required
        />
        <button type="submit" [disabled]="busy()">Connexion</button>
      </form>
      @if (error()) {
        <span class="error" role="alert">{{ error() }}</span>
      }
    }
  `,
  styles: `
    :host {
      position: absolute;
      top: 12px;
      right: 12px;
      z-index: 2;
      display: flex;
      flex-direction: column;
      gap: 6px;
      align-items: flex-end;
      padding: 10px 14px;
      background: rgba(255, 255, 255, 0.92);
      border-radius: 8px;
      box-shadow: 0 2px 8px rgba(0, 0, 0, 0.25);
      font: 14px system-ui, sans-serif;
    }
    form {
      display: flex;
      gap: 6px;
    }
    input {
      padding: 4px 6px;
      width: 110px;
    }
    button {
      padding: 4px 10px;
      cursor: pointer;
    }
    .error {
      color: #b71c1c;
    }
  `,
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
        this.error.set(e.status === 401 ? 'Identifiants invalides' : 'Serveur injoignable');
        this.busy.set(false);
      },
    });
  }
}
