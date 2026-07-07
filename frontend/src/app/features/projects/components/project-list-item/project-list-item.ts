import { DatePipe } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';

import { Project, ProjectRole } from '@app/core/models/project.model';
import {
  canDeleteProject,
  canManageProject,
  projectRoleLabel,
} from '@app/core/utils/project-permissions';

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
    return projectRoleLabel(role);
  }

  protected canEdit(): boolean {
    return canManageProject(this.project);
  }

  protected canDelete(): boolean {
    return canDeleteProject(this.project);
  }
}
