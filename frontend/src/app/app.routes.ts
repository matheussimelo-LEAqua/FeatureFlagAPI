import { Routes } from '@angular/router';
import { DashboardPage } from './pages/dashboard.page';
import { DetailPage } from './pages/detail.page';
import { HistoryPage } from './pages/history.page';
import { NewFlagPage } from './pages/new-flag.page';
import { SimulatorPage } from './pages/simulator.page';

export const routes: Routes = [
  { path: '', component: DashboardPage },
  { path: 'nova', component: NewFlagPage },
  { path: 'simulador', component: SimulatorPage },
  { path: 'historico', component: HistoryPage },
  { path: 'historico/:chave', component: HistoryPage },
  { path: 'flags/:chave', component: DetailPage },
  { path: '**', redirectTo: '' },
];
