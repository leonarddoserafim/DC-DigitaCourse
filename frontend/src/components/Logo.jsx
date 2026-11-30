import { Link } from 'react-router-dom'

export default function Logo({ light = false, to = null }) {
  const content = (
    <>
      <span className="logo__mark" aria-hidden="true">
        <span className="logo__letter">d</span>
        <span className="logo__caret" />
      </span>
      <span className="logo__word">
        Digita<span>Course</span>
      </span>
    </>
  )

  if (to) {
    return (
      <Link className={`logo${light ? ' logo--light' : ''}`} to={to}>
        {content}
        <span className="sr-only"> — ir para o início</span>
      </Link>
    )
  }

  return (
    <a className={`logo${light ? ' logo--light' : ''}`} href="#top">
      {content}
      <span className="sr-only"> — voltar ao início</span>
    </a>
  )
}
