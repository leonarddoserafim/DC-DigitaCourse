import { useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import AuthLayout from '../../components/auth/AuthLayout'
import { ArrowLeft, CheckCircle, Lock } from '../../components/Icons'
import { useApp } from '../../context/AppContext'
import usePageMeta from '../../hooks/usePageMeta'

export default function ResetPasswordPage() {
  const { resetPassword } = useApp()
  const [searchParams] = useSearchParams()
  const token = searchParams.get('token') ?? ''
  const [form, setForm] = useState({ password: '', confirm: '' })
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)
  const [done, setDone] = useState(false)

  usePageMeta(
    'Redefinir senha — DigitaCourse',
    'Crie uma nova senha para acessar sua conta do DigitaCourse.',
  )

  const handleSubmit = async (event) => {
    event.preventDefault()
    if (submitting) return
    if (form.password.length < 6) {
      setError('A senha precisa ter pelo menos 6 caracteres.')
      return
    }
    if (form.password !== form.confirm) {
      setError('As senhas precisam ser iguais.')
      return
    }

    setSubmitting(true)
    setError('')
    const result = await resetPassword(token, form.password)
    setSubmitting(false)
    if (!result.ok) {
      setError(result.error)
      return
    }
    setDone(true)
  }

  return (
    <AuthLayout>
      <div className="auth-card" data-reveal>
        <span className="app-eyebrow">Nova senha</span>
        <h1>{done ? 'Senha redefinida.' : 'Crie uma nova senha.'}</h1>
        <p className="auth-card__lead">
          {done
            ? 'Todas as sessões antigas foram encerradas. Entre com a nova senha para continuar.'
            : 'Escolha uma senha com pelo menos 6 caracteres. O link é de uso único e expira em 1 hora.'}
        </p>

        {!token && !done && (
          <div className="auth-alert" role="alert">
            O link está incompleto. Solicite uma nova recuperação de senha.
          </div>
        )}

        {error && (
          <div className="auth-alert" id="reset-error" role="alert">
            {error}
          </div>
        )}

        {done ? (
          <div className="auth-success" role="status">
            <span className="auth-success__icon">
              <CheckCircle size={28} />
            </span>
            <strong>Tudo pronto</strong>
            <p>{resultadoSeguro()}</p>
            <Link className="btn btn--primary" to="/entrar">
              Entrar com a nova senha
            </Link>
          </div>
        ) : (
          <form className="auth-form" onSubmit={handleSubmit} noValidate>
            <label className="field">
              <span className="field__label">Nova senha</span>
              <span className="field__control">
                <Lock size={17} />
                <input
                  type="password"
                  value={form.password}
                  onChange={(event) => {
                    setForm((current) => ({ ...current, password: event.target.value }))
                    if (error) setError('')
                  }}
                  placeholder="Mínimo de 6 caracteres"
                  autoComplete="new-password"
                  required
                  aria-invalid={Boolean(error)}
                  aria-describedby={error ? 'reset-error' : undefined}
                />
              </span>
            </label>

            <label className="field">
              <span className="field__label">Confirme a nova senha</span>
              <span className="field__control">
                <Lock size={17} />
                <input
                  type="password"
                  value={form.confirm}
                  onChange={(event) => {
                    setForm((current) => ({ ...current, confirm: event.target.value }))
                    if (error) setError('')
                  }}
                  placeholder="Repita a nova senha"
                  autoComplete="new-password"
                  required
                />
              </span>
            </label>

            <button
              className="btn btn--primary auth-submit"
              type="submit"
              disabled={submitting || !token}
            >
              {submitting ? 'Redefinindo…' : 'Redefinir senha'}
            </button>
          </form>
        )}

        <p className="auth-switch">
          <Link to="/entrar">
            <ArrowLeft size={14} /> Voltar para o login
          </Link>
        </p>
      </div>
    </AuthLayout>
  )
}

function resultadoSeguro() {
  return 'Sua senha foi atualizada com segurança. Use a nova senha no próximo acesso.'
}
