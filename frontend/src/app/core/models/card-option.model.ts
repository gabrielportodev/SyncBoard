export interface CardOption {
  id: string;
  name: string;
  color: string;
}

export interface ProjectCardCategory extends CardOption {
  projectId: string;
  position: number;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface ProjectCardPriority extends CardOption {
  projectId: string;
  position: number;
  defaultPriority: boolean;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CreateProjectCardCategoryRequest {
  name: string;
  color: string;
}

export interface UpdateProjectCardCategoryRequest {
  name: string;
  color: string;
  active: boolean;
}

export interface ReorderCardCategoriesRequest {
  categoryIds: string[];
}

export interface CreateProjectCardPriorityRequest {
  name: string;
  color: string;
  defaultPriority: boolean;
}

export interface UpdateProjectCardPriorityRequest {
  name: string;
  color: string;
  defaultPriority: boolean;
  active: boolean;
}

export interface ReorderCardPrioritiesRequest {
  priorityIds: string[];
}
