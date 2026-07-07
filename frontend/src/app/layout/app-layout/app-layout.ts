import {
  Component,
  HostListener,
  OnDestroy,
  OnInit,
  computed,
  inject,
  signal,
} from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { Subscription, filter, finalize } from 'rxjs';

import { Project } from '@app/core/models/project.model';
import { AuthService } from '@app/core/services/auth.service';
import { ProjectService } from '@app/core/services/project.service';
import { canManageProject } from '@app/core/utils/project-permissions';

type SidebarState = 'open' | 'collapsed' | 'closed';

@Component({
  selector: 'app-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app-layout.html',
})
export class AppLayout implements OnInit, OnDestroy {
  private readonly authService = inject(AuthService);
  private readonly projectService = inject(ProjectService);
  private readonly router = inject(Router);
  private routerSubscription: Subscription | null = null;
  private projectSubscription: Subscription | null = null;

  protected readonly currentUser = this.authService.currentUser;
  protected readonly projectId = signal<string | null>(null);
  protected readonly currentProject = signal<Project | null>(null);
  protected readonly isLoggingOut = signal(false);
  protected readonly sidebarState = signal<SidebarState>('open');
  protected readonly projectLink = computed(() => {
    const projectId = this.projectId();

    return projectId ? ['/projects', projectId] : null;
  });
  protected readonly boardLink = computed(() => {
    const projectId = this.projectId();

    return projectId ? ['/projects', projectId, 'board'] : null;
  });
  protected readonly projectSettingsLink = computed(() => {
    const projectId = this.projectId();
    const project = this.currentProject();

    return projectId && project?.id === projectId && canManageProject(project)
      ? ['/projects', projectId, 'settings', 'card-options']
      : null;
  });

  ngOnInit(): void {
    this.syncSidebarState();
    this.syncProjectId();
    this.routerSubscription = this.router.events
      .pipe(filter((event): event is NavigationEnd => event instanceof NavigationEnd))
      .subscribe(() => this.syncProjectId());
  }

  ngOnDestroy(): void {
    this.routerSubscription?.unsubscribe();
    this.projectSubscription?.unsubscribe();
  }

  protected isSidebarOpen(): boolean {
    return this.sidebarState() === 'open';
  }

  protected isSidebarCollapsed(): boolean {
    return this.sidebarState() === 'collapsed';
  }

  protected isSidebarClosed(): boolean {
    return this.sidebarState() === 'closed';
  }

  protected openSidebar(): void {
    this.sidebarState.set('open');
  }

  protected closeSidebar(): void {
    this.sidebarState.set('closed');
  }

  protected toggleSidebarSize(): void {
    this.sidebarState.update((state) => (state === 'collapsed' ? 'open' : 'collapsed'));
  }

  protected closeSidebarOnMobile(): void {
    if (typeof window !== 'undefined' && window.innerWidth < 768) {
      this.sidebarState.set('closed');
    }
  }

  @HostListener('window:resize')
  protected syncSidebarState(): void {
    if (typeof window === 'undefined') {
      return;
    }

    if (window.innerWidth < 768) {
      this.sidebarState.set('closed');
      return;
    }

    if (window.innerWidth < 1180) {
      this.sidebarState.set('collapsed');
      return;
    }

    this.sidebarState.set('open');
  }

  protected logout(): void {
    if (this.isLoggingOut()) {
      return;
    }

    this.isLoggingOut.set(true);
    this.authService
      .logout()
      .pipe(finalize(() => this.isLoggingOut.set(false)))
      .subscribe({
        next: () => void this.router.navigate(['/login']),
        error: () => void this.router.navigate(['/login']),
      });
  }

  private syncProjectId(): void {
    let route = this.router.routerState.snapshot.root;
    let projectId = route.paramMap.get('projectId');

    while (route.firstChild) {
      route = route.firstChild;
      projectId = route.paramMap.get('projectId') ?? projectId;
    }

    if (projectId === this.projectId()) {
      return;
    }

    this.projectId.set(projectId);
    this.loadCurrentProject(projectId);
  }

  private loadCurrentProject(projectId: string | null): void {
    this.projectSubscription?.unsubscribe();
    this.currentProject.set(null);

    if (!projectId) {
      return;
    }

    this.projectSubscription = this.projectService.findById(projectId).subscribe({
      next: (project) => this.currentProject.set(project),
      error: () => this.currentProject.set(null),
    });
  }
}
