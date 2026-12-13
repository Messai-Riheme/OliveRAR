import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { map, Observable } from 'rxjs';
import { API_PREFIX } from '../../../core/config/api.config';
import { VergerIssue } from '../models/verger-issue.model';
import { ApiResponse } from '../../../shared/models/api-response.model';

@Injectable({
  providedIn: 'root'
})
export class VergerIssueService {
  private readonly apiUrl = `${API_PREFIX}/verger-issues`;

  constructor(private http: HttpClient) {}

  /** Returns issues reported by the current user (replaces /api/signalements/mine). */
  getMine(): Observable<VergerIssue[]> {
    return this.http.get<ApiResponse<VergerIssue[]>>(`${this.apiUrl}/mine`).pipe(
      map((res) => res.data ?? [])
    );
  }

  /** Returns all issues for a given verger (replaces /api/signalements/verger/:id). */
  getByVerger(vergerId: string): Observable<VergerIssue[]> {
    return this.http.get<ApiResponse<VergerIssue[]>>(`${this.apiUrl}/verger/${vergerId}`).pipe(
      map((res) => res.data ?? [])
    );
  }

  getAll(filters: { vergerId?: string; statut?: string; type?: string; gravite?: string; description?: string } = {}): Observable<VergerIssue[]> {
    let params = new HttpParams();
    if (filters.vergerId) params = params.set('vergerId', filters.vergerId);
    if (filters.statut) params = params.set('statut', filters.statut);
    if (filters.type) params = params.set('type', filters.type);
    if (filters.gravite) params = params.set('gravite', filters.gravite);
    if (filters.description) params = params.set('description', filters.description);

    return this.http.get<ApiResponse<VergerIssue[]>>(this.apiUrl, { params }).pipe(
      map((res) => res.data ?? (res as any))
    );
  }

  getById(id: string): Observable<VergerIssue> {
    return this.http.get<VergerIssue>(`${this.apiUrl}/${id}`);
  }

  create(issue: VergerIssue): Observable<ApiResponse<VergerIssue>> {
    return this.http.post<ApiResponse<VergerIssue>>(this.apiUrl, issue);
  }

  update(id: string, issue: VergerIssue): Observable<ApiResponse<VergerIssue>> {
    return this.http.put<ApiResponse<VergerIssue>>(`${this.apiUrl}/${id}`, issue);
  }

  delete(id: string): Observable<ApiResponse<void>> {
    return this.http.delete<ApiResponse<void>>(`${this.apiUrl}/${id}`);
  }
}
