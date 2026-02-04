import { CommonModule } from "@angular/common";
import { Component, inject } from "@angular/core";
import { FormBuilder, ReactiveFormsModule, Validators } from "@angular/forms";
import { HttpClient } from "@angular/common/http";
import { AuthStore } from "../../core/auth/auth.store";
import { Router } from "@angular/router";
import { environment } from "../../../environments/environment";

@Component({
  selector: "app-change-nit",
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: "./change-nit.component.html",
  styleUrl: "./change-nit.component.scss",
})
export class ChangeNitComponent {
  private fb = inject(FormBuilder);
  private http = inject(HttpClient);
  private store = inject(AuthStore);
  private router = inject(Router);

  step: "search" | "change" = "search";
  foundNit = "";
  loading = false;

  searchForm = this.fb.nonNullable.group({
    nit: ["", [Validators.required, Validators.pattern(/^[0-9]{4,20}$/)]],
  });

  changeForm = this.fb.nonNullable.group({
    nit: [{ value: "", disabled: true }],
    password: ["", [Validators.required, Validators.minLength(4)]],
    confirm: ["", [Validators.required, Validators.minLength(4)]],
  });

  checkNit(): void {
    if (this.searchForm.invalid) {
      this.searchForm.markAllAsTouched();
      return;
    }
    const token = this.ensureToken();
    if (!token) return;

    this.loading = true;
    const nit = this.searchForm.getRawValue().nit;
    this.http
      .get<boolean>(`${environment.apiUrl}/nit/exists`, {
        params: { nit },
        headers: { Authorization: `Bearer ${token}` },
      })
      .subscribe({
        next: (exists) => {
          if (exists) {
            this.foundNit = nit;
            this.changeForm.patchValue({ nit });
            this.step = "change";
          } else {
            alert("NIT no encontrado");
          }
        },
        error: () => alert("No se pudo verificar el NIT"),
        complete: () => (this.loading = false),
      });
  }

  save(): void {
    if (this.changeForm.invalid) {
      this.changeForm.markAllAsTouched();
      return;
    }
    const { password, confirm } = this.changeForm.getRawValue();
    if (password !== confirm) {
      alert("Las claves no coinciden");
      return;
    }
    const token = this.ensureToken();
    if (!token) return;

    this.loading = true;
    this.http
      .post(
        `${environment.apiUrl}/nit/change-password`,
        { nit: this.foundNit, password },
        { headers: { Authorization: `Bearer ${token}` } }
      )
      .subscribe({
        next: () => {
          alert("Clave actualizada correctamente");
          this.step = "search";
          this.searchForm.reset();
          this.changeForm.reset();
          this.foundNit = "";
        },
        error: () => alert("No se pudo actualizar la clave"),
        complete: () => (this.loading = false),
      });
  }

  back(): void {
    this.step = "search";
    this.changeForm.reset();
    this.foundNit = "";
  }

  private ensureToken(): string | null {
    const token = this.store.accessToken();
    if (!token) {
      this.router.navigateByUrl("/login");
      return null;
    }
    return token;
  }
}
