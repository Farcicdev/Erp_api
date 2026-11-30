import { lazy, Suspense } from 'react'
import { LinearProgress } from '@mui/material'
import { RequireRole } from './RequireRole'
import { Navigate, Route, Routes } from 'react-router'
import { AppLayout } from '../components/AppLayout'
import { RequireAdminCliente } from './RequireAdminCliente'
import { RequireLojaAtual } from './RequireLojaAtual'

const EstoquePage = lazy(() => import('../pages/EstoquePage').then(m => ({ default: m.EstoquePage })))
const EstoqueProdutoPage = lazy(() => import('../pages/EstoqueProdutoPage').then(m => ({ default: m.EstoqueProdutoPage })))
const VendasPage = lazy(() => import('../pages/VendasPage').then(m => ({ default: m.VendasPage })))
const AdministracaoPage = lazy(() => import('../pages/AdministracaoPage').then(m => ({ default: m.AdministracaoPage })))
const AdministracaoColecao = lazy(() => import('../pages/AdministracaoPage').then(m => ({ default: m.AdministracaoColecao })))
const DashboardPage = lazy(() => import('../pages/DashboardPage').then(m => ({ default: m.DashboardPage })))
const LojasPage = lazy(() => import('../pages/LojasPage').then(m => ({ default: m.LojasPage })))
const ProdutosPage = lazy(() => import('../pages/ProdutosPage').then(m => ({ default: m.ProdutosPage })))
const ProdutoNovoPage = lazy(() => import('../pages/ProdutoNovoPage').then(m => ({ default: m.ProdutoNovoPage })))
const ProdutoEditarPage = lazy(() => import('../pages/ProdutoEditarPage').then(m => ({ default: m.ProdutoEditarPage })))

export function AppRoutes() {
    return (
        <Suspense fallback={<LinearProgress aria-label="Carregando página" />}><Routes>
            <Route element={<AppLayout />}>
                <Route path="/dashboard" element={<DashboardPage />} />
                <Route element={<RequireAdminCliente />}>
                    <Route path="/lojas" element={<LojasPage />} />
                    <Route element={<RequireLojaAtual />}>
                        <Route path="/estoque" element={<EstoquePage />} />
                        <Route path="/estoque/:produtoId" element={<EstoqueProdutoPage />} />
                        <Route path="/vendas" element={<VendasPage />} />
                        <Route path="/produtos" element={<ProdutosPage />} />
                        <Route path="/produtos/novo" element={<ProdutoNovoPage />} />
                        <Route path="/produtos/:produtoId/editar" element={<ProdutoEditarPage />} />
                    </Route>
                </Route>
                <Route element={<RequireRole roles={['OWNER', 'ADMIN_REVENDA']} />}>
                    <Route path="/administracao" element={<AdministracaoPage />} />
                </Route>
                <Route element={<RequireRole roles={['OWNER']} />}>
                    <Route path="/administracao/revendas" element={<AdministracaoColecao tipo="revendas" />} />
                    <Route path="/administracao/revendas/:revendaId/usuarios" element={<AdministracaoColecao tipo="usuariosRevenda" />} />
                </Route>
                <Route element={<RequireRole roles={['ADMIN_REVENDA']} />}>
                    <Route path="/administracao/revendas/:revendaId/clientes" element={<AdministracaoColecao tipo="clientes" />} />
                    <Route path="/administracao/revendas/:revendaId/clientes/:clienteId/lojas" element={<AdministracaoColecao tipo="lojas" />} />
                    <Route path="/administracao/revendas/:revendaId/clientes/:clienteId/usuarios" element={<AdministracaoColecao tipo="usuariosCliente" />} />
                </Route>
                <Route path="*" element={<Navigate to="/dashboard" replace />} />
            </Route>
        </Routes></Suspense>
    )
}
