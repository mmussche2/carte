import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HeaderComponent } from './header';

describe('HeaderComponent', () => {
  let current: ComponentFixture<HeaderComponent>;
  const fixtureOf = () => current;

  function create(admin: boolean): HTMLElement {
    if (admin) {
      sessionStorage.setItem(
        'carte.session',
        JSON.stringify({ token: 't', username: 'admin', expiresAt: Date.now() + 3_600_000 }),
      );
    } else {
      sessionStorage.removeItem('carte.session');
    }
    TestBed.configureTestingModule({
      imports: [HeaderComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    current = TestBed.createComponent(HeaderComponent);
    current.detectChanges();
    return current.nativeElement;
  }

  afterEach(() => sessionStorage.removeItem('carte.session'));

  it('n\'affiche pas l\'accès aux propositions à un visiteur', () => {
    const el = create(false);
    expect(el.textContent).not.toContain('Casseroles proposées');
    expect(el.querySelector('app-login form')).toBeTruthy();
  });

  it('affiche l\'accès aux propositions à un admin connecté', () => {
    const el = create(true);
    expect(el.textContent).toContain('Casseroles proposées');
  });

  it('signale la validation d\'une casserole (pour recharger la carte)', () => {
    const el = create(true);
    const fixture = fixtureOf();
    let validations = 0;
    fixture.componentInstance.casseroleValidee.subscribe(() => validations++);
    el.querySelector<HTMLButtonElement>('nav button')!.click();
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne((r) => r.url.endsWith('/admin/controverses')).flush([
      { id: 7, deputeId: 'PA1', deputeNom: 'X', date: '2026', type: 't', statut: 's', resume: 'r', sources: ['https://a.fr'], publiee: false, origine: 'utilisateur' },
    ]);
    fixture.detectChanges();
    el.querySelector<HTMLButtonElement>('.proposition .btn-primary')!.click();
    http.expectOne((r) => r.method === 'PATCH').flush(null, { status: 204, statusText: 'No Content' });
    expect(validations).toBe(1);
  });
});
