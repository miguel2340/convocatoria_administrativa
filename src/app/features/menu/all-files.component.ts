import { CommonModule } from "@angular/common";
import { Component, Input, OnInit, inject, signal } from "@angular/core";
import { FormBuilder, ReactiveFormsModule, Validators } from "@angular/forms";
import { HttpClient } from "@angular/common/http";
import { environment } from "../../../environments/environment";
import { AuthStore } from "../../core/auth/auth.store";
import { Router } from "@angular/router";
import { JuridicoEvalComponent } from "./juridico-eval.component";
import { TecnicoEvalComponent } from "./tecnico-eval.component";
import { FinancieroEvalComponent } from "./financiero-eval.component";

interface FileEntry {
  name: string;
  sizeBytes: number;
  modified: string;
  downloadId: string;
}

@Component({
  selector: "app-all-files",
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, JuridicoEvalComponent, TecnicoEvalComponent, FinancieroEvalComponent],
  templateUrl: "./all-files.component.html",
  styleUrl: "./all-files.component.scss",
})
export class AllFilesComponent implements OnInit {
  @Input() mode: "full" | "browse" = "full"; // full = pendientes + calificar; browse = solo buscadores/listas

  private fb = inject(FormBuilder);
  private http = inject(HttpClient);
  private store = inject(AuthStore);
  private router = inject(Router);

  formSoportes = this.fb.nonNullable.group({ nit: ["", Validators.required] });
  formSubsanacion = this.fb.nonNullable.group({ nit: ["", Validators.required] });

  soportes = signal<FileEntry[]>([]);
  subsanacion = signal<FileEntry[]>([]);
  loadingSoportes = signal(false);
  loadingSubsanacion = signal(false);
  autorizados = signal<string[]>([]);
  selectedNit = signal<string>("");
  selectedEval = signal<"juridico" | "tecnico" | "financiero" | null>(null);

  get role(): "admin" | "juridico" | "tecnico" | "financiero" | "any" {
    const cargo = (this.store.user()?.cargo || "").toLowerCase().normalize("NFD").replace(/[\u0300-\u036f]/g, "");
    if (cargo.startsWith("admin")) return "admin";
    if (cargo.includes("juridico")) return "juridico";
    if (cargo.includes("tecnico")) return "tecnico";
    if (cargo.includes("financiero")) return "financiero";
    return "any";
  }

  get allowedEvals(): ("juridico" | "tecnico" | "financiero")[] {
    if (this.role === "admin") return ["juridico", "tecnico", "financiero"];
    if (this.role === "juridico") return ["juridico"];
    if (this.role === "tecnico") return ["tecnico"];
    if (this.role === "financiero") return ["financiero"];
    return [];
  }

  ngOnInit(): void {
    const token = this.ensureToken();
    if (!token) return;

    if (this.mode === "full") {
      this.http
        .get<string[]>(`${environment.apiUrl}/files/authorized-nits`, {
          headers: { Authorization: `Bearer ${token}` },
        })
        .subscribe({
          next: (list) => {
            this.autorizados.set(list);
          },
          error: () => console.warn("No se pudo obtener la lista de NITs autorizados"),
        });
    }
  }

  usarNit(nit: string, area: "soportes" | "subsanacion") {
    const form = area === "soportes" ? this.formSoportes : this.formSubsanacion;
    form.patchValue({ nit });
    this.selectedNit.set(nit);
    // si el rol no permite el eval previamente seleccionado, cámbialo al primero permitido
    const current = this.selectedEval();
    const allowed = this.allowedEvals;
    if (!current || !allowed.includes(current)) {
      this.selectedEval.set(allowed[0] ?? null);
    }
    this.buscar(area);
  }

  buscar(area: "soportes" | "subsanacion") {
    const token = this.ensureToken();
    if (!token) return;
    const form = area === "soportes" ? this.formSoportes : this.formSubsanacion;
    if (form.invalid) {
      form.markAllAsTouched();
      return;
    }
    const nit = form.getRawValue().nit.trim();
    if (!nit) return;
    this.selectedNit.set(nit);
    this.selectedEval.set(null);

    const state = area === "soportes" ? this.loadingSoportes : this.loadingSubsanacion;
    state.set(true);
    this.http
      .get<FileEntry[]>(`${environment.apiUrl}/files/search`, {
        params: { type: area, nit },
        headers: { Authorization: `Bearer ${token}` },
      })
      .subscribe({
        next: (data) => (area === "soportes" ? this.soportes.set(data) : this.subsanacion.set(data)),
        error: () => alert("No se pudieron cargar los archivos"),
        complete: () => state.set(false),
      });
  }

  descargar(entry: FileEntry, area: "soportes" | "subsanacion") {
    const token = this.ensureToken();
    if (!token) return;
    const nit = area === "soportes" ? this.formSoportes.getRawValue().nit : this.formSubsanacion.getRawValue().nit;
    this.http
      .get(`${environment.apiUrl}/files/download`, {
        params: { id: entry.downloadId, type: area, nit },
        headers: { Authorization: `Bearer ${token}` },
        responseType: "blob",
      })
      .subscribe({
        next: (blob) => this.saveBlob(blob, entry.name),
        error: () => alert("No se pudo descargar el archivo"),
      });
  }

  seleccionarEvaluacion(tipo: "juridico" | "tecnico" | "financiero") {
    if (!this.selectedNit()) {
      alert("Selecciona un NIT primero");
      return;
    }
    if (!this.allowedEvals.includes(tipo)) {
      alert("No tienes permiso para acceder a esta calificación.");
      return;
    }
    this.selectedEval.set(tipo);
  }

  private ensureToken(): string | null {
    const token = this.store.accessToken();
    if (!token) {
      this.router.navigateByUrl("/login");
      return null;
    }
    return token;
  }

  private saveBlob(blob: Blob, filename: string) {
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    window.URL.revokeObjectURL(url);
  }
}
