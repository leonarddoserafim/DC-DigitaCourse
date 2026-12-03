import { useState } from 'react'
import { Link } from 'react-router-dom'
import AuthLayout from '../../components/auth/AuthLayout'
import { ArrowLeft, CheckCircle, Mail } from '../../components/Icons'
import { useApp } from '../../context/AppContext'
import usePageMeta from '../../hooks/usePageMeta'

export default function ForgotPasswordPage() {
  const { forgotPassword } = useApp()
  const [email, setEmail] = useState('')
  const [sent, setSent] = useState(false)
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  usePageMeta('Recuperar senha — DigitaCourse', 'Recupere o acesso à sua conta do DigitaCourse.')

  const handleSubmit = async (event) => {
    event.preventDefault()
    if (submitting) return
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim())) {
      setError('Informe um e-mail válido.')
      return
    }

    setSubmitting(true)
    setError('')
    const result = await forgotPassword(email.trim().toLowerCase())
    setSubmitting(false)
    if (!result.ok) {
      setError(result.error)
      return
    }
    setSent(true)
  }

  return (
    <AuthLayout>
      <div className="auth-card" data-reveal>
        <span className="app-eyebrow">Recuperar acesso</span>
        <h1>{sent ? 'Verifique seu e-mail.' : 'Esqueceu a senha?'}</h1>
        <p className="auth-card__lead">
          {sent
            ? 'Se existir uma conta com este e-mail, as instruções de recuperação chegarão em instantes.'
            : 'Informe o e-mail da sua conta. Enviaremos um link de uso único para criar uma nova senha.'}
        </p>

        {sent ? (
          <div className="auth-success" role="status">
            <span className="auth-success__icon">
              <CheckCircle size={28} />
            </span>
            <strong>Pedido registrado</strong>
            <p>
              Por segurança, não confirmamos se o endereço está cadastrado. O link expira em 1 hora
              e só pode ser usado uma vez.
            </p>
            <Link className="btn btn--outline" to="/entrar">
              <ArrowLeft size={16} />
              Voltar para o login
            </Link>
          </div>
        ) : (
          <>
            {error && (
              <div className="auth-alert" id="forgot-error" role="alert">
                {error}
              </div>
            )}
            <form className="auth-form" onSubmit={handleSubmit} noValidate>
              <label className="field">
                <span className="field__label">E-mail da conta</span>
                <span className="field__control">
                  <Mail size={17} />
                  <input
                    type="email"
                    value={email}
                    onChange={(event) => {
                      setEmail(event.target.value)
                      if (error) setError('')
                    }}
                    placeholder="voce@exemplo.com"
                    autoComplete="email"
                    required
                    aria-invalid={Boolean(error)}
                    aria-describedby={error ? 'forgot-error' : undefined}
                  />
                </span>
              </label>

              <button className="btn btn--primary auth-submit" type="submit" disabled={submitting}>
                {submitting ? 'Enviando…' : 'Enviar instruções'}
              </button>
            </form>
          </>
        )}

        <p className="auth-switch">
          Lembrou a senha? <Link to="/entrar">Voltar para o login</Link>
        </p>
      </div>
    </AuthLayout>
  )
}
