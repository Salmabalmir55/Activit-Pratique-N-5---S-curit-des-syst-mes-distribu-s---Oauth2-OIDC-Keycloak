import {Component, OnInit} from '@angular/core';
import {KeycloakService} from 'keycloak-angular';

@Component({
  selector: 'app-root',
  templateUrl: './app.component.html',
  standalone: false,
  styleUrl: './app.component.css'
})
export class AppComponent implements OnInit {
  title = 'ecom-app-angular';
  /** Nom de l'utilisateur connecté, lu dans le jeton (sans appel supplémentaire au serveur). */
  public username?: string;

  constructor(public keycloakService: KeycloakService) {
  }

  ngOnInit() {
    if (this.keycloakService.isLoggedIn()) {
      this.username = this.keycloakService.getKeycloakInstance().tokenParsed?.['preferred_username'];
    }
  }

  async handleLogin() {
    await this.keycloakService.login({
      redirectUri: window.location.origin + '/'
    });
  }

  handleLogout() {
    this.keycloakService.logout(window.location.origin + '/');
  }
}
