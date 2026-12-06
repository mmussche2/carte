import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { API_URL } from '../api';
import { AuthService } from './auth';
import { authInterceptor } from './auth.interceptor';

describe('Auth', () => {
  let auth: AuthService;
  let http: HttpClient;
  let ctrl: HttpTestingController;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({
      providers: [provideHttpClient(withInterceptors([authInterceptor])), provideHttpClientTesting()],
    });
    auth = TestBed.inject(AuthService);
    http = TestBed.inject(HttpClient);
    ctrl = TestBed.inject(HttpTestingController);
  });

  function login() {
    auth.login('admin', 'pwd').subscribe();
    const req = ctrl.expectOne(`${API_URL}/auth/login`);
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({ token: 'jwt-123', type: 'Bearer', expiresIn: 3600 });
  }

  it('stocke le token après login', () => {
    login();
    expect(auth.isLoggedIn()).toBe(true);
    expect(auth.token()).toBe('jwt-123');
    expect(auth.username()).toBe('admin');
  });

  it('ajoute le Bearer aux appels de l API', () => {
    login();
    http.post(`${API_URL}/controverses`, {}).subscribe();
    const req = ctrl.expectOne(`${API_URL}/controverses`);
    expect(req.request.headers.get('Authorization')).toBe('Bearer jwt-123');
    req.flush({});
  });

  it('n ajoute pas le Bearer aux autres domaines', () => {
    login();
    http.get('https://tile.openstreetmap.org/0/0/0.png').subscribe();
    const req = ctrl.expectOne('https://tile.openstreetmap.org/0/0/0.png');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({});
  });

  it('déconnecte sur 401', () => {
    login();
    http.get(`${API_URL}/deputes`).subscribe({ error: () => undefined });
    ctrl.expectOne(`${API_URL}/deputes`).flush({}, { status: 401, statusText: 'Unauthorized' });
    expect(auth.isLoggedIn()).toBe(false);
  });

  it('logout vide la session', () => {
    login();
    auth.logout();
    expect(auth.token()).toBeNull();
    expect(sessionStorage.getItem('carte.session')).toBeNull();
  });
});
