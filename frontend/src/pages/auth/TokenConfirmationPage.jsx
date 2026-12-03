import { useEffect, useRef, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import AuthLayout from '../../components/auth/AuthLayout'
import { ArrowLeft, CheckCircle } from '../../components/Icons'
import { useApp } from '../../context/AppContext'
import usePageMeta from '../../hooks/usePageMeta'

const COPY = {
  'verify-email': {
    eyebrow: 'Confirmação de e-mail',
    loading: 'Confirmando seu e-mail…',
    successTitle: 'E-mail confirmado.',
    successBody:
      'Sua conta está verificada. Você já pode receber avisos e recuperar a senha com segurança.',
    errorTitle: 'Não foi possível confirmar.',
  },
  'confirm-email': {
    eyebrow: 'Alteração de e-mail',
    loading: 'Confirmando o novo endereço…',
    successTitle: 'E-mail alterado.',
    successBody:
      'O novo endereço passou a ser o e-mail da sua conta. Entre novamente para continuar.',
    errorTitle: 'Não foi possível alterar o e-mail.',
  },
}

export default function TokenConfirmationPage({ mode = 'verify-email' }) {
  const copy = COPY[mode] ?? COPY['verify-email']
  const { verifyEmail, confirmEmailChange, isAuthenticated } = useApp()
  const [searchParams] = useSearchParams()
  const token = searchParams.get('token') ?? ''
  const [state, setState] = useState({ status: token ? 'loading' : 'error', message: '' })
  const executed = useRef(false)

  usePageMeta(`${copy.eyebrow} — DigitaCourse`, copy.successBody)

  useEffect(() => {
    if (executed.current) return
    executed.current = true
    if (!token) {
      setState({
        status: 'error',
        message: 'O link está incompleto. Solicite uma nova confirmação.',
      })
      return
    }

    const action = mode === 'confirm-email' ? confirmEmailChange : verifyEmail
    action(token).then((result) => {
      setState(
        result.ok
          ? { status: 'success', message: result.message ?? copy.successBody }
          : { status: 'error', message: result.error },
      )
    })
  }, [confirmEmailChange, copy.successBody, mode, token, verifyEmail])

  return (
    <AuthLayout>
      <div className="auth-card" data-reveal>
        <span className="app-eyebrow">{copy.eyebrow}</span>
        <h1>
          {state.status === 'success'
            ? copy.successTitle
            : state.status === 'error'
              ? copy.errorTitle
              : copy.loading}
        </h1>

        {state.status === 'loading' && (
          <p className="auth-card__lead">Valide o link de uso único. Isso leva só um instante.</p>
        )}

        {state.status === 'error' && (
          <>
            <div className="auth-alert" role="alert">
              {state.message}
            </div>
            <p className="auth-card__lead">
              Links expiram e só podem ser usados uma vez. Solicite um novo envio na sua conta.
            </p>
            <Link className="btn btn--outline" to={isAuthenticated ? '/app/perfil' : '/entrar'}>
              <ArrowLeft size={16} />
              {isAuthenticated ? 'Voltar ao perfil' : 'Ir para o login'}
            </Link>
          </>
        )}

        {state.status === 'success' && (
          <div className="auth-success" role="status">
            <span className="auth-success__icon">
              <CheckCircle size={28} />
            </span>
            <strong>Link validado</strong>
            <p>{state.message || copy.successBody}</p>
            <Link className="btn btn--primary" to={isAuthenticated ? '/app' : '/entrar'}>
              {isAuthenticated ? 'Continuar no painel' : 'Entrar na conta'}
            </Link>
          </div>
        )}

        <p className="auth-switch">
          <Link to="/">
            <ArrowLeft size={14} /> Voltar ao site
          </Link>
        </p>
      </div>
    </AuthLayout>
  )
}
