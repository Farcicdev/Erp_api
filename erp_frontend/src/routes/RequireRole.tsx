import { Navigate, Outlet } from 'react-router'
import keycloak from '../auth/keycloak'
export function RequireRole({ roles }: { roles: string[] }) {
    return roles.some(role => keycloak.hasResourceRole(role, 'erp-api')) ? <Outlet /> : <Navigate to="/dashboard" replace />
}
