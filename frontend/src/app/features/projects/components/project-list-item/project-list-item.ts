import { DatePipe } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';

import { Project, ProjectRole } from '@app/core/models/project.model';

@Component({
  selector: 'app-project-list-item',
  imports: [DatePipe],
  templateUrl: './project-list-item.html',
})
export class ProjectListItem {
  @Input({ required: true }) project!: Project;
  @Output() openProject = new EventEmitter<Project>();
  @Output() editProject = new EventEmitter<Project>();
  @Output() deleteProject = new EventEmitter<Project>();

  protected roleLabel(role: ProjectRole): string {
    const labels: Record<ProjectRole, string> = {
      OWNER: 'Dono',
      ADMIN: 'Administrador',
      MEMBER: 'Membro',
    };

    return labels[role];
  }

  protected canEdit(): boolean {
    return this.project.currentUserRole === 'OWNER' || this.project.currentUserRole === 'ADMIN';
  }

  protected canDelete(): boolean {
    return this.project.currentUserRole === 'OWNER';
  }
}
