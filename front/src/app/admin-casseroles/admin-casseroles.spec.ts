import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { API_URL } from '../api';
import { ControverseAdmin } from '../models';
import { AdminCasserolesComponent } from './admin-casseroles';

const URL = `${API_URL}/admin/controverses`;

function proposition(id: number, origine = 'utilisateur'): ControverseAdmin {
  return {
    id,
    deputeId: 'PA1',
    deputeNom: 'Jeanne Martin',
    date: '2026-07-07',
    type: 'condamnation',
    statut: 'allégation de presse',
    resume: 'Résumé ' + id,
    sources: ['https://exemple.fr/' + id],
    publiee: false,
    origine,
  };
}

describe('AdminCasserolesComponent', () => {
  let fixture: ComponentFixture<AdminCasserolesComponent>;
  let http: HttpTestingController;
  let el: HTMLElement;

  const buttons = (label: string) =>
    Array.from(el.querySelectorAll<HTMLButtonElement>('.proposition button')).filter((b) =>
      b.textContent?.includes(label),
    );

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AdminCasserolesComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(AdminCasserolesComponent);
    el = fixture.nativeElement;
    fixture.detectChanges();
  });

  function charger(list: ControverseAdmin[]): void {
    const req = http.expectOne((r) => r.url === URL);
    expect(req.request.params.get('publiee')).toBe('false');
    req.flush(list);
    fixture.detectChanges();
  }

  it('liste les propositions en attente', () => {
    charger([proposition(1), proposition(2, 'auto')]);
    expect(el.querySelectorAll('.proposition').length).toBe(2);
    expect(el.textContent).toContain('Résumé 2');
  });

  it('indique quand il n\'y a rien à valider', () => {
    charger([]);
    expect(el.textContent).toContain('Aucune casserole en attente');
  });

  it('valide (PATCH), retire la ligne et émet validated', () => {
    const validated: ControverseAdmin[] = [];
    fixture.componentInstance.validated.subscribe((c) => validated.push(c));
    charger([proposition(1), proposition(2)]);

    buttons('Valider')[0].click();
    const req = http.expectOne(`${URL}/1`);
    expect(req.request.method).toBe('PATCH');
    req.flush(null, { status: 204, statusText: 'No Content' });
    fixture.detectChanges();

    expect(el.querySelectorAll('.proposition').length).toBe(1);
    expect(validated.map((c) => c.id)).toEqual([1]);
  });

  it('refuse (DELETE) et retire la ligne sans émettre validated', () => {
    const validated: ControverseAdmin[] = [];
    fixture.componentInstance.validated.subscribe((c) => validated.push(c));
    charger([proposition(1)]);

    buttons('Refuser')[0].click();
    const req = http.expectOne(`${URL}/1`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null, { status: 204, statusText: 'No Content' });
    fixture.detectChanges();

    expect(el.querySelectorAll('.proposition').length).toBe(0);
    expect(validated).toEqual([]);
  });

  it('garde la ligne et affiche une erreur si l\'action échoue', () => {
    charger([proposition(1)]);
    buttons('Valider')[0].click();
    http.expectOne(`${URL}/1`).flush(null, { status: 500, statusText: 'Server Error' });
    fixture.detectChanges();
    expect(el.querySelectorAll('.proposition').length).toBe(1);
    expect(el.querySelector('[role="alert"]')?.textContent).toContain('a échoué');
  });
});
