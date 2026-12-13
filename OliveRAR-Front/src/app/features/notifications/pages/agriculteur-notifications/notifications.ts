import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AuthService, User } from '../../../../core/auth/auth.service';
import { SidebarComponent } from '../../../../shared/components/sidebar/sidebar';
import { VergerIssueService } from '../../../vergers/services/verger-issue.service';
import { VergerIssue } from '../../../vergers/models/verger-issue.model';

interface NotificationViewModel {
  title: string;
  description: string;
  date: string;
  status: string;
}

@Component({
  selector: 'app-notifications',
  standalone: true,
  imports: [CommonModule, SidebarComponent],
  templateUrl: './notifications.html'
})
export class NotificationsComponent implements OnInit {
  notifications: NotificationViewModel[] = [];
  loading = true;
  error = '';
  user: User | null = null;

  constructor(
    private readonly vergerIssueService: VergerIssueService,
    private readonly authService: AuthService
  ) {}

  ngOnInit(): void {
    this.user = this.authService.getConnectedUser();
    this.loadNotifications();
  }

  loadNotifications(): void {
    this.vergerIssueService.getMine().subscribe({
      next: (issues: VergerIssue[]) => {
        this.notifications = issues.map((issue) => ({
          title: issue.type || 'Signalement',
          description: issue.description,
          date: issue.dateSignalement || '',
          status: issue.statut
        }));
        this.loading = false;
      },
      error: () => {
        this.error = 'Erreur de chargement des signalements.';
        this.loading = false;
      }
    });
  }
}
