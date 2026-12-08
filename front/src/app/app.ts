import { Component } from '@angular/core';
import { HeaderComponent } from './header/header';
import { MapComponent } from './map/map';

@Component({
  imports: [HeaderComponent, MapComponent],
  selector: 'app-root',
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App {}
