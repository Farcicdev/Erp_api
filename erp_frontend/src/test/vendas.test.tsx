import { expect, it, vi } from 'vitest'
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { VendasPage } from '../pages/VendasPage'
import { apiClient } from '../api/apiClient'
vi.mock('../api/apiClient', () => ({ apiClient: vi.fn() }))
vi.mock('../contexts/useLoja', () => ({ useLoja: () => ({ lojaAtual: { id: 3, nomeFantasia: 'Filial' } }) }))
it('consulta venda cancelada e permite acessar o histórico do produto', async () => {
    vi.mocked(apiClient).mockResolvedValue({ content: [{ vendaId: 'f84892bc-6aae-4642-9936-f55c8bc7d964', ocorridoEm: '2026-01-01T12:00:00Z', recebidoEm: '2026-01-01T12:01:00Z', canceladoEm: '2026-01-01T12:05:00Z', itens: [{ produtoId: 7, quantidade: 2 }] }], totalElements: 1 })
    const usuario = userEvent.setup()
    render(<MemoryRouter><VendasPage /></MemoryRouter>)
    await screen.findByText('Cancelada')
    expect(apiClient).toHaveBeenCalledWith('/api/lojas/3/estoques/vendas?page=0&size=20')
    await usuario.click(screen.getByRole('button', { name: 'Detalhes' }))
    const dialogo = within(screen.getByRole('dialog'))
    expect(dialogo.getByRole('link', { name: 'Produto #7' })).toHaveAttribute('href', '/estoque/7')
    expect(dialogo.getByText(/Quantidades devolvidas/)).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Cancelar venda' })).not.toBeInTheDocument()
})
