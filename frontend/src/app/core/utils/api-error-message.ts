import { HttpErrorResponse } from '@angular/common/http';

import { ApiError } from '@app/core/models/api-error.model';

export function apiErrorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    const response = error.error as Partial<ApiError> | null;

    if (response?.errors?.length) {
      return response.errors.map((fieldError) => fieldError.message).join(' ');
    }

    if (response?.message) {
      return response.message;
    }

    if (error.status === 0) {
      return 'Não foi possível conectar ao servidor.';
    }

    if (error.status === 401) {
      return 'Sua sessão expirou. Faça login novamente.';
    }
  }

  return 'Ocorreu um erro inesperado. Tente novamente.';
}
