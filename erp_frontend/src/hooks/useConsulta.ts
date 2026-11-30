import { useEffect, useState } from 'react'
import { apiClient } from '../api/apiClient'

export function useConsulta<T>(url: string | null) {
    const [revisao, setRevisao] = useState(0)
    const chave = `${url}:${revisao}`
    const [resultado, setResultado] = useState<{ chave: string; dados?: T; erro?: string }>()
    useEffect(() => {
        if (!url) return
        let ignorar = false
        apiClient<T>(url).then(dados => {
            if (!ignorar) setResultado({ chave, dados, erro: dados === undefined ? 'Resposta vazia do servidor.' : undefined })
        }).catch((e: unknown) => {
            if (!ignorar) setResultado({ chave, erro: e instanceof Error ? e.message : 'Não foi possível carregar os dados.' })
        })
        return () => { ignorar = true }
    }, [url, chave])
    return {
        dados: resultado?.chave === chave ? resultado.dados : undefined,
        erro: resultado?.chave === chave ? resultado.erro : undefined,
        carregando: url !== null && resultado?.chave !== chave,
        recarregar: () => setRevisao(v => v + 1),
    }
}
