import { Component } from '@angular/core';

@Component({
  selector: 'app-root',
  template: `
    <app-header></app-header>
    <main class="container" style="padding: 1rem 0 2rem;">
      <router-outlet></router-outlet>
    </main>
  `
})
export class AppComponent {}
