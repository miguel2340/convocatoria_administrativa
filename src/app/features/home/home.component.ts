import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { AuthStore } from '../../core/auth/auth.store';
import { AuthService } from '../../core/auth/auth.service';
import { Router } from '@angular/router';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './home.component.html',
  styleUrl: './home.component.scss'
})
export class HomeComponent {
  private store = inject(AuthStore);
  private auth = inject(AuthService);
  private router = inject(Router);

  user = this.store.user;

  logout(): void {
    this.auth.logout().subscribe({
      complete: () => {
        this.store.clear();
        this.router.navigateByUrl('/login');
      }
    });
  }
}
