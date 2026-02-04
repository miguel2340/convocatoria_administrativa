import { CommonModule } from "@angular/common";
import { Component, inject } from "@angular/core";
import { FormBuilder, ReactiveFormsModule } from "@angular/forms";
import { HttpClient } from "@angular/common/http";
import { environment } from "../../../environments/environment";
import { AuthStore } from "../../core/auth/auth.store";
import { Router } from "@angular/router";

type SummaryRow = {
  nit: string;
  juridico: number;
  tecnico: number;
  financiero: number;
  estado: string;
};

type DetailRow = {
  tipoCalificacion: string;
  numero: number;
  documentoRevisar: string;
  descripcion: string;
  resultado: string;
  observacion: string;
  fechaEvaluacion: string;
};

@Component({
  selector: "app-evaluation",
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: "./evaluation.component.html",
  styleUrl: "./evaluation.component.scss",
})
export class EvaluationComponent {
  private fb = inject(FormBuilder);
  private http = inject(HttpClient);
  private store = inject(AuthStore);
  private router = inject(Router);

  summaryForm = this.fb.nonNullable.group({
    nit: [""],
    estado: [""],
  });

  detailForm = this.fb.nonNullable.group({
    nit: [""],
  });

  summary: SummaryRow[] = [];
  detail: DetailRow[] = [];
  loadingSummary = false;
  loadingDetail = false;

  loadSummary(): void {
    const token = this.ensureAuth();
    if (!token) return;

    const { nit, estado } = this.summaryForm.getRawValue();
    const params: any = {};
    if (nit) params.search = nit;
    if (estado) params.estado = estado;

    this.loadingSummary = true;
    this.http
      .get<SummaryRow[]>(`${environment.apiUrl}/evaluation/summary`, {
        params,
        headers: { Authorization: `Bearer ${token}` },
      })
      .subscribe({
        next: (rows) => (this.summary = rows),
        error: () => alert("No se pudo obtener la información"),
        complete: () => (this.loadingSummary = false),
      });
  }

  loadDetail(): void {
    const token = this.ensureAuth();
    if (!token) return;
    const { nit } = this.detailForm.getRawValue();
    if (!nit.trim()) {
      alert("Ingresa un NIT para consultar el detalle");
      return;
    }
    this.loadingDetail = true;
    this.http
      .get<DetailRow[]>(`${environment.apiUrl}/evaluation/detail`, {
        params: { nit },
        headers: { Authorization: `Bearer ${token}` },
      })
      .subscribe({
        next: (rows) => (this.detail = rows),
        error: () => alert("No se pudo obtener el detalle"),
        complete: () => (this.loadingDetail = false),
      });
  }

  private ensureAuth(): string | null {
    const token = this.store.accessToken();
    if (!token) {
      this.router.navigateByUrl("/login");
      return null;
    }
    return token;
  }
}
