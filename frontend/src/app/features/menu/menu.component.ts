import { CommonModule } from "@angular/common";
import { Component, computed, effect, inject, signal } from "@angular/core";
import { Router } from "@angular/router";
import { AuthStore } from "../../core/auth/auth.store";
import { ReportUpdatesComponent } from "./report-updates.component";
import { ReportRegistrationsComponent } from "./report-registrations.component";
import { EvaluationComponent } from "./evaluation.component";
import { AllFilesComponent } from "./all-files.component";
import { ChangeNitComponent } from "./change-nit.component";

type MenuItem = {
  label: string;
  icon: string; // HTML entity string
  action: string;
  roles: Array<"admin" | "analista" | "any">;
};

@Component({
  selector: "app-menu",
  standalone: true,
  imports: [CommonModule, ReportUpdatesComponent, ReportRegistrationsComponent, EvaluationComponent, AllFilesComponent, ChangeNitComponent],
  templateUrl: "./menu.component.html",
  styleUrl: "./menu.component.scss",
})
export class MenuComponent {
  private store = inject(AuthStore);
  private router = inject(Router);

  user = this.store.user;
  selected = signal<string | null>(null);

  allItems: MenuItem[] = [
    { label: "Reporte de actualizaciones", icon: "&#128221;", action: "reporte_actualizacion", roles: ["admin"] },
    { label: "Reporte nuevo inscrito", icon: "&#127381;", action: "reporte_nuevo", roles: ["admin"] },
    { label: "Consultar evaluación", icon: "&#128270;", action: "consulta_evaluacion", roles: ["admin"] },
    { label: "Ver TODOS los archivos", icon: "&#128194;", action: "menu_archivos", roles: ["admin"] },
    { label: "Cambiar clave de NIT", icon: "&#128273;", action: "cambiar_clave", roles: ["admin"] },
    { label: "Archivos territoriales", icon: "&#128450;", action: "archivos_territoriales", roles: ["analista"] },
    { label: "Ver archivos", icon: "&#128193;", action: "ver_archivos", roles: ["any"] },
  ];

  items = computed(() => {
    const raw = (this.user()?.cargo || "").toLowerCase();
    const cargo = this.normalizeRole(raw);
    return this.allItems.filter((item) => {
      if (item.roles.includes("any")) return true;
      return item.roles.includes(cargo as any);
    });
  });

  constructor() {
    effect(() => {
      const options = this.items();
      const current = this.selected();
      if (!current || !options.some((o) => o.action === current)) {
        this.selected.set(options[0]?.action ?? null);
      }
    });
  }

  private normalizeRole(value: string): "admin" | "analista" | "any" {
    const norm = value
      .normalize("NFD")
      .replace(/[\u0300-\u036f]/g, "")
      .toLowerCase()
      .trim();
    if (norm.startsWith("admin")) return "admin";
    if (norm.includes("analista")) return "analista";
    return "any";
  }

  logout(): void {
    this.router.navigateByUrl("/login");
    this.store.clear();
  }

  select(item: MenuItem) {
    this.selected.set(item.action);
  }
}
