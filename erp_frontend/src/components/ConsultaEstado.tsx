import { Alert, Button, LinearProgress } from '@mui/material'
export function ConsultaEstado({ carregando, erro, recarregar }: { carregando: boolean; erro?: string; recarregar: () => void }) {
    return <>{carregando && <LinearProgress aria-label="Carregando dados" />}{erro && <Alert severity="error" action={<Button onClick={recarregar}>Tentar novamente</Button>}>{erro}</Alert>}</>
}
