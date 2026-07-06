import { HttpErrorResponse } from '@angular/common/http';

import { ApiError } from '@app/core/models/api-error.model';

type ApiErrorWithFields = Partial<ApiError> & {
  fields?: {
    field: string;
    message: string;
  }[];
};

export function apiErrorMessage(
  error: unknown,
  fallbackMessage = 'Ocorreu um erro inesperado. Tente novamente.',
): string {
  if (error instanceof HttpErrorResponse) {
    const response = error.error as ApiErrorWithFields | null;

    if (response?.message) {
      return response.message;
    }

    if (response?.fields?.length) {
      return response.fields[0].message;
    }

    if (response?.errors?.length) {
      return response.errors[0].message;
    }

    if (error.status === 0) {
      return 'Não foi possível conectar ao servidor.';
    }

    if (error.status === 401) {
      return 'Sua sessão expirou. Faça login novamente.';
    }

    if (error.status === 403) {
      return 'Você não tem permissão para realizar esta ação.';
    }

    if (error.status === 404) {
      return 'O recurso solicitado não foi encontrado.';
    }

    if (error.status === 409) {
      return 'Não foi possível concluir porque há conflito com os dados atuais.';
    }
  }

  return fallbackMessage;
}
