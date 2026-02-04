import { CommonModule } from "@angular/common";
import { Component, Input, OnChanges, OnInit, SimpleChanges, inject } from "@angular/core";
import { FormBuilder, ReactiveFormsModule, Validators, FormsModule, FormArray, FormGroup } from "@angular/forms";
import { HttpClient } from "@angular/common/http";
import { environment } from "../../../environments/environment";

interface Item {
  id: number;
  numero: number;
  documentoRevisar?: string;
  descripcion: string;
}

interface Calificacion {
  resultado: string | null;
  observacion: string | null;
}

@Component({
  selector: "app-juridico-eval",
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, FormsModule],
  templateUrl: "./juridico-eval.component.html",
  styleUrl: "./juridico-eval.component.scss",
})
export class JuridicoEvalComponent implements OnInit, OnChanges {
  @Input({ required: true }) nit = "";

  items: Item[] = [];
  forms!: FormArray<FormGroup>;
  messages: string[] = [];
  itemLoading: boolean[] = [];
  loading = false;
  messageGlobal: string | null = null;

  private readonly fb = inject(FormBuilder);
  private http = inject(HttpClient);

  constructor() {}

  ngOnInit(): void {
    this.forms = this.fb.nonNullable.array<FormGroup>([]);
    this.loadItems();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes["nit"] && !changes["nit"].firstChange) {
      this.loadItems();
    }
  }

  get formAt(): (index: number) => FormGroup {
    return (index: number) => this.forms.at(index) as FormGroup;
  }

  get anyLoading(): boolean {
    return this.itemLoading.some((x) => x);
  }

  trackById = (_: number, item: Item) => item.id;

  loadItems() {
    if (!this.nit) return;
    this.loading = true;
    this.http.get<Item[]>(`${environment.apiUrl}/juridico/items`).subscribe({
      next: (data) => {
        this.items = [...data].sort((a, b) => (a.numero ?? 0) - (b.numero ?? 0));
        this.buildForms();
        if (data.length > 0) {
          this.loadCalificaciones();
        }
      },
      error: () => {
        this.messageGlobal = "No se pudieron cargar los ítems.";
      },
      complete: () => (this.loading = false),
    });
  }

  private buildForms() {
    this.forms.clear();
    this.messages = [];
    this.itemLoading = [];
    this.items.forEach(() => {
      this.forms.push(
        this.fb.nonNullable.group({
          resultado: ["", Validators.required],
          observacion: [""],
        })
      );
      this.messages.push("");
      this.itemLoading.push(false);
    });
  }

  private loadCalificaciones() {
    this.items.forEach((item, idx) => {
      this.http
        .get<Calificacion>(`${environment.apiUrl}/juridico/calificacion`, {
          params: { nit: this.nit, itemId: item.id },
        })
        .subscribe({
          next: (cal) => {
            this.formAt(idx).patchValue({
              resultado: cal.resultado || "",
              observacion: cal.observacion || "",
            });
          },
        });
    });
  }

  guardarIndice(idx: number) {
    const fg = this.formAt(idx);
    if (fg.invalid) {
      fg.markAllAsTouched();
      this.messages[idx] = "Selecciona un resultado";
      return;
    }
    const item = this.items[idx];
    if (!item) return;

    const body = {
      nit: this.nit,
      itemId: item.id,
      resultado: fg.getRawValue().resultado,
      observacion: fg.getRawValue().observacion,
    };

    this.itemLoading[idx] = true;
    this.http.post(`${environment.apiUrl}/juridico/calificacion`, body).subscribe({
      next: () => (this.messages[idx] = "Guardado"),
      error: () => (this.messages[idx] = "Error al guardar"),
      complete: () => (this.itemLoading[idx] = false),
    });
  }

  guardarTodos() {
    this.items.forEach((_, idx) => this.guardarIndice(idx));
  }
}
