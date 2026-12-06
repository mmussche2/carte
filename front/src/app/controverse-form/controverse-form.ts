import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, inject, input, output, signal } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { API_URL } from '../api';
import { Controverse } from '../models';

const URL_PATTERN = /^https?:\/\/\S+$/;

/** Une URL http(s) par ligne, au moins une. */
function sourcesValidator(control: AbstractControl<string>): ValidationErrors | null {
  const urls = parseSources(control.value);
  if (urls.length === 0) return { required: true };
  return urls.every((u) => URL_PATTERN.test(u)) ? null : { url: true };
}

function parseSources(raw: string): string[] {
  return raw
    .split('\n')
    .map((l) => l.trim())
    .filter((l) => l.length > 0);
}

/** Popup de création d'une controverse pour un député (POST /api/deputes/{id}/controverses). */
@Component({
  selector: 'app-controverse-form',
  imports: [ReactiveFormsModule],
  templateUrl: './controverse-form.html',
  styleUrl: './controverse-form.css',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ControverseFormComponent {
  private readonly http = inject(HttpClient);
  private readonly fb = inject(FormBuilder).nonNullable;

  readonly deputeId = input.required<string>();
  readonly deputeNom = input<string>('');
  readonly added = output<Controverse>();
  readonly cancelled = output<void>();

  protected readonly busy = signal(false);
  protected readonly error = signal('');

  protected readonly form = this.fb.group({
    date: ['', [Validators.required, Validators.pattern(/^\d{4}(-\d{2}-\d{2})?$/)]],
    type: ['', [Validators.required, Validators.maxLength(100)]],
    statut: ['', Validators.required],
    resume: ['', Validators.required],
    sources: ['', sourcesValidator],
  });

  protected submit(): void {
    if (this.form.invalid || this.busy()) return;
    const v = this.form.getRawValue();
    const body = {
      date: v.date.trim(),
      type: v.type.trim(),
      statut: v.statut.trim(),
      resume: v.resume.trim(),
      sources: parseSources(v.sources),
    };
    this.busy.set(true);
    this.error.set('');
    this.http.post<Controverse>(`${API_URL}/deputes/${this.deputeId()}/controverses`, body).subscribe({
      next: (created) => {
        this.busy.set(false);
        this.added.emit(created);
      },
      error: (e: HttpErrorResponse) => {
        this.busy.set(false);
        this.error.set(this.message(e));
      },
    });
  }

  protected cancel(): void {
    this.cancelled.emit();
  }

  private message(e: HttpErrorResponse): string {
    switch (e.status) {
      case 401:
      case 403:
        return "Connexion administrateur requise : connectez-vous (en haut à droite) puis réessayez.";
      case 400:
        return 'Données invalides : vérifiez les champs.';
      case 404:
        return 'Député introuvable.';
      default:
        return 'Échec de l’ajout (serveur injoignable ?).';
    }
  }
}
