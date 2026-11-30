import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import App from './App.tsx'
import keycloak from "./auth/keycloak.ts";

keycloak.init({
    onLoad: 'check-sso',
    pkceMethod: 'S256',
}).then(() => {
    createRoot(document.getElementById('root')!).render(
        <StrictMode>
            <App />
        </StrictMode>
    )
}).catch((erro) => {
    console.error('Erro ao inicializar o Keycloak', erro)
    createRoot(document.getElementById('root')!).render(
        <main style={{ maxWidth: 640, margin: '4rem auto', padding: '1rem', fontFamily: 'sans-serif' }}>
            <h1>ERP Gestão</h1>
            <p role="alert">Não foi possível conectar ao serviço de autenticação. Confira sua conexão e tente novamente.</p>
            <button onClick={() => window.location.reload()}>Tentar novamente</button>
        </main>,
    )
})
