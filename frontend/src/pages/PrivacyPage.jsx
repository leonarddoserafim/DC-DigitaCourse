import { Link } from 'react-router-dom'
import Navbar from '../components/Navbar'
import Footer from '../components/Footer'
import { ArrowUpRight, Shield } from '../components/Icons'
import usePageMeta from '../hooks/usePageMeta'

const sections = [
  {
    title: 'Quem trata seus dados',
    body: [
      'O DigitaCourse é um projeto acadêmico da Fatec Praia Grande. O controlador dos dados é a equipe do projeto, que pode ser contatada pelo e-mail privacidade@digitacourse.com.',
      'Esta política descreve o funcionamento da versão acadêmica da plataforma, alinhada à Lei Geral de Proteção de Dados (Lei 13.709/2018).',
    ],
  },
  {
    title: 'Quais dados são tratados',
    body: [
      'Dados de cadastro: nome, e-mail e senha armazenada apenas como hash criptográfico.',
      'Dados de uso: lições concluídas, tentativas, velocidade, precisão, XP, sequência, conquistas, notificações e preferências.',
      'Dados de segurança: sessões ativas, endereço IP e navegador no momento do acesso, consentimentos aceitos e registros de auditoria de ações sensíveis.',
      'Não coletamos dados sensíveis, dados de pagamento nem informações de terceiros nesta versão.',
    ],
  },
  {
    title: 'Para que os dados são usados',
    body: [
      'Criar e autenticar sua conta, salvar seu progresso e personalizar sua experiência.',
      'Enviar confirmações de e-mail, recuperação de senha e avisos que você tenha escolhido receber.',
      'Proteger a plataforma contra abuso, investigar falhas e cumprir obrigações legais.',
      'A base legal é a execução do contrato de uso, o consentimento para comunicações opcionais e o legítimo interesse na segurança do serviço.',
    ],
  },
  {
    title: 'Compartilhamento e infraestrutura',
    body: [
      'Os dados ficam em banco PostgreSQL e são processados pela API do DigitaCourse.',
      'A hospedagem pode usar provedores de nuvem e o envio de e-mails pode usar um provedor SMTP. Esses operadores tratam apenas o necessário para prestar o serviço.',
      'Não vendemos dados pessoais e não os usamos para publicidade de terceiros.',
    ],
  },
  {
    title: 'Por quanto tempo guardamos',
    body: [
      'Dados da conta permanecem enquanto ela existir. Ao excluir a conta, cadastro, preferências e progresso são apagados.',
      'Registros de auditoria e de segurança podem ser mantidos pelo prazo necessário para prevenir fraude e atender obrigações legais.',
      'Links de confirmação e redefinição expiram em 1 hora ou 24 horas, conforme o tipo, e são de uso único.',
    ],
  },
  {
    title: 'Seus direitos',
    body: [
      'Você pode confirmar a existência de tratamento, acessar seus dados, corrigir informações, solicitar portabilidade e revogar consentimentos.',
      'Na área do aluno, use Perfil → Segurança e privacidade para exportar seus dados em JSON, trocar a senha, encerrar sessões e excluir a conta.',
      'Para exercer outros direitos ou esclarecer dúvidas, escreva para privacidade@digitacourse.com.',
    ],
  },
  {
    title: 'Como protegemos os dados',
    body: [
      'Senhas são armazenadas com bcrypt. Tokens de confirmação e recuperação são guardados apenas como hash SHA-256.',
      'O acesso usa token JWT de curta duração com refresh token rotativo, revogação de sessões e detecção de reutilização.',
      'A API aplica limites de requisições, validação de entrada e registra ações sensíveis para auditoria.',
      'Em produção, o tráfego deve usar HTTPS e as credenciais são fornecidas por variáveis de ambiente, nunca pelo código.',
    ],
  },
  {
    title: 'Alterações nesta política',
    body: [
      'Esta é a versão 2026.1. Mudanças relevantes geram uma nova versão e um novo registro de consentimento na sua conta.',
      'O uso contínuo da plataforma após a atualização indica ciência da nova versão.',
    ],
  },
]

export default function PrivacyPage() {
  usePageMeta(
    'Privacidade e LGPD — DigitaCourse',
    'Saiba quais dados o DigitaCourse trata, por quê, por quanto tempo e como exercer seus direitos.',
  )

  return (
    <div id="top" className="legal-shell">
      <a className="skip-link" href="#conteudo">
        Pular para o conteúdo
      </a>

      <Navbar />

      <main id="conteudo" className="legal-page" tabIndex={-1}>
        <div className="container legal-page__inner">
          <header className="legal-hero" data-reveal>
            <span className="app-eyebrow">
              <Shield size={14} /> Privacidade e LGPD
            </span>
            <h1>Seus dados, com clareza.</h1>
            <p>
              O DigitaCourse existe para você praticar digitação com segurança. Esta página explica
              quais dados a plataforma guarda, para que servem e como você pode acessar, corrigir ou
              excluir tudo.
            </p>
            <span className="legal-hero__version">
              Versão 2026.1 · Atualizada em dezembro de 2026
            </span>
          </header>

          <div className="legal-content">
            {sections.map((section, index) => (
              <section key={section.title} className="legal-section" data-reveal>
                <span className="legal-section__index">{String(index + 1).padStart(2, '0')}</span>
                <div>
                  <h2>{section.title}</h2>
                  {section.body.map((paragraph) => (
                    <p key={paragraph}>{paragraph}</p>
                  ))}
                </div>
              </section>
            ))}

            <div className="legal-actions" data-reveal>
              <div>
                <strong>Quer ver seus dados agora?</strong>
                <p>Entre na sua conta e use a exportação em JSON na área de perfil.</p>
              </div>
              <div className="legal-actions__buttons">
                <Link className="btn btn--primary" to="/app/perfil">
                  Ir para o perfil
                  <ArrowUpRight size={15} />
                </Link>
                <Link className="btn btn--outline" to="/entrar">
                  Entrar na conta
                </Link>
              </div>
            </div>
          </div>
        </div>
      </main>

      <Footer />
    </div>
  )
}
