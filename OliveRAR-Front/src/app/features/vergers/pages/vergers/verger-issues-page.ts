import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { SidebarComponent } from '../../../../shared/components/sidebar/sidebar';
import { VergerIssuesComponent } from '../vergers/verger-issues/verger-issues';
import { AuthService, User } from '../../../../core/auth/auth.service';

@Component({
  selector: 'app-verger-issues-page',
  standalone: true,
  imports: [CommonModule, SidebarComponent, VergerIssuesComponent],
  template: `
    <div class="flex min-h-screen bg-[#FDFCFB]">
      <!-- Sidebar -->
      <app-sidebar class="shrink-0"></app-sidebar>

      <!-- Main Content -->
      <main class="flex-1 p-4 lg:p-8 overflow-y-auto">
        <div class="max-w-7xl mx-auto">
          <!-- Header Area -->
          <header class="mb-8 flex flex-col md:flex-row md:items-center justify-between gap-4">
            <div>
              <h1 class="text-3xl font-extrabold text-earth-text tracking-tight">
                Gestion des <span class="text-harvest-600">Incidents</span>
              </h1>
              <p class="mt-2 text-earth-muted font-medium flex items-center gap-2">
                <span class="w-2 h-2 rounded-full bg-harvest-500 animate-pulse"></span>
                Suivi centralisé et résolution des problèmes sur vos vergers.
              </p>
            </div>
          </header>

          <!-- Content Block -->
          <div class="bg-white/40 backdrop-blur-md rounded-[2.5rem] border border-white/60 shadow-xl shadow-earth-900/5 p-1">
             <app-verger-issues [user]="user"></app-verger-issues>
          </div>
        </div>
      </main>
    </div>
  `,
  styles: [`
    :host { display: block; }
    main {
      background-image: 
        radial-gradient(at 0% 0%, hsla(28,100%,98%,1) 0, transparent 50%),
        radial-gradient(at 50% 100%, hsla(35,100%,97%,1) 0, transparent 50%);
    }
  `]
})
export class VergerIssuesPageComponent implements OnInit {
  user: User | null = null;

  constructor(private authService: AuthService) {}

  ngOnInit() {
    this.user = this.authService.getConnectedUser();
  }
}
