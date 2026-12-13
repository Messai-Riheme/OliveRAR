import { Injectable } from '@angular/core';
import { MenuItem } from '../models/menu-item.model';

@Injectable({
  providedIn: 'root'
})
export class SidebarService {
  private readonly menuConfigs: Record<string, MenuItem[]> = {
    RESPONSABLE_COOPERATIVE: [
      { link: '/responsable/dashboard', label: 'Tableau de bord', icon: 'dashboard' },
      { link: '/responsable/vergers', label: 'Vergers', icon: 'map' },
      { link: '/responsable/notifications', label: 'Notifications', icon: 'notifications' },
      { link: '/responsable/users', label: 'Utilisateurs', icon: 'group' },
      { link: '/responsable/collectes', label: 'Mes collectes', icon: 'event' },
      { link: '/responsable/tournees', label: 'Tournees', icon: 'route' },
      { link: '/responsable/tournees/calendrier', label: 'Calendrier Tournees', icon: 'calendar_month' },
      { link: '/responsable/types-ressources', label: 'Types de ressources', icon: 'category' },
      { link: '/responsable/unites', label: 'Unites logistiques', icon: 'precision_manufacturing' },
      { link: '/responsable/activites', label: "Journal d'activite", icon: 'history_edu' },
      { link: '/responsable/profile', label: 'Mon profil', icon: 'person' }
    ],
    AGRICULTEUR: [
      { link: '/agriculteur/vergers', label: 'Mes Vergers', icon: 'forest' },
      { link: '/agriculteur/signalements', label: 'Signalements', icon: 'warning' },
      { link: '/agriculteur/notifications', label: 'Notifications', icon: 'notifications' },
      { link: '/agriculteur/communaute', label: 'Communaute', icon: 'groups' },
      { link: '/agriculteur/activites', label: 'Mes activites', icon: 'history_edu' },
      { link: '/agriculteur/profile', label: 'Mon Profil', icon: 'person' }
    ],
    RESPONSABLE_LOGISTIQUE: [
      { link: '/responsable-logistique/types-ressources', label: 'Types de ressources', icon: 'category' },
      { link: '/responsable-logistique/unites', label: 'Unites', icon: 'precision_manufacturing' },
      { link: '/responsable-logistique/collectes', label: 'Collectes', icon: 'event' },
      { link: '/responsable-logistique/tournees', label: 'Tournees', icon: 'route' },
      { link: '/responsable-logistique/calendrier', label: 'Calendrier logistique', icon: 'calendar_month' },
      { link: '/responsable-logistique/activites', label: 'Mes activites', icon: 'history_edu' },
      { link: '/responsable-logistique/profile', label: 'Mon Profil', icon: 'person' }
    ],
    RESPONSABLE_CHEF_RECOLTE: [
      { link: '/chef-recolte/tours', label: 'Mes Collectes', icon: 'event' },
      { link: '/chef-recolte/tournees', label: 'Tournées', icon: 'route' },
      { link: '/chef-recolte/activites', label: 'Mes activites', icon: 'history_edu' },
      { link: '/chef-recolte/profile', label: 'Mon Profil', icon: 'person' }
    ],
    OUVRIER: [
      { link: '/ouvrier/profile', label: 'Mon Profil', icon: 'person' }
    ]
  };

  getMenuItems(role: string): MenuItem[] {
    return this.menuConfigs[role] || [];
  }
}
