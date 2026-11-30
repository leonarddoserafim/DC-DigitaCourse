import AxeBuilder from '@axe-core/playwright'
import { expect, restoreDemo, test } from './fixtures.js'

const WCAG_TAGS = ['wcag2a', 'wcag2aa', 'wcag21a', 'wcag21aa', 'wcag22a', 'wcag22aa']
const BLOCKING_IMPACTS = new Set(['critical', 'serious'])

const PRACTICE_LABEL_PREFIX = 'Exercício de digitação: '
const PRACTICE_LABEL_SUFFIX = '. Digite o texto exibido.'

async function settleAnimations(page) {
  await page.evaluate(async () => {
    const animations = document.getAnimations().filter((animation) => {
      const timing = animation.effect?.getComputedTiming()
      return timing && Number.isFinite(timing.endTime)
    })

    await Promise.all(
      animations.map((animation) =>
        Promise.race([
          animation.finished.catch(() => {}),
          new Promise((resolve) => window.setTimeout(resolve, 2000)),
        ]),
      ),
    )
  })
}

async function recordScan(page, report, label) {
  await settleAnimations(page)
  const results = await new AxeBuilder({ page }).withTags(WCAG_TAGS).analyze()
  report.push({
    label,
    violations: results.violations.map((violation) => ({
      id: violation.id,
      impact: violation.impact,
      help: violation.help,
      helpUrl: violation.helpUrl,
      nodes: violation.nodes.map((node) => ({
        target: node.target,
        summary: node.failureSummary,
      })),
    })),
  })
}

async function assertNoBlockingViolations(report, testInfo) {
  await testInfo.attach('axe-report.json', {
    body: JSON.stringify(report, null, 2),
    contentType: 'application/json',
  })

  const blocking = report.flatMap(({ label, violations }) =>
    violations
      .filter((violation) => BLOCKING_IMPACTS.has(violation.impact))
      .map((violation) => ({ label, ...violation })),
  )
  const warnings = report.flatMap(({ label, violations }) =>
    violations
      .filter((violation) => !BLOCKING_IMPACTS.has(violation.impact))
      .map((violation) => ({ label, ...violation })),
  )

  if (warnings.length > 0) {
    console.log(
      `Avisos de acessibilidade não bloqueantes:\n${warnings
        .map(({ label, id, impact }) => `- ${label} → [${impact}] ${id}`)
        .join('\n')}`,
    )
  }

  const details = blocking
    .map(
      ({ label, id, impact, nodes }) =>
        `${label} → [${impact}] ${id}: ${nodes.map((node) => node.target.join(' ')).join(' | ')}`,
    )
    .join('\n')

  expect(blocking, `Violações críticas ou sérias de acessibilidade:\n${details}`).toEqual([])
}

async function tabTo(page, locator, max = 80) {
  for (let index = 0; index < max; index += 1) {
    const isFocused = await locator
      .evaluate((element) => element === document.activeElement)
      .catch(() => false)
    if (isFocused) return
    await page.keyboard.press('Tab')
  }
  await expect(locator).toBeFocused()
}

test.describe('Auditoria automatizada de acessibilidade', () => {
  test('rotas públicas em desktop e mobile', async ({ page }, testInfo) => {
    const report = []
    const routes = ['/', '/entrar', '/cadastro', '/recuperar-senha', '/rota-inexistente']

    for (const route of routes) {
      await page.goto(route)
      await page.waitForLoadState('networkidle')
      await recordScan(page, report, `desktop ${route}`)
    }

    await page.setViewportSize({ width: 390, height: 844 })
    for (const route of ['/', '/entrar', '/cadastro', '/recuperar-senha']) {
      await page.goto(route)
      await page.waitForLoadState('networkidle')
      await recordScan(page, report, `mobile ${route}`)
    }

    await assertNoBlockingViolations(report, testInfo)
  })

  test('rotas autenticadas em desktop', async ({ demo }, testInfo) => {
    const page = demo.page
    const report = []
    const routes = [
      '/app',
      '/app/trilhas',
      '/app/trilhas/fundamentos',
      '/app/praticar/fund-01',
      '/app/progresso',
      '/app/desafios',
      '/app/conquistas',
      '/app/ranking',
      '/app/notificacoes',
      '/app/perfil',
    ]

    for (const route of routes) {
      await page.goto(route)
      await page.waitForLoadState('networkidle')
      await recordScan(page, report, `desktop ${route}`)
    }

    await assertNoBlockingViolations(report, testInfo)
  })

  test('rotas autenticadas em mobile', async ({ demo }, testInfo) => {
    const page = demo.page
    const report = []

    await page.setViewportSize({ width: 390, height: 844 })
    for (const route of [
      '/app',
      '/app/trilhas',
      '/app/ranking',
      '/app/notificacoes',
      '/app/perfil',
    ]) {
      await page.goto(route)
      await page.waitForLoadState('networkidle')
      await recordScan(page, report, `mobile ${route}`)
    }

    await assertNoBlockingViolations(report, testInfo)
  })

  test('menus, confirmações e erro de perfil', async ({ demo }, testInfo) => {
    const page = demo.page
    const report = []

    await page.setViewportSize({ width: 390, height: 844 })
    await page.goto('/app')
    await page.getByRole('button', { name: 'Abrir menu' }).click()
    await expect(page.getByRole('dialog', { name: 'Navegação da área do aluno' })).toBeVisible()
    await recordScan(page, report, 'mobile menu lateral aberto')
    await page.keyboard.press('Escape')

    await page.getByRole('button', { name: /Notificações/ }).click()
    await expect(page.getByRole('region', { name: 'Notificações' })).toBeVisible()
    await recordScan(page, report, 'mobile painel de notificações aberto')
    await page.keyboard.press('Escape')

    await page.setViewportSize({ width: 1280, height: 900 })
    await page.goto('/app/perfil')
    await page.getByRole('button', { name: 'Redefinir' }).click()
    await expect(page.getByText('Redefinir todo o seu progresso?')).toBeVisible()
    await recordScan(page, report, 'desktop confirmação de progresso')

    await page.getByRole('button', { name: 'Cancelar' }).click()
    await page.getByLabel('Nome completo').fill('A')
    await page.getByRole('button', { name: 'Salvar alterações' }).click()
    await expect(page.getByRole('alert')).toHaveText('Informe um nome com pelo menos 2 caracteres.')
    await recordScan(page, report, 'desktop erro de perfil')

    await assertNoBlockingViolations(report, testInfo)
  })

  test('estados de erro dos formulários públicos', async ({ page }, testInfo) => {
    const report = []

    await page.goto('/entrar')
    await page.getByLabel('E-mail').fill('marina@digitacourse.com')
    await page.locator('input[name="password"]').fill('senha-errada')
    await page.getByRole('button', { name: 'Entrar na plataforma' }).click()
    await expect(page.getByRole('alert')).toHaveText('E-mail ou senha incorretos.')
    await expect(page.getByLabel('E-mail')).toHaveAttribute('aria-invalid', 'true')
    await expect(page.getByLabel('E-mail')).toHaveAttribute('aria-describedby', 'login-error')
    await recordScan(page, report, 'desktop erro de login')

    await page.goto('/cadastro')
    await page.getByLabel('Nome completo').fill('Aluno Acessível')
    await page.getByLabel('E-mail').fill(`a11y.${Date.now()}@digitacourse.test`)
    await page.locator('input[name="password"]').fill('senha123')
    await page.locator('input[name="confirm"]').fill('senha456')
    await page.getByLabel(/Concordo com os termos/).check()
    await page.getByRole('button', { name: 'Criar minha conta' }).click()
    await expect(page.getByRole('alert')).toHaveText('As senhas não coincidem.')
    await recordScan(page, report, 'desktop erro de confirmação de senha')

    await page.getByLabel('Confirmar senha').fill('senha123')
    await page.getByLabel(/Concordo com os termos/).uncheck()
    await page.getByRole('button', { name: 'Criar minha conta' }).click()
    await expect(page.getByRole('alert')).toHaveText('Aceite os termos para criar a conta.')
    await expect(page.getByLabel(/Concordo com os termos/)).toHaveAttribute('aria-invalid', 'true')
    await recordScan(page, report, 'desktop erro de termos')

    await page.goto('/recuperar-senha')
    await page.getByLabel('E-mail da conta').fill('sem-arroba')
    await page.getByRole('button', { name: 'Enviar instruções' }).click()
    await expect(page.getByRole('alert')).toHaveText('Informe um e-mail válido.')
    await recordScan(page, report, 'desktop erro de recuperação de senha')

    await assertNoBlockingViolations(report, testInfo)
  })
})

test.describe('Navegação por teclado e movimento reduzido', () => {
  test('pula para o conteúdo e exibe foco visível na landing', async ({ page }) => {
    await page.goto('/')

    const skipLink = page.getByRole('link', { name: 'Pular para o conteúdo' })
    await page.keyboard.press('Tab')
    await expect(skipLink).toBeFocused()
    await page.keyboard.press('Enter')
    await expect(page.locator('#conteudo')).toBeFocused()

    await page.goto('/')
    await page.keyboard.press('Tab')
    await page.keyboard.press('Tab')
    const logo = page.locator('.nav .logo')
    await expect(logo).toBeFocused()
    const outline = await logo.evaluate((element) => {
      const style = window.getComputedStyle(element)
      return `${style.outlineStyle} ${style.outlineWidth}`
    })
    expect(outline).not.toBe('none 0px')
  })

  test('abre e fecha o menu mobile da landing com teclado', async ({ page }) => {
    await page.setViewportSize({ width: 390, height: 844 })
    await page.goto('/')

    const toggle = page.locator('.nav__toggle')
    await toggle.focus()
    await page.keyboard.press('Enter')
    await expect(toggle).toHaveAttribute('aria-expanded', 'true')

    const mobileNavigation = page.getByRole('navigation', { name: 'Navegação móvel' })
    await expect(mobileNavigation.getByRole('link', { name: /Recursos/ })).toBeFocused()

    await page.keyboard.press('Escape')
    await expect(mobileNavigation).toBeHidden()
    await expect(toggle).toBeFocused()
  })

  test('prende o foco no menu lateral e devolve ao fechar', async ({ demo }) => {
    const page = demo.page
    await page.setViewportSize({ width: 390, height: 844 })
    await page.goto('/app')

    const menuButton = page.getByRole('button', { name: 'Abrir menu' })
    await menuButton.focus()
    await page.keyboard.press('Enter')

    const dialog = page.getByRole('dialog', { name: 'Navegação da área do aluno' })
    await expect(dialog).toBeVisible()
    const closeButton = dialog.getByRole('button', { name: 'Fechar menu' })
    await expect(closeButton).toBeFocused()
    await expect(page.locator('.app-frame')).toHaveJSProperty('inert', true)

    const logo = dialog.getByRole('link', { name: 'DigitaCourse — ir para o início' })
    const logout = dialog.getByRole('button', { name: 'Sair da conta' })

    await page.keyboard.press('Shift+Tab')
    await expect(logo).toBeFocused()
    await page.keyboard.press('Shift+Tab')
    await expect(logout).toBeFocused()
    await page.keyboard.press('Tab')
    await expect(logo).toBeFocused()

    await page.keyboard.press('Escape')
    await expect(dialog).toBeHidden()
    await expect(menuButton).toBeFocused()
    await expect(page.locator('.app-frame')).toHaveJSProperty('inert', false)
  })

  test('abre e fecha o painel de notificações com teclado', async ({ demo }) => {
    const page = demo.page
    await page.goto('/app')

    const bell = page.getByRole('button', { name: /Notificações/ })
    await bell.focus()
    await page.keyboard.press('Enter')

    const panel = page.getByRole('region', { name: 'Notificações' })
    await expect(panel).toBeVisible()
    await expect(panel.getByRole('button', { name: 'Marcar como lidas' })).toBeFocused()

    await page.keyboard.press('Escape')
    await expect(panel).toBeHidden()
    await expect(bell).toBeFocused()
  })

  test('entra na conta demo apenas com teclado', async ({ page, request }) => {
    await restoreDemo(request)
    await page.goto('/entrar')

    const demoButton = page.getByRole('button', { name: /Entrar com conta de demonstração/ })
    await tabTo(page, demoButton)
    await page.keyboard.press('Enter')

    await expect(page).toHaveURL(/\/app$/)
    await expect(page.getByRole('heading', { name: /Marina/ })).toBeVisible()
  })

  test('conclui a prática apenas com teclado e foca o resultado', async ({ demo }, testInfo) => {
    const page = demo.page
    await page.goto('/app/praticar/fund-01')

    const surface = page.getByRole('textbox', { name: /Exercício de digitação/ })
    await expect(surface).toBeVisible()

    const label = await surface.getAttribute('aria-label')
    expect(label).toBeTruthy()
    const text = label.slice(
      PRACTICE_LABEL_PREFIX.length,
      label.length - PRACTICE_LABEL_SUFFIX.length,
    )
    expect(text.length).toBeGreaterThan(10)

    await tabTo(page, surface)
    await page.keyboard.type(text, { delay: 80 })

    const resultHeading = page.getByRole('heading', { name: 'Boa, Marina.' })
    await expect(resultHeading).toBeVisible()
    await expect(resultHeading).toBeFocused()

    const report = []
    await recordScan(page, report, 'desktop resultado da prática')
    await assertNoBlockingViolations(report, testInfo)
  })

  test('respeita prefers-reduced-motion na landing e no painel', async ({ demo }) => {
    const page = demo.page
    await page.emulateMedia({ reducedMotion: 'reduce' })
    await page.goto('/')

    await expect(page.locator('.marquee__track').first()).toHaveCSS('animation-name', 'none')
    await expect(page.locator('html')).toHaveCSS('scroll-behavior', 'auto')

    const reveals = await page.evaluate(() =>
      Array.from(document.querySelectorAll('[data-reveal]')).map((element) => {
        const style = window.getComputedStyle(element)
        return {
          opacity: style.opacity,
          translate: style.translate,
        }
      }),
    )
    expect(reveals.length).toBeGreaterThan(0)
    expect(
      reveals.filter(
        (reveal) => reveal.opacity !== '1' || !['none', '0px'].includes(reveal.translate),
      ),
    ).toEqual([])

    await page.goto('/app')
    const appAnimation = await page
      .locator('.app-page')
      .first()
      .evaluate((element) => window.getComputedStyle(element).animationName)
    expect(appAnimation).toBe('none')
  })
})
