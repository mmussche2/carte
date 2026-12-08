import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { API_URL } from '../api';
import { ControverseFormComponent } from './controverse-form';

describe('ControverseFormComponent', () => {
  let fixture: ComponentFixture<ControverseFormComponent>;
  let http: HttpTestingController;
  let el: HTMLElement;

  const submitBtn = () => el.querySelector<HTMLButtonElement>('button[type="submit"]')!;
  const cancelBtn = () => el.querySelector<HTMLButtonElement>('button[type="button"]')!;

  function fill(name: string, value: string): void {
    const input = el.querySelector<HTMLInputElement>(`[formControlName="${name}"]`)!;
    input.value = value;
    input.dispatchEvent(new Event('input'));
    fixture.detectChanges();
  }

  function fillAll(): void {
    fill('date', '2026-07-07');
    fill('type', 'condamnation');
    fill('statut', 'condamnation en appel');
    fill('resume', 'Résumé.');
    fill('sources', 'https://exemple.fr/a\nhttps://exemple.fr/b');
  }

  async function setup(admin: boolean): Promise<void> {
    if (admin) {
      sessionStorage.setItem(
        'carte.session',
        JSON.stringify({ token: 't', username: 'admin', expiresAt: Date.now() + 3_600_000 }),
      );
    } else {
      sessionStorage.removeItem('carte.session');
    }
    await TestBed.configureTestingModule({
      imports: [ControverseFormComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(ControverseFormComponent);
    fixture.componentRef.setInput('deputeId', 'PA1');
    fixture.detectChanges();
    el = fixture.nativeElement;
  }

  beforeEach(() => setup(true));
  afterEach(() => sessionStorage.removeItem('carte.session'));

  describe('visiteur non connecté', () => {
    beforeEach(() => {
      TestBed.resetTestingModule();
      return setup(false);
    });

    it('propose la casserole (non vérifiée) via l\'endpoint de proposition', () => {
      let proposed = 0;
      let created = 0;
      fixture.componentInstance.proposed.subscribe(() => proposed++);
      fixture.componentInstance.added.subscribe(() => created++);
      expect(submitBtn().textContent).toContain('Proposer');
      expect(el.textContent).toContain('vérifiée par un administrateur');
      fillAll();
      submitBtn().click();

      const req = http.expectOne(`${API_URL}/deputes/PA1/controverses/propositions`);
      expect(req.request.method).toBe('POST');
      req.flush(null, { status: 202, statusText: 'Accepted' });
      expect(proposed).toBe(1);
      expect(created).toBe(0);
    });

    it('affiche une erreur si la limite de propositions est atteinte (429)', () => {
      fillAll();
      submitBtn().click();
      http
        .expectOne(`${API_URL}/deputes/PA1/controverses/propositions`)
        .flush(null, { status: 429, statusText: 'Too Many Requests' });
      fixture.detectChanges();
      expect(el.querySelector('[role="alert"]')?.textContent).toContain('Trop de propositions');
    });
  });

  it('marque les champs obligatoires d\'un astérisque (classe required)', () => {
    expect(el.querySelectorAll('.label.required').length).toBe(5);
  });

  it('désactive "Ajouter" tant que tous les champs obligatoires ne sont pas valués', () => {
    expect(submitBtn().disabled).toBe(true);
    fill('date', '2026-07-07');
    fill('type', 'condamnation');
    fill('statut', 'x');
    fill('resume', 'y');
    expect(submitBtn().disabled).toBe(true); // sources manquantes
    fill('sources', 'pas-une-url');
    expect(submitBtn().disabled).toBe(true);
    fill('sources', 'https://exemple.fr/a');
    expect(submitBtn().disabled).toBe(false);
  });

  it('refuse une date vide ou invalide', () => {
    fillAll();
    fill('date', 'pas-une-date');
    expect(submitBtn().disabled).toBe(true);
  });

  it('appelle l\'API puis émet la controverse créée', () => {
    const created: unknown[] = [];
    fixture.componentInstance.added.subscribe((c) => created.push(c));
    fillAll();
    submitBtn().click();

    const req = http.expectOne(`${API_URL}/deputes/PA1/controverses`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body.sources).toEqual(['https://exemple.fr/a', 'https://exemple.fr/b']);
    const reponse = { date: '2026-07-07', type: 'condamnation', statut: 's', resume: 'r', sources: ['https://exemple.fr/a'] };
    req.flush(reponse);
    expect(created).toEqual([reponse]);
  });

  it('affiche une erreur et reste ouvert si l\'API refuse (401)', () => {
    const created: unknown[] = [];
    fixture.componentInstance.added.subscribe((c) => created.push(c));
    fillAll();
    submitBtn().click();
    http.expectOne(`${API_URL}/deputes/PA1/controverses`).flush(null, { status: 401, statusText: 'Unauthorized' });
    fixture.detectChanges();
    expect(created).toEqual([]);
    expect(el.querySelector('[role="alert"]')?.textContent).toContain('Session expirée');
  });

  it('"Annuler" émet cancelled sans appeler l\'API', () => {
    let cancelled = 0;
    fixture.componentInstance.cancelled.subscribe(() => cancelled++);
    cancelBtn().click();
    expect(cancelled).toBe(1);
    http.expectNone(`${API_URL}/deputes/PA1/controverses`);
  });

  it('utilise des classes distinctes pour primary et secondary', () => {
    expect(submitBtn().classList.contains('btn-primary')).toBe(true);
    expect(cancelBtn().classList.contains('btn-secondary')).toBe(true);
  });
});
