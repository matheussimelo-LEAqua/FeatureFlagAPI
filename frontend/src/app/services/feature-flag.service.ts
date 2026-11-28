import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import {
  AtivacaoRequest,
  AvaliacaoResponse,
  FeatureFlagRequest,
  FeatureFlagResponse,
  HistoricoAlteracaoResponse,
} from '../models/feature-flag.models';

@Injectable({ providedIn: 'root' })
export class FeatureFlagService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiUrl;

  listar(): Observable<FeatureFlagResponse[]> {
    return this.http.get<FeatureFlagResponse[]>(this.baseUrl);
  }

  buscar(chave: string): Observable<FeatureFlagResponse> {
    return this.http.get<FeatureFlagResponse>(`${this.baseUrl}/${encodeURIComponent(chave)}`);
  }

  criar(body: FeatureFlagRequest): Observable<FeatureFlagResponse> {
    return this.http.post<FeatureFlagResponse>(this.baseUrl, body);
  }

  atualizar(chave: string, body: FeatureFlagRequest): Observable<FeatureFlagResponse> {
    return this.http.put<FeatureFlagResponse>(`${this.baseUrl}/${encodeURIComponent(chave)}`, body);
  }

  alterarAtivacao(chave: string, body: AtivacaoRequest): Observable<FeatureFlagResponse> {
    return this.http.patch<FeatureFlagResponse>(
      `${this.baseUrl}/${encodeURIComponent(chave)}/ativacao`,
      body,
    );
  }

  remover(chave: string): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${encodeURIComponent(chave)}`);
  }

  avaliar(chave: string, usuarioId: string): Observable<AvaliacaoResponse> {
    const params = new HttpParams().set('usuarioId', usuarioId);
    return this.http.get<AvaliacaoResponse>(
      `${this.baseUrl}/${encodeURIComponent(chave)}/avaliacoes`,
      { params },
    );
  }

  historico(chave: string): Observable<HistoricoAlteracaoResponse[]> {
    return this.http.get<HistoricoAlteracaoResponse[]>(
      `${this.baseUrl}/${encodeURIComponent(chave)}/historico`,
    );
  }
}
