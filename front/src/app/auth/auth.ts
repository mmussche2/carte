import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';
import { API_URL } from '../api';

interface TokenResponse {
  token: string;
  type: string;
  expiresIn: number;
}

interface Session {
  token: string;
  username: string;
  expiresAt: number;
}

const STORAGE_KEY = 'carte.session';

/** Connexion admin : conserve le JWT (sessionStorage) tant qu'il n'a pas expiré. */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly session = signal<Session | null>(this.restore());

  readonly token = computed(() => this.session()?.token ?? null);
  readonly username = computed(() => this.session()?.username ?? null);
  readonly isLoggedIn = computed(() => this.session() !== null);

  login(username: string, password: string): Observable<TokenResponse> {
    return this.http.post<TokenResponse>(`${API_URL}/auth/login`, { username, password }).pipe(
      tap((r) => {
        const s: Session = { token: r.token, username, expiresAt: Date.now() + r.expiresIn * 1000 };
        this.session.set(s);
        this.store(s);
      }),
    );
  }

  logout(): void {
    this.session.set(null);
    this.store(null);
  }

  private restore(): Session | null {
    try {
      const raw = sessionStorage.getItem(STORAGE_KEY);
      const s = raw ? (JSON.parse(raw) as Session) : null;
      return s && s.expiresAt > Date.now() ? s : null;
    } catch {
      return null;
    }
  }

  private store(s: Session | null): void {
    try {
      if (s) sessionStorage.setItem(STORAGE_KEY, JSON.stringify(s));
      else sessionStorage.removeItem(STORAGE_KEY);
    } catch {
      // stockage indisponible : la session reste en mémoire
    }
  }
}
