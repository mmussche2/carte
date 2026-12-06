import { Component } from '@angular/core';
import { LoginComponent } from './auth/login/login';
import { MapComponent } from './map/map';

@Component({
  imports: [MapComponent, LoginComponent],
  selector: 'app-root',
  template: '<app-map /><app-login />',
  styles: ':host { display: block; height: 100vh; position: relative; }',
})
export class App {}
