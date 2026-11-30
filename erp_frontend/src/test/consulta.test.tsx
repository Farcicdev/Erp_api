import { act, render, screen } from '@testing-library/react'
import { expect, it, vi } from 'vitest'
import { useConsulta } from '../hooks/useConsulta'
import { apiClient } from '../api/apiClient'
vi.mock('../api/apiClient', () => ({ apiClient: vi.fn() }))
function Tela({ loja }: { loja: number }) {
    const { dados } = useConsulta<{ nome: string }>(`/lojas/${loja}`)
    return <p>{dados?.nome ?? 'Carregando'}</p>
}
it('descarta respostas atrasadas da loja anterior', async () => {
    let primeira!: (v: { nome: string }) => void
    let segunda!: (v: { nome: string }) => void
    vi.mocked(apiClient).mockImplementation(url => new Promise(resolve => {
        if (url === '/lojas/1') primeira = resolve
        else segunda = resolve
    }))
    const tela = render(<Tela loja={1} />)
    tela.rerender(<Tela loja={2} />)
    await act(async () => { segunda({ nome: 'Loja B' }) })
    expect(screen.getByText('Loja B')).toBeInTheDocument()
    await act(async () => { primeira({ nome: 'Loja A' }) })
    expect(screen.queryByText('Loja A')).not.toBeInTheDocument()
    expect(screen.getByText('Loja B')).toBeInTheDocument()
})
