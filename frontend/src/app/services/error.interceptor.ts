import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { catchError, throwError } from 'rxjs';
import { ErroResponse } from '../models/feature-flag.models';

export class ApiError extends Error {
  constructor(
    message: string,
    readonly status: number,
  ) {
    super(message);
    this.name = 'ApiError';
  }
}

function extractApiMessage(payload: unknown): string | null {
  if (typeof payload === 'object' && payload !== null && 'mensagem' in payload) {
    const mensagem = (payload as Partial<ErroResponse>).mensagem;
    if (typeof mensagem === 'string' && mensagem.trim().length > 0) {
      return mensagem.trim();
    }
  }

  if (typeof payload === 'string' && payload.trim().length > 0) {
    try {
      const parsed: unknown = JSON.parse(payload);
      return extractApiMessage(parsed);
    } catch {
      return null;
    }
  }

  return null;
}

export const errorInterceptor: HttpInterceptorFn = (req, next) =>
  next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      const apiMessage = extractApiMessage(error.error);
      const message =
        apiMessage ??
        (error.status === 0
          ? 'Não foi possível conectar à API. Verifique se o backend está em execução.'
          : `Não foi possível concluir a operação (${error.status}).`);

      return throwError(() => new ApiError(message, error.status));
    }),
  );
