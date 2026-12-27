import { X } from 'lucide-react'
import type { ReactNode } from 'react'

type Props = { titulo: string; aoFechar: () => void; children: ReactNode }

export default function Modal({ titulo, aoFechar, children }: Props) {
    return (
        <div className="fixed inset-0 z-10 flex items-center justify-center bg-slate-950/60 p-4">
            <div role="dialog" aria-modal="true" aria-label={titulo}
                 onKeyDown={(e) => e.key === 'Escape' && aoFechar()}
                 className="max-h-full w-full max-w-lg overflow-y-auto rounded-2xl bg-white p-6 shadow-2xl">
                <div className="mb-4 flex items-center justify-between">
                    <h2 className="text-xl font-bold text-slate-900">{titulo}</h2>
                    <button type="button" onClick={aoFechar} aria-label="Fechar" className="cursor-pointer text-gray-400 hover:text-blue-600">
                        <X size={20} />
                    </button>
                </div>
                {children}
            </div>
        </div>
    )
}
