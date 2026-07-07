import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { finalize, forkJoin } from 'rxjs';

import { ProjectCardCategory, ProjectCardPriority } from '@app/core/models/card-option.model';
import { Project } from '@app/core/models/project.model';
import { ProjectCardCategoryService } from '@app/core/services/project-card-category.service';
import { ProjectCardPriorityService } from '@app/core/services/project-card-priority.service';
import { ProjectService } from '@app/core/services/project.service';
import { apiErrorMessage } from '@app/core/utils/api-error-message';
import { canManageProject } from '@app/core/utils/project-permissions';
import { sortByPosition } from '@app/core/utils/sort-by-position';
import { CardOptionsManager } from '@app/features/board/components/card-options-manager/card-options-manager';

@Component({
  selector: 'app-project-card-options-page',
  imports: [CardOptionsManager],
  templateUrl: './project-card-options-page.html',
})
export class ProjectCardOptionsPage implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly projectService = inject(ProjectService);
  private readonly categoryService = inject(ProjectCardCategoryService);
  private readonly priorityService = inject(ProjectCardPriorityService);

  protected readonly project = signal<Project | null>(null);
  protected readonly categories = signal<ProjectCardCategory[]>([]);
  protected readonly priorities = signal<ProjectCardPriority[]>([]);
  protected readonly isLoading = signal(false);
  protected readonly errorMessage = signal<string | null>(null);
  protected readonly forbidden = signal(false);

  protected readonly projectId = this.route.snapshot.paramMap.get('projectId') ?? '';

  ngOnInit(): void {
    this.loadCardOptions();
  }

  protected loadCardOptions(): void {
    this.isLoading.set(true);
    this.errorMessage.set(null);
    this.forbidden.set(false);

    forkJoin({
      project: this.projectService.findById(this.projectId),
      categories: this.categoryService.list(this.projectId),
      priorities: this.priorityService.list(this.projectId),
    })
      .pipe(finalize(() => this.isLoading.set(false)))
      .subscribe({
        next: ({ project, categories, priorities }) => {
          this.project.set(project);
          this.categories.set(sortByPosition(categories));
          this.priorities.set(sortByPosition(priorities));
          this.forbidden.set(!canManageProject(project));
        },
        error: (error: unknown) => {
          if (error instanceof HttpErrorResponse && error.status === 404) {
            void this.router.navigate(['/not-found'], { replaceUrl: true });
            return;
          }

          if (error instanceof HttpErrorResponse && error.status === 403) {
            this.forbidden.set(true);
            return;
          }

          this.errorMessage.set(
            apiErrorMessage(error, 'Não foi possível carregar as configurações do projeto.'),
          );
        },
      });
  }

  protected updateCategories(categories: ProjectCardCategory[]): void {
    this.categories.set(sortByPosition(categories));
  }

  protected updatePriorities(priorities: ProjectCardPriority[]): void {
    this.priorities.set(sortByPosition(priorities));
  }
}
