import { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import PageHeader from '../../components/app/PageHeader'
import ProgressRing from '../../components/app/ProgressRing'
import {
  ArrowUpRight,
  Browser,
  Calendar,
  CheckCircle,
  Eye,
  Flame,
  Lock,
  LogOut,
  Mail,
  RotateCcw,
  Shield,
  Spark,
  Target,
  User,
  Zap,
} from '../../components/Icons'
import { useApp } from '../../context/AppContext'
import { useToast } from '../../context/ToastContext'
import usePageMeta from '../../hooks/usePageMeta'
import {
  formatFullDate,
  formatMinutesFromSeconds,
  formatNumber,
  getInitials,
} from '../../lib/format'

const goalOptions = [5, 10, 15, 20]

export default function ProfilePage() {
  const {
    user,
    prefs,
    stats,
    courses,
    updateProfile,
    resetProgress,
    restoreDemo,
    logout,
    resendVerification,
    changePassword,
    requestEmailChange,
    deleteAccount,
    exportData,
    listSessions,
    revokeSession,
    revokeAllSessions,
  } = useApp()
  const { showToast } = useToast()
  const navigate = useNavigate()

  const [form, setForm] = useState({
    name: user?.name ?? '',
    dailyGoalMinutes: prefs.dailyGoalMinutes ?? 10,
    publicProfile: prefs.publicProfile ?? true,
    emailReminders: prefs.emailReminders ?? true,
    weeklySummary: prefs.weeklySummary ?? true,
  })
  const [error, setError] = useState('')
  const [saved, setSaved] = useState(false)
  const [saving, setSaving] = useState(false)
  const [dangerAction, setDangerAction] = useState(null)
  const [dangerLoading, setDangerLoading] = useState(false)
  const [passwordForm, setPasswordForm] = useState({
    currentPassword: '',
    newPassword: '',
    confirmPassword: '',
  })
  const [emailForm, setEmailForm] = useState({ newEmail: '', password: '' })
  const [deleteForm, setDeleteForm] = useState({ password: '', confirmation: '' })
  const [deleteOpen, setDeleteOpen] = useState(false)
  const [securityBusy, setSecurityBusy] = useState('')
  const [securityError, setSecurityError] = useState('')
  const [securityNotice, setSecurityNotice] = useState('')
  const [sessions, setSessions] = useState([])
  const [sessionsOpen, setSessionsOpen] = useState(false)

  usePageMeta(
    'Perfil e ajustes — DigitaCourse',
    'Gerencie seus dados, metas e preferências da sua conta.',
  )

  useEffect(() => {
    setForm({
      name: user?.name ?? '',
      dailyGoalMinutes: prefs.dailyGoalMinutes ?? 10,
      publicProfile: prefs.publicProfile ?? true,
      emailReminders: prefs.emailReminders ?? true,
      weeklySummary: prefs.weeklySummary ?? true,
    })
  }, [
    user?.id,
    user?.name,
    prefs.dailyGoalMinutes,
    prefs.publicProfile,
    prefs.emailReminders,
    prefs.weeklySummary,
  ])

  const updateField = (field, value) => {
    setForm((current) => ({ ...current, [field]: value }))
    setSaved(false)
    if (error) setError('')
  }

  const handleSubmit = async (event) => {
    event.preventDefault()
    if (saving) return
    if (form.name.trim().length < 2) {
      setError('Informe um nome com pelo menos 2 caracteres.')
      return
    }

    setSaving(true)
    setError('')
    const result = await updateProfile({
      name: form.name,
      prefs: {
        dailyGoalMinutes: form.dailyGoalMinutes,
        publicProfile: form.publicProfile,
        emailReminders: form.emailReminders,
        weeklySummary: form.weeklySummary,
      },
    })
    setSaving(false)
    if (!result.ok) {
      setError(result.error)
      return
    }
    setSaved(true)
    showToast('Preferências salvas', 'Seu perfil e sua meta diária foram atualizados no banco.')
  }

  const handleDanger = async () => {
    if (dangerLoading) return
    setDangerLoading(true)

    if (dangerAction === 'reset') {
      const result = await resetProgress()
      setDangerLoading(false)
      if (!result.ok) {
        setError(result.error)
        return
      }
      showToast('Progresso redefinido', 'Seu histórico de prática foi zerado na sua conta.')
    } else if (dangerAction === 'restore') {
      const result = await restoreDemo()
      setDangerLoading(false)
      if (!result.ok) {
        setError(result.error)
        return
      }
      showToast(
        'Conta demo restaurada',
        'Você voltou para a conta de demonstração com os dados completos.',
      )
      navigate('/app')
    }
    setDangerAction(null)
  }

  const handleLogout = () => {
    logout()
    showToast('Sessão encerrada', 'Até a próxima prática.')
    navigate('/entrar', { replace: true })
  }

  const runSecurityAction = async (label, action, successMessage) => {
    if (!action || securityBusy) return null
    setSecurityBusy(label)
    setSecurityError('')
    setSecurityNotice('')
    const result = await action()
    setSecurityBusy('')
    if (!result?.ok) {
      setSecurityError(result?.error ?? 'Não foi possível concluir a operação.')
      return null
    }
    if (successMessage) setSecurityNotice(successMessage)
    return result
  }

  const handlePasswordChange = async (event) => {
    event.preventDefault()
    if (!changePassword) return
    if (passwordForm.newPassword.length < 6) {
      setSecurityError('A nova senha precisa ter pelo menos 6 caracteres.')
      return
    }
    if (passwordForm.newPassword !== passwordForm.confirmPassword) {
      setSecurityError('As senhas precisam ser iguais.')
      return
    }
    const result = await runSecurityAction(
      'password',
      () => changePassword(passwordForm.currentPassword, passwordForm.newPassword),
      'Senha alterada. Todas as sessões foram encerradas.',
    )
    if (!result) return
    showToast('Senha alterada', 'Entre novamente com a nova senha.')
    setPasswordForm({ currentPassword: '', newPassword: '', confirmPassword: '' })
    navigate('/entrar', { replace: true })
  }

  const handleEmailChange = async (event) => {
    event.preventDefault()
    if (!requestEmailChange) return
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(emailForm.newEmail.trim())) {
      setSecurityError('Informe um novo e-mail válido.')
      return
    }
    const result = await runSecurityAction(
      'email',
      () => requestEmailChange(emailForm.newEmail.trim(), emailForm.password),
      null,
    )
    if (!result) return
    setEmailForm({ newEmail: '', password: '' })
    setSecurityNotice(
      result.message ??
        'Enviamos uma confirmação para o novo endereço. O e-mail atual continua ativo até a confirmação.',
    )
    showToast('Confirme o novo e-mail', 'A alteração só vale depois da confirmação.')
  }

  const handleExport = async () => {
    const result = await runSecurityAction(
      'export',
      exportData,
      'Exportação gerada em JSON. O download deve começar automaticamente.',
    )
    if (result) showToast('Dados exportados', 'O arquivo JSON foi gerado com os dados da conta.')
  }

  const handleSessions = async () => {
    if (sessionsOpen) {
      setSessionsOpen(false)
      return
    }
    const result = await runSecurityAction('sessions', listSessions, null)
    if (!result) return
    setSessions(result.sessions ?? [])
    setSessionsOpen(true)
  }

  const handleRevokeSession = async (sessionId) => {
    if (!revokeSession) return
    setSecurityError('')
    const result = await revokeSession(sessionId)
    if (!result.ok) {
      setSecurityError(result.error)
      return
    }
    setSessions(result.sessions ?? [])
    showToast('Sessão encerrada', 'O dispositivo selecionado foi desconectado.')
  }

  const handleRevokeAllSessions = async () => {
    if (!revokeAllSessions) return
    setSecurityError('')
    const result = await revokeAllSessions()
    if (!result.ok) {
      setSecurityError(result.error)
      return
    }
    showToast('Sessões encerradas', 'Todos os dispositivos foram desconectados.')
    navigate('/entrar', { replace: true })
  }

  const handleResendVerification = async () => {
    const result = await runSecurityAction('verify', resendVerification, null)
    if (result) {
      setSecurityNotice(
        result.message ?? 'Se o endereço estiver pendente, enviaremos uma nova confirmação.',
      )
      showToast('Confirmação reenviada', 'Verifique a caixa de entrada do seu e-mail.')
    }
  }

  const handleDeleteAccount = async (event) => {
    event.preventDefault()
    if (!deleteAccount) return
    if (deleteForm.confirmation.trim().toUpperCase() !== 'EXCLUIR') {
      setSecurityError('Digite EXCLUIR para confirmar a exclusão definitiva.')
      return
    }
    const result = await runSecurityAction(
      'delete',
      () => deleteAccount(deleteForm.password, 'EXCLUIR'),
      null,
    )
    if (!result) return
    showToast('Conta excluída', 'Seus dados pessoais foram apagados.')
    navigate('/', { replace: true })
  }

  const completedCourses = courses.filter((course) => course.complete).length
  const overallPercent = courses.length
    ? Math.round(
        (stats.lessonsCompleted /
          courses.reduce((total, course) => total + course.totalLessons, 0)) *
          100,
      )
    : 0

  return (
    <div className="app-page profile-page">
      <PageHeader
        eyebrow="Perfil e ajustes"
        title="Sua conta, suas regras."
        description="Ajuste como quer ser chamado, sua meta diária e o que aparece para a comunidade. Tudo fica salvo na sua conta."
        actions={
          <button className="btn btn--outline" type="button" onClick={handleLogout}>
            <LogOut size={16} />
            Sair da conta
          </button>
        }
      />

      <div className="profile-grid">
        <aside className="profile-side">
          <section className="app-panel profile-identity" data-reveal>
            <span className="profile-identity__avatar app-avatar app-avatar--xl">
              {getInitials(user?.name)}
            </span>
            <span className="app-eyebrow">Conta DigitaCourse</span>
            <h2>{user?.name}</h2>
            <p>{user?.email}</p>
            <span className="profile-identity__role">
              <Shield size={14} />
              {user?.role ?? 'Aluno'} · demonstração
            </span>

            {user?.emailVerified === false && (
              <span className="profile-identity__pending">
                <Mail size={14} />
                E-mail ainda não confirmado.
                <button type="button" onClick={handleResendVerification}>
                  Reenviar confirmação
                </button>
              </span>
            )}

            {user?.pendingEmail && (
              <span className="profile-identity__pending">
                <Mail size={14} />
                Alteração pendente para {user.pendingEmail}.
              </span>
            )}

            <div className="profile-identity__joined">
              <Calendar size={15} />
              Membro desde {formatFullDate(user?.joinedAt)}
            </div>

            <div className="profile-identity__stats">
              <div>
                <strong>{stats.lessonsCompleted}</strong>
                <span>lições</span>
              </div>
              <div>
                <strong>{formatNumber(stats.xp)}</strong>
                <span>XP</span>
              </div>
              <div>
                <strong>{stats.streak}</strong>
                <span>dias</span>
              </div>
            </div>

            <div className="profile-identity__progress">
              <ProgressRing
                value={overallPercent}
                size={96}
                stroke={8}
                tone="teal"
                label={`${overallPercent}%`}
                sublabel="jornada"
                ariaLabel={`${overallPercent}% da jornada concluída.`}
              />
              <div>
                <strong>{completedCourses} trilhas concluídas</strong>
                <p>{formatMinutesFromSeconds(stats.totalSeconds)} de prática acumulada.</p>
              </div>
            </div>
          </section>

          <section className="profile-privacy" data-reveal>
            <span className="profile-privacy__icon">
              <Shield size={19} />
            </span>
            <div>
              <strong>Seus dados ficam na sua conta.</strong>
              <p>
                Conta, preferências e progresso são salvos no PostgreSQL e acessados pela API Spring
                Boot com uma sessão JWT.
              </p>
            </div>
            <Link className="app-panel__link" to="/app/ranking">
              Ver ranking
              <ArrowUpRight size={15} />
            </Link>
          </section>
        </aside>

        <div className="profile-main">
          <form className="app-panel profile-form" onSubmit={handleSubmit} data-reveal>
            <div className="app-panel__head">
              <div>
                <span className="app-eyebrow">Dados pessoais</span>
                <h2>Como você aparece</h2>
                <p>Essas informações identificam sua conta dentro da plataforma.</p>
              </div>
              {saved && (
                <span className="profile-saved">
                  <CheckCircle size={15} />
                  Salvo
                </span>
              )}
            </div>

            {error && (
              <div className="auth-alert" id="profile-error" role="alert">
                {error}
              </div>
            )}

            <div className="profile-form__grid">
              <label className="field">
                <span className="field__label">Nome completo</span>
                <span className="field__control">
                  <User size={17} />
                  <input
                    type="text"
                    value={form.name}
                    onChange={(event) => updateField('name', event.target.value)}
                    placeholder="Seu nome"
                    autoComplete="name"
                    required
                    aria-invalid={Boolean(error)}
                    aria-describedby={error ? 'profile-error' : undefined}
                  />
                </span>
              </label>

              <label className="field">
                <span className="field__label">E-mail</span>
                <span className="field__control field__control--disabled">
                  <Mail size={17} />
                  <input type="email" value={user?.email ?? ''} readOnly disabled />
                </span>
                <span className="field__hint">
                  Para trocar o e-mail, use a seção de segurança abaixo e confirme o novo endereço.
                </span>
              </label>
            </div>

            <div className="profile-goal">
              <div>
                <span className="field__label">Meta diária de prática</span>
                <p>Escolha um tempo que caiba na sua rotina. Sessões curtas também contam.</p>
              </div>
              <div
                className="profile-goal__options"
                role="group"
                aria-label="Meta diária de prática"
              >
                {goalOptions.map((minutes) => (
                  <button
                    key={minutes}
                    type="button"
                    className={form.dailyGoalMinutes === minutes ? 'is-active' : ''}
                    onClick={() => updateField('dailyGoalMinutes', minutes)}
                    aria-pressed={form.dailyGoalMinutes === minutes}
                  >
                    <strong>{minutes}</strong>
                    <span>min</span>
                  </button>
                ))}
              </div>
            </div>

            <div className="profile-save-row">
              <span>
                <Spark size={15} />
                {saving ? 'Salvando na sua conta…' : 'Alterações persistidas no banco de dados.'}
              </span>
              <button className="btn btn--primary" type="submit" disabled={saving}>
                {saving ? 'Salvando…' : 'Salvar alterações'}
              </button>
            </div>
          </form>

          <section className="app-panel profile-prefs" data-reveal>
            <div className="app-panel__head">
              <div>
                <span className="app-eyebrow">Preferências</span>
                <h2>Privacidade e avisos</h2>
                <p>Controle sua presença na comunidade e os lembretes registrados na conta.</p>
              </div>
            </div>

            <div className="profile-toggles">
              <label className="profile-toggle">
                <span className="profile-toggle__icon profile-toggle__icon--mint">
                  <Target size={18} />
                </span>
                <span className="profile-toggle__copy">
                  <strong>Meta diária ativa</strong>
                  <small>
                    Exibir a meta de {form.dailyGoalMinutes} minutos no topo da área do aluno.
                  </small>
                </span>
                <span className="switch">
                  <input type="checkbox" checked readOnly aria-label="Meta diária sempre ativa" />
                  <i aria-hidden="true" />
                </span>
              </label>

              <label className="profile-toggle">
                <span className="profile-toggle__icon profile-toggle__icon--teal">
                  <Eye size={18} />
                </span>
                <span className="profile-toggle__copy">
                  <strong>Perfil público no ranking</strong>
                  <small>Permite que seu nome e sua pontuação apareçam na classificação.</small>
                </span>
                <span className="switch">
                  <input
                    type="checkbox"
                    checked={form.publicProfile}
                    onChange={(event) => updateField('publicProfile', event.target.checked)}
                  />
                  <i aria-hidden="true" />
                </span>
              </label>

              <label className="profile-toggle">
                <span className="profile-toggle__icon profile-toggle__icon--amber">
                  <Mail size={18} />
                </span>
                <span className="profile-toggle__copy">
                  <strong>Lembretes por e-mail</strong>
                  <small>
                    Avisos de prática e metas. O envio de e-mail ainda não está habilitado.
                  </small>
                </span>
                <span className="switch">
                  <input
                    type="checkbox"
                    checked={form.emailReminders}
                    onChange={(event) => updateField('emailReminders', event.target.checked)}
                  />
                  <i aria-hidden="true" />
                </span>
              </label>

              <label className="profile-toggle">
                <span className="profile-toggle__icon profile-toggle__icon--coral">
                  <Flame size={18} />
                </span>
                <span className="profile-toggle__copy">
                  <strong>Resumo semanal</strong>
                  <small>Um apanhado de velocidade, precisão e dias ativos ao fim da semana.</small>
                </span>
                <span className="switch">
                  <input
                    type="checkbox"
                    checked={form.weeklySummary}
                    onChange={(event) => updateField('weeklySummary', event.target.checked)}
                  />
                  <i aria-hidden="true" />
                </span>
              </label>
            </div>

            <p className="profile-prefs__note">
              Depois de alterar as preferências, use o botão <strong>Salvar alterações</strong> no
              formulário acima.
            </p>
          </section>

          <section className="app-panel profile-security" data-reveal>
            <div className="app-panel__head">
              <div>
                <span className="app-eyebrow">Segurança e privacidade</span>
                <h2>Proteja seu acesso.</h2>
                <p>
                  Troque a senha, atualize o e-mail, encerre sessões e leve seus dados com você.
                </p>
              </div>
              <Link className="app-panel__link" to="/privacidade">
                Política de privacidade
                <ArrowUpRight size={15} />
              </Link>
            </div>

            {securityError && (
              <div className="auth-alert" role="alert">
                {securityError}
              </div>
            )}

            {securityNotice && (
              <div className="profile-security__notice" role="status">
                <CheckCircle size={16} />
                {securityNotice}
              </div>
            )}

            <div className="profile-security__grid">
              <form className="profile-security__block" onSubmit={handlePasswordChange}>
                <strong>
                  <Lock size={16} />
                  Trocar senha
                </strong>
                <p>Confirme a senha atual. Todas as sessões serão encerradas por segurança.</p>

                <label className="field">
                  <span className="field__label">Senha atual</span>
                  <span className="field__control">
                    <input
                      type="password"
                      value={passwordForm.currentPassword}
                      onChange={(event) =>
                        setPasswordForm((current) => ({
                          ...current,
                          currentPassword: event.target.value,
                        }))
                      }
                      autoComplete="current-password"
                      required
                    />
                  </span>
                </label>

                <label className="field">
                  <span className="field__label">Nova senha</span>
                  <span className="field__control">
                    <input
                      type="password"
                      value={passwordForm.newPassword}
                      onChange={(event) =>
                        setPasswordForm((current) => ({
                          ...current,
                          newPassword: event.target.value,
                        }))
                      }
                      autoComplete="new-password"
                      minLength={6}
                      required
                    />
                  </span>
                </label>

                <label className="field">
                  <span className="field__label">Confirmar nova senha</span>
                  <span className="field__control">
                    <input
                      type="password"
                      value={passwordForm.confirmPassword}
                      onChange={(event) =>
                        setPasswordForm((current) => ({
                          ...current,
                          confirmPassword: event.target.value,
                        }))
                      }
                      autoComplete="new-password"
                      minLength={6}
                      required
                    />
                  </span>
                </label>

                <button
                  className="btn btn--outline btn--sm"
                  type="submit"
                  disabled={securityBusy === 'password'}
                >
                  {securityBusy === 'password' ? 'Alterando…' : 'Alterar senha'}
                </button>
              </form>

              <form className="profile-security__block" onSubmit={handleEmailChange}>
                <strong>
                  <Mail size={16} />
                  Alterar e-mail
                </strong>
                <p>
                  O e-mail atual continua ativo até você confirmar o novo endereço pelo link
                  enviado.
                </p>

                <label className="field">
                  <span className="field__label">Novo e-mail</span>
                  <span className="field__control">
                    <input
                      type="email"
                      value={emailForm.newEmail}
                      onChange={(event) =>
                        setEmailForm((current) => ({
                          ...current,
                          newEmail: event.target.value,
                        }))
                      }
                      autoComplete="email"
                      required
                    />
                  </span>
                </label>

                <label className="field">
                  <span className="field__label">Senha atual</span>
                  <span className="field__control">
                    <input
                      type="password"
                      value={emailForm.password}
                      onChange={(event) =>
                        setEmailForm((current) => ({
                          ...current,
                          password: event.target.value,
                        }))
                      }
                      autoComplete="current-password"
                      required
                    />
                  </span>
                </label>

                <button
                  className="btn btn--outline btn--sm"
                  type="submit"
                  disabled={securityBusy === 'email'}
                >
                  {securityBusy === 'email' ? 'Enviando…' : 'Solicitar alteração'}
                </button>
              </form>
            </div>

            <div className="profile-security__rows">
              <div className="profile-security__row">
                <span>
                  <strong>Exportar meus dados</strong>
                  <small>Baixe um JSON com conta, consentimentos, sessões e progresso.</small>
                </span>
                <button
                  className="btn btn--outline btn--sm"
                  type="button"
                  onClick={handleExport}
                  disabled={securityBusy === 'export'}
                >
                  {securityBusy === 'export' ? 'Gerando…' : 'Exportar dados'}
                </button>
              </div>

              <div className="profile-security__row">
                <span>
                  <strong>Sessões ativas</strong>
                  <small>Veja os dispositivos conectados e encerre qualquer um deles.</small>
                </span>
                <div className="profile-security__row-actions">
                  <button
                    className="btn btn--outline btn--sm"
                    type="button"
                    onClick={handleSessions}
                    disabled={securityBusy === 'sessions'}
                  >
                    <Browser size={14} />
                    {sessionsOpen ? 'Ocultar sessões' : 'Ver sessões'}
                  </button>
                  <button
                    className="btn btn--outline btn--sm"
                    type="button"
                    onClick={handleRevokeAllSessions}
                  >
                    Encerrar todas
                  </button>
                </div>
              </div>

              {user?.emailVerified === false && (
                <div className="profile-security__row">
                  <span>
                    <strong>Confirmar e-mail</strong>
                    <small>Reenvie o link de confirmação para o endereço da conta.</small>
                  </span>
                  <button
                    className="btn btn--outline btn--sm"
                    type="button"
                    onClick={handleResendVerification}
                    disabled={securityBusy === 'verify'}
                  >
                    Reenviar confirmação
                  </button>
                </div>
              )}
            </div>

            {sessionsOpen && (
              <div className="profile-sessions">
                {sessions.length === 0 && <p>Nenhuma sessão ativa encontrada.</p>}
                {sessions.map((session) => (
                  <div key={session.id} className="profile-sessions__item">
                    <span>
                      <strong>
                        {session.current ? 'Este dispositivo' : session.userAgent || 'Dispositivo'}
                      </strong>
                      <small>
                        Último uso em {formatFullDate(session.lastUsedAt)}
                        {session.ip ? ` · IP ${session.ip}` : ''}
                      </small>
                    </span>
                    {!session.current && (
                      <button
                        className="btn btn--outline btn--sm"
                        type="button"
                        onClick={() => handleRevokeSession(session.id)}
                      >
                        Encerrar
                      </button>
                    )}
                  </div>
                ))}
              </div>
            )}
          </section>

          <section className="app-panel profile-danger" data-reveal>
            <div className="app-panel__head">
              <div>
                <span className="app-eyebrow">Zona de cuidado</span>
                <h2>Controle total da conta</h2>
                <p>Estas ações alteram ou apagam os dados salvos da sua conta no banco.</p>
              </div>
            </div>

            <div className="profile-danger__rows">
              <div className="profile-danger__row">
                <span>
                  <strong>Redefinir meu progresso</strong>
                  <small>Apaga tentativas, lições concluídas e notificações desta conta.</small>
                </span>
                <button
                  className="btn btn--outline btn--sm"
                  type="button"
                  onClick={() => setDangerAction('reset')}
                >
                  <RotateCcw size={14} />
                  Redefinir
                </button>
              </div>

              <div className="profile-danger__row">
                <span>
                  <strong>Restaurar conta de demonstração</strong>
                  <small>
                    Volta para a conta da Marina com 21 tentativas e progresso de exemplo.
                  </small>
                </span>
                <button
                  className="btn btn--outline btn--sm"
                  type="button"
                  onClick={() => setDangerAction('restore')}
                >
                  <Spark size={14} />
                  Restaurar demo
                </button>
              </div>

              <div className="profile-danger__row">
                <span>
                  <strong>Excluir minha conta</strong>
                  <small>
                    Apaga cadastro, preferências, progresso e sessões. A exclusão é definitiva.
                  </small>
                </span>
                <button
                  className="btn btn--outline btn--sm"
                  type="button"
                  onClick={() => {
                    setDeleteOpen(true)
                    setSecurityError('')
                  }}
                >
                  Excluir conta
                </button>
              </div>
            </div>

            {dangerAction && (
              <div className="profile-confirm" role="alert">
                <div>
                  <strong>
                    {dangerAction === 'reset'
                      ? 'Redefinir todo o seu progresso?'
                      : 'Entrar na conta demo restaurada?'}
                  </strong>
                  <p>
                    {dangerAction === 'reset'
                      ? 'Lições concluídas e histórico serão apagados. Esta ação não pode ser desfeita.'
                      : 'Você será levado para a conta de demonstração da Marina com os dados originais.'}
                  </p>
                </div>
                <div>
                  <button
                    className="btn btn--outline btn--sm"
                    type="button"
                    onClick={() => setDangerAction(null)}
                  >
                    Cancelar
                  </button>
                  <button
                    className="btn btn--primary btn--sm"
                    type="button"
                    onClick={handleDanger}
                    disabled={dangerLoading}
                  >
                    {dangerLoading ? 'Processando…' : 'Confirmar'}
                  </button>
                </div>
              </div>
            )}

            {deleteOpen && (
              <form className="profile-delete" onSubmit={handleDeleteAccount}>
                <strong>Exclusão definitiva</strong>
                <p>
                  Esta ação não pode ser desfeita. Para confirmar, informe a senha e digite EXCLUIR.
                </p>

                <label className="field">
                  <span className="field__label">Senha atual</span>
                  <span className="field__control">
                    <input
                      type="password"
                      value={deleteForm.password}
                      onChange={(event) =>
                        setDeleteForm((current) => ({
                          ...current,
                          password: event.target.value,
                        }))
                      }
                      autoComplete="current-password"
                      required
                    />
                  </span>
                </label>

                <label className="field">
                  <span className="field__label">Digite EXCLUIR</span>
                  <span className="field__control">
                    <input
                      type="text"
                      value={deleteForm.confirmation}
                      onChange={(event) =>
                        setDeleteForm((current) => ({
                          ...current,
                          confirmation: event.target.value,
                        }))
                      }
                      placeholder="EXCLUIR"
                      required
                    />
                  </span>
                </label>

                <div className="profile-delete__actions">
                  <button
                    className="btn btn--outline btn--sm"
                    type="button"
                    onClick={() => setDeleteOpen(false)}
                  >
                    Cancelar
                  </button>
                  <button
                    className="btn btn--primary btn--sm"
                    type="submit"
                    disabled={securityBusy === 'delete'}
                  >
                    {securityBusy === 'delete' ? 'Excluindo…' : 'Excluir definitivamente'}
                  </button>
                </div>
              </form>
            )}

            {stats.attempts === 0 && (
              <div className="profile-empty-hint">
                <Zap size={16} />
                Sua conta ainda não tem tentativas. Comece pela primeira lição para ver os dados
                aparecerem.
              </div>
            )}
          </section>
        </div>
      </div>
    </div>
  )
}
