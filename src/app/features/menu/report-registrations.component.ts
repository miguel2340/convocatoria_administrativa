import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpClient } from '@angular/common/http';
import { AuthStore } from '../../core/auth/auth.store';
import { Router } from '@angular/router';
import { environment } from '../../../environments/environment';

@Component({
  selector: 'app-report-registrations',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './report-registrations.component.html',
  styleUrl: './report-registrations.component.scss'
})
export class ReportRegistrationsComponent {
  private fb = inject(FormBuilder);
  private http = inject(HttpClient);
  private store = inject(AuthStore);
  private router = inject(Router);

  form = this.fb.nonNullable.group({
    start: [this.today(1), Validators.required],
    end: [this.today(0), Validators.required]
  });

  private get url(): string {
    const { start, end } = this.form.getRawValue();
    return `${environment.apiUrl}/reports/registrations?start=${start}&end=${end}`;
  }

  download(): void {
    const token = this.store.accessToken();
    if (!token) {
      this.router.navigateByUrl('/login');
      return;
    }
    this.http
      .get(this.url, {
        responseType: 'blob',
        headers: { Authorization: `Bearer ${token}` }
      })
      .subscribe({
        next: (blob) => this.saveBlob(blob, 'evento_registro.csv'),
        error: () => alert('No se pudo descargar el reporte')
      });
  }

  private saveBlob(blob: Blob, filename: string) {
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    window.URL.revokeObjectURL(url);
  }

  private today(offset: number): string {
    const d = new Date();
    d.setDate(d.getDate() - offset);
    return d.toISOString().slice(0, 10);
  }
}
