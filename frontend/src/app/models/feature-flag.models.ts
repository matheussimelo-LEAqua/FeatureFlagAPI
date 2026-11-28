export interface FeatureFlagRequest {
  chave: string;
  ativa: boolean;
  percentualRollout: number;
  usuariosVip: string[];
  descricao: string | null;
}

export interface AtivacaoRequest {
  ativa: boolean;
}

export interface FeatureFlagResponse {
  id: string;
  chave: string;
  ativa: boolean;
  percentualRollout: number;
  usuariosVip: string[];
  descricao: string | null;
}

export type MotivoAvaliacao =
  | 'FLAG_DESATIVADA'
  | 'USUARIO_VIP'
  | 'ROLLOUT_ZERO'
  | 'ROLLOUT_TOTAL'
  | 'ROLLOUT_PERCENTUAL'
  | 'FORA_DO_ROLLOUT';

export interface AvaliacaoResponse {
  chave: string;
  usuarioId: string;
  habilitada: boolean;
  motivo: MotivoAvaliacao;
  bucket: number | null;
}

export interface HistoricoAlteracaoResponse {
  id: string;
  estadoAntes: string | null;
  estadoDepois: string;
  criadoEm: string;
}

export interface ErroResponse {
  status: number;
  mensagem: string;
  timestamp: string;
}
